package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.math.BigDecimal;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.deser.std.StdScalarDeserializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;
import tools.jackson.databind.type.LogicalType;

/**
 * The JSON types of the REST APIs (ADR-0053), applied to the mapper that Spring Boot builds:
 * <ul>
 * <li>Every decimal is a JSON string, written in plain notation ({@code "12.50"}) and read only from a
 * string, so that no client that reads numbers as binary floating point rounds it.</li>
 * <li>Every integer is a JSON number, read only from an integer: neither {@code "2"} nor {@code 1.5}.</li>
 * <li>Every text is a JSON string: neither a number nor a boolean is read as a text.</li>
 * <li>Every boolean is a JSON boolean: neither {@code "true"} nor {@code 1}.</li>
 * </ul>
 * A value of another JSON type is rejected as a value of the wrong type, named by its JSON path
 * (ADR-0046). Unknown members are still ignored.
 */
public class ApiJsonMapperBuilderCustomizer implements JsonMapperBuilderCustomizer {

	@Override
	public void customize(JsonMapper.Builder builder) {
		builder.addModule(new SimpleModule("api-decimals")
						.addSerializer(BigDecimal.class, new DecimalAsTextSerializer())
						.addDeserializer(BigDecimal.class, new DecimalFromTextDeserializer()))
				.withCoercionConfig(LogicalType.Integer, coercion -> coercion
						.setCoercion(CoercionInputShape.String, CoercionAction.Fail)
						.setCoercion(CoercionInputShape.Float, CoercionAction.Fail))
				.withCoercionConfig(LogicalType.Textual, coercion -> coercion
						.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
						.setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
						.setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
				.withCoercionConfig(LogicalType.Boolean, coercion -> coercion
						.setCoercion(CoercionInputShape.String, CoercionAction.Fail)
						.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail));
	}

	/** Writes a decimal as a string in plain notation, never in scientific notation. */
	private static final class DecimalAsTextSerializer extends StdSerializer<BigDecimal> {

		DecimalAsTextSerializer() {
			super(BigDecimal.class);
		}

		@Override
		public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) {
			generator.writeString(value.toPlainString());
		}

	}

	/** Reads a decimal only from a string; a JSON number is a value of the wrong type. */
	private static final class DecimalFromTextDeserializer extends StdScalarDeserializer<BigDecimal> {

		DecimalFromTextDeserializer() {
			super(BigDecimal.class);
		}

		@Override
		public BigDecimal deserialize(JsonParser parser, DeserializationContext context) {
			if (!parser.hasToken(JsonToken.VALUE_STRING)) {
				return (BigDecimal) context.handleUnexpectedToken(BigDecimal.class, parser);
			}
			String text = parser.getString().trim();
			try {
				return new BigDecimal(text);
			}
			catch (NumberFormatException exception) {
				return (BigDecimal) context.handleWeirdStringValue(BigDecimal.class, text, "not a decimal");
			}
		}

	}

}
