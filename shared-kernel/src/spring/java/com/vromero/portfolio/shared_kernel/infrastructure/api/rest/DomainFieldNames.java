package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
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
 * of the body of the request (ADR-0070), so that the {@code field} of an error points to the JSON
 * that the client sent (ADR-0046).
 * <p>
 * The name is looked up without its positions in the {@link DomainName} mappings of the record of
 * the body, by its longest mapped beginning, and the positions are put back in the same order:
 * {@code lines[1].price.amount} becomes {@code lines[1].unitPrice.amount}. A name without a mapping
 * must be a path of the body as it is. Otherwise the mapping is missing, for example because a field
 * of the request was renamed, and the translation fails, so that the error is detected by the
 * end-to-end tests instead of naming a member that the request does not have.
 * <p>
 * A request without body is not translated. The mappings of each record are read and checked once,
 * and cached.
 */
final class DomainFieldNames {

	/** A segment of a name: a name followed by its positions, such as {@code lines[1]}. */
	private static final Pattern SEGMENT = Pattern.compile("([^.\\[\\]]+)((?:\\[\\d+\\])*)");

	private final Map<Class<?>, Map<String, String>> mappingsByBody = new ConcurrentHashMap<>();

	/**
	 * The JSON path of the body of the request that holds the value named by the domain, or the name
	 * unchanged if the request has no body.
	 *
	 * @throws IllegalStateException if the name is neither mapped nor a path of the body, or the
	 * mappings of the body are wrong, which are programming errors
	 */
	String toRequestPath(String domainField, HttpServletRequest request) {
		return bodyTypeOf(request)
				.map(bodyType -> translate(domainField, bodyType))
				.orElse(domainField);
	}

	private String translate(String domainField, Type bodyType) {
		List<String> names = new ArrayList<>();
		Deque<String> positions = new ArrayDeque<>();
		for (String segment : domainField.split("\\.", -1)) {
			Matcher matcher = SEGMENT.matcher(segment);
			if (!matcher.matches()) {
				throw notInBody(domainField, bodyType);
			}
			names.add(matcher.group(1));
			if (!matcher.group(2).isEmpty()) {
				positions.add(matcher.group(2));
			}
		}
		List<String> mapped = mapped(names, mappingsOf(bodyType));
		return pathIn(bodyType, mapped, positions).orElseThrow(() -> notInBody(domainField, bodyType));
	}

	/** The names with their longest mapped beginning replaced by its target. */
	private static List<String> mapped(List<String> names, Map<String, String> mappings) {
		for (int length = names.size(); length > 0; length--) {
			String target = mappings.get(String.join(".", names.subList(0, length)));
			if (target != null) {
				List<String> mapped = new ArrayList<>(segmentsOf(target));
				mapped.addAll(names.subList(length, names.size()));
				return mapped;
			}
		}
		return names;
	}

	/**
	 * The JSON path of the names in the body, putting back each position in the next list it walks
	 * through, or nothing if the body does not have them or a position is left over.
	 */
	private static Optional<String> pathIn(Type bodyType, List<String> names, Deque<String> positions) {
		Type current = bodyType;
		StringJoiner path = new StringJoiner(".");
		for (String name : names) {
			Optional<RecordComponent> component = componentOf(current, name);
			if (component.isEmpty()) {
				return Optional.empty();
			}
			current = component.get().getGenericType();
			String segment = name;
			if (elementTypeOf(current) != null && !positions.isEmpty()) {
				String position = positions.poll();
				for (long count = position.chars().filter(character -> character == '[').count(); count > 0; count--) {
					current = elementTypeOf(current);
					if (current == null) {
						return Optional.empty();
					}
				}
				segment += position;
			}
			path.add(segment);
		}
		return positions.isEmpty() ? Optional.of(path.toString()) : Optional.empty();
	}

	/** The mappings of the record of a body, from each origin to its target. */
	private Map<String, String> mappingsOf(Type bodyType) {
		Class<?> body = rawClassOf(bodyType);
		return body == null ? Map.of() : mappingsByBody.computeIfAbsent(body, DomainFieldNames::readMappings);
	}

	/**
	 * Reads the mappings of a record, checking that every target is a path of it and that no origin is
	 * mapped twice.
	 */
	private static Map<String, String> readMappings(Class<?> body) {
		Map<String, String> mappings = new HashMap<>();
		for (DomainName domainName : body.getAnnotationsByType(DomainName.class)) {
			if (!isPathOf(body, segmentsOf(domainName.target()))) {
				throw new IllegalStateException("The target of @DomainName must be a path of " + body.getName()
						+ ": " + domainName.target());
			}
			for (String origin : domainName.origin()) {
				if (mappings.putIfAbsent(origin, domainName.target()) != null) {
					throw new IllegalStateException(
							"The origin of @DomainName must be mapped once in " + body.getName() + ": " + origin);
				}
			}
		}
		return Map.copyOf(mappings);
	}

	/** Whether the names are a path of the type, walking into the elements of its lists. */
	private static boolean isPathOf(Type type, List<String> names) {
		Type current = type;
		for (String name : names) {
			while (elementTypeOf(current) != null) {
				current = elementTypeOf(current);
			}
			Optional<RecordComponent> component = componentOf(current, name);
			if (component.isEmpty()) {
				return false;
			}
			current = component.get().getGenericType();
		}
		return true;
	}

	private static Optional<RecordComponent> componentOf(Type type, String name) {
		Class<?> raw = rawClassOf(type);
		if (raw == null || !raw.isRecord()) {
			return Optional.empty();
		}
		return Arrays.stream(raw.getRecordComponents()).filter(component -> component.getName().equals(name))
				.findFirst();
	}

	private static List<String> segmentsOf(String path) {
		return List.of(path.split("\\.", -1));
	}

	private static IllegalStateException notInBody(String domainField, Type bodyType) {
		return new IllegalStateException(domainField + " is not a path of " + bodyType.getTypeName()
				+ ": map it with @DomainName");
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
