package com.grocery.grocery.web;

import java.math.BigDecimal;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Reads a JSON number as {@link BigDecimal} from its textual form so quantity is not parsed as a binary float.
 */
public class JsonQuantityDeserializer extends ValueDeserializer<BigDecimal> {

    @Override
    public BigDecimal deserialize(JsonParser parser, DeserializationContext context) {
        JsonToken token = parser.currentToken();
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }
        if (token == JsonToken.VALUE_STRING) {
            String text = parser.getString().trim();
            if (text.isEmpty()) {
                return null;
            }
            return new BigDecimal(text);
        }
        return parser.getDecimalValue();
    }
}
