package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.MethodParameter;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Translates the public name that the domain gives to a rejected value (ADR-0027) into the name of
 * the request that holds it (ADR-0070), so that the {@code field} of an error points to what the
 * client sent (ADR-0046): a JSON path of the body, or the name of a parameter of the query string,
 * the path or the headers.
 * <p>
 * The mappings of a request are the {@link DomainName} annotations of the handler that served it: on
 * the record of its body and on any of its parameters, which mean the same. The name is looked up
 * without its positions, by its longest mapped beginning, and the positions are put back in the same
 * order: {@code lines[1].price.amount} becomes {@code lines[1].unitPrice.amount}. A name without a
 * mapping, or whose translation the request does not have, is returned as the domain gives it.
 * <p>
 * The names of a request are the paths of its body and the names of its parameters; a parameter that
 * receives the whole query string ({@code @RequestParam MultiValueMap}) has every name. The mappings
 * and names of each handler are read and checked once, and cached.
 */
final class DomainFieldNames {

	/** A segment of a name: a name followed by its positions, such as {@code lines[1]}. */
	private static final Pattern SEGMENT = Pattern.compile("([^.\\[\\]]+)((?:\\[\\d+\\])*)");

	private final Map<Method, RequestNames> namesByHandler = new ConcurrentHashMap<>();

	/**
	 * The name of the request that holds the value named by the domain, or the name unchanged if the
	 * request does not have it.
	 *
	 * @throws IllegalStateException if the mappings of the handler are wrong, which is a programming
	 * error
	 */
	String toRequestPath(String domainField, HttpServletRequest request) {
		return handlerOf(request)
				.map(handler -> namesByHandler.computeIfAbsent(handler.getMethod(), method -> RequestNames.of(handler)))
				.map(names -> names.translate(domainField))
				.orElse(domainField);
	}

	/** The handler that served the request, if any. */
	private static Optional<HandlerMethod> handlerOf(HttpServletRequest request) {
		if (request != null
				&& request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) instanceof HandlerMethod handler) {
			return Optional.of(handler);
		}
		return Optional.empty();
	}

	/**
	 * The names of the request served by a handler and its mappings, from each origin to its target.
	 *
	 * @param body the type of the body, or {@code null} if the handler reads none
	 * @param parameters the names of the parameters of the query string, the path and the headers
	 * @param anyParameter whether a parameter receives the whole query string, so every name is one
	 */
	private record RequestNames(Type body, Set<String> parameters, boolean anyParameter,
			Map<String, String> mappings) {

		/**
		 * Reads the names and the mappings of the handler, checking that every target is a name of the
		 * request and that no origin is mapped twice.
		 */
		static RequestNames of(HandlerMethod handler) {
			Type body = null;
			Set<String> parameters = new HashSet<>();
			boolean anyParameter = false;
			List<DomainName> declared = new ArrayList<>();
			MethodParameter[] methodParameters = handler.getMethodParameters();
			Parameter[] reflected = handler.getMethod().getParameters();
			for (int index = 0; index < methodParameters.length; index++) {
				MethodParameter parameter = methodParameters[index];
				if (parameter.hasParameterAnnotation(RequestBody.class)) {
					body = parameter.getGenericParameterType();
					declared.addAll(Arrays.asList(parameter.getParameterType().getAnnotationsByType(DomainName.class)));
				}
				else if (receivesTheQueryString(parameter)) {
					anyParameter = true;
				}
				else {
					requestNameOf(parameter).ifPresent(parameters::add);
				}
				declared.addAll(Arrays.asList(reflected[index].getAnnotationsByType(DomainName.class)));
			}
			RequestNames withoutMappings = new RequestNames(body, Set.copyOf(parameters), anyParameter, Map.of());
			return withoutMappings.withMappings(withoutMappings.mappingsOf(declared, handler));
		}

		private RequestNames withMappings(Map<String, String> mappings) {
			return new RequestNames(body, parameters, anyParameter, mappings);
		}

		private Map<String, String> mappingsOf(List<DomainName> declared, HandlerMethod handler) {
			Map<String, String> mappings = new HashMap<>();
			for (DomainName domainName : declared) {
				if (!has(segmentsOf(domainName.target()))) {
					throw new IllegalStateException("The target of @DomainName must be a name of the request of "
							+ handler.getShortLogMessage() + ": " + domainName.target());
				}
				for (String origin : domainName.origin()) {
					if (mappings.putIfAbsent(origin, domainName.target()) != null) {
						throw new IllegalStateException("The origin of @DomainName must be mapped once in the request of "
								+ handler.getShortLogMessage() + ": " + origin);
					}
				}
			}
			return Map.copyOf(mappings);
		}

		/** Whether the names, without positions, are a name of the request. */
		private boolean has(List<String> names) {
			return (body != null && isPathOf(body, names)) || isParameter(String.join(".", names));
		}

		private boolean isParameter(String name) {
			return anyParameter || parameters.contains(name);
		}

		/** The name of the request for the name of the domain, or the name unchanged. */
		String translate(String domainField) {
			List<String> names = new ArrayList<>();
			Deque<String> positions = new ArrayDeque<>();
			for (String segment : domainField.split("\\.", -1)) {
				Matcher matcher = SEGMENT.matcher(segment);
				if (!matcher.matches()) {
					return domainField;
				}
				names.add(matcher.group(1));
				if (!matcher.group(2).isEmpty()) {
					positions.add(matcher.group(2));
				}
			}
			List<String> mapped = mapped(names, mappings);
			if (mapped == names) {
				return domainField;
			}
			if (body != null) {
				Optional<String> path = pathIn(body, mapped, new ArrayDeque<>(positions));
				if (path.isPresent()) {
					return path.get();
				}
			}
			String parameter = String.join(".", mapped);
			return positions.isEmpty() && isParameter(parameter) ? parameter : domainField;
		}

	}

	/** Whether the parameter receives the whole query string ({@code @RequestParam Map}, without a name). */
	private static boolean receivesTheQueryString(MethodParameter parameter) {
		RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
		return requestParam != null && Map.class.isAssignableFrom(parameter.getParameterType())
				&& !StringUtils.hasText(requestParam.name()) && !StringUtils.hasText(requestParam.value());
	}

	/** The name of a parameter of the query string, the path or the headers, if the parameter is one. */
	private static Optional<String> requestNameOf(MethodParameter parameter) {
		RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
		if (requestParam != null) {
			return nameOf(parameter, requestParam.name(), requestParam.value());
		}
		PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
		if (pathVariable != null) {
			return nameOf(parameter, pathVariable.name(), pathVariable.value());
		}
		RequestHeader requestHeader = parameter.getParameterAnnotation(RequestHeader.class);
		if (requestHeader != null) {
			return nameOf(parameter, requestHeader.name(), requestHeader.value());
		}
		return Optional.empty();
	}

	/** The name given in the annotation, or else the name of the parameter in the code, if it is known. */
	private static Optional<String> nameOf(MethodParameter parameter, String name, String value) {
		if (StringUtils.hasText(name)) {
			return Optional.of(name);
		}
		if (StringUtils.hasText(value)) {
			return Optional.of(value);
		}
		parameter.initParameterNameDiscovery(new DefaultParameterNameDiscoverer());
		return Optional.ofNullable(parameter.getParameterName());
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
	 * through, or nothing if the body does not have them or a position is left over. A list without a
	 * position is walked through too: the domain does not always know which element it rejects, and the
	 * path then names the member of any of them ({@code lines.unitPrice}).
	 */
	private static Optional<String> pathIn(Type bodyType, List<String> names, Deque<String> positions) {
		Type current = bodyType;
		StringJoiner path = new StringJoiner(".");
		for (String name : names) {
			while (elementTypeOf(current) != null) {
				current = elementTypeOf(current);
			}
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
