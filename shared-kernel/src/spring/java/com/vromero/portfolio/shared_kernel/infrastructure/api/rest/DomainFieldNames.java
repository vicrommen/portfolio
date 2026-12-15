package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Translates the public name that the domain gives to a rejected value (ADR-0027) into the JSON path
 * of the body of the request, through the {@link DomainName} annotations of its request records. The
 * {@code field} of an error then points to the JSON that the client sent (ADR-0046).
 * <p>
 * The name is translated one segment at a time, walking the type of the body:
 * {@code lines[1].price.amount} becomes {@code lines[1].unitPrice.amount}, positions included. A
 * segment without an annotation keeps its name. The name is returned as it is when the request has
 * no body, or when one of its segments is not in the body (for example, a value that the domain
 * calculates, or the criteria of a search), so a missing mapping never turns the error into another.
 * <p>
 * The names of each record are read once and cached.
 */
final class DomainFieldNames {

	/** A segment of a name: a name followed by its positions, such as {@code lines[1]}. */
	private static final Pattern SEGMENT = Pattern.compile("([^.\\[\\]]+)((?:\\[\\d+\\])*)");

	private final Map<Class<?>, Map<String, RecordComponent>> componentsByDomainName = new ConcurrentHashMap<>();

	/**
	 * The JSON path of the body of the request that holds the value named by the domain, or the name
	 * unchanged if it cannot be found in the body.
	 *
	 * @throws IllegalStateException if two components of a record of the body declare the same domain
	 * name, which is a programming error
	 */
	String toRequestPath(String domainField, HttpServletRequest request) {
		return bodyTypeOf(request)
				.flatMap(bodyType -> translate(domainField, bodyType))
				.orElse(domainField);
	}

	private Optional<String> translate(String domainField, Type bodyType) {
		Type current = bodyType;
		StringJoiner path = new StringJoiner(".");
		for (String segment : domainField.split("\\.", -1)) {
			Matcher matcher = SEGMENT.matcher(segment);
			Class<?> type = rawClassOf(current);
			if (!matcher.matches() || type == null || !type.isRecord()) {
				return Optional.empty();
			}
			RecordComponent component = componentsOf(type).get(matcher.group(1));
			if (component == null) {
				return Optional.empty();
			}
			String positions = matcher.group(2);
			current = component.getGenericType();
			for (long count = positions.chars().filter(character -> character == '[').count(); count > 0; count--) {
				current = elementTypeOf(current);
				if (current == null) {
					return Optional.empty();
				}
			}
			path.add(component.getName() + positions);
		}
		return Optional.of(path.toString());
	}

	/** The components of a record by the names the domain gives them: their own name, or those of {@link DomainName}. */
	private Map<String, RecordComponent> componentsOf(Class<?> record) {
		return componentsByDomainName.computeIfAbsent(record, DomainFieldNames::readComponents);
	}

	private static Map<String, RecordComponent> readComponents(Class<?> record) {
		Map<String, RecordComponent> components = new HashMap<>();
		for (RecordComponent component : record.getRecordComponents()) {
			DomainName domainName = component.getAnnotation(DomainName.class);
			String[] names = domainName == null ? new String[] { component.getName() } : domainName.value();
			Arrays.stream(names).forEach(name -> {
				RecordComponent other = components.putIfAbsent(name, component);
				if (other != null) {
					throw new IllegalStateException(record.getName() + "." + other.getName() + " and "
							+ component.getName() + " must not have the same domain name: " + name);
				}
			});
		}
		return Map.copyOf(components);
	}

	/** The type of the {@link RequestBody} of the handler that served the request, if it has one. */
	private static Optional<Type> bodyTypeOf(HttpServletRequest request) {
		if (request == null
				|| !(request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) instanceof HandlerMethod handler)) {
			return Optional.empty();
		}
		return Arrays.stream(handler.getMethodParameters())
				.filter(parameter -> parameter.hasParameterAnnotation(RequestBody.class))
				.map(MethodParameter::getGenericParameterType)
				.findFirst();
	}

	private static Class<?> rawClassOf(Type type) {
		if (type instanceof Class<?> raw) {
			return raw;
		}
		if (type instanceof ParameterizedType parameterized && parameterized.getRawType() instanceof Class<?> raw) {
			return raw;
		}
		return null;
	}

	/** The type of the elements of a collection or an array, or {@code null} if it is neither. */
	private static Type elementTypeOf(Type type) {
		if (type instanceof Class<?> array && array.isArray()) {
			return array.getComponentType();
		}
		if (type instanceof ParameterizedType parameterized
				&& Collection.class.isAssignableFrom(rawClassOf(parameterized))
				&& parameterized.getActualTypeArguments().length == 1) {
			return parameterized.getActualTypeArguments()[0];
		}
		return null;
	}

}
