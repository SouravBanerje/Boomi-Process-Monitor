package com.example.Boomi_Process_Monitor.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class FlexibleFieldDeserializer {

    public static class IntegerDeserializer extends JsonDeserializer<Integer> {

        @Override
        public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonToken token = p.getCurrentToken();

            if (token == JsonToken.START_ARRAY) {
                return handleArrayForInteger(p);
            } else if (token == JsonToken.VALUE_NUMBER_INT) {
                return p.getIntValue();
            } else if (token == JsonToken.VALUE_STRING) {
                return parseStringToInteger(p.getText());
            } else if (token == JsonToken.VALUE_NULL) {
                return null;
            }

            return null;
        }

        private Integer handleArrayForInteger(JsonParser p) throws IOException {
            p.nextToken(); // Move to first element
            Integer result = null;

            while (p.getCurrentToken() != JsonToken.END_ARRAY) {
                if (p.getCurrentToken() == JsonToken.VALUE_NUMBER_INT) {
                    if (result == null) {
                        result = p.getIntValue();
                    }
                } else if (p.getCurrentToken() == JsonToken.VALUE_STRING) {
                    if (result == null) {
                        result = parseStringToInteger(p.getText());
                    }
                }
                p.nextToken();
            }
            return result;
        }

        private Integer parseStringToInteger(String text) {
            try {
                return text == null || text.trim().isEmpty() ? null : Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    public static class StringDeserializer extends JsonDeserializer<String> {

        @Override
        public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonToken token = p.getCurrentToken();

            if (token == JsonToken.START_ARRAY) {
                return handleArrayForString(p);
            } else if (token == JsonToken.VALUE_STRING) {
                return p.getText();
            } else if (token == JsonToken.VALUE_NUMBER_INT) {
                return String.valueOf(p.getIntValue());
            } else if (token == JsonToken.VALUE_NUMBER_FLOAT) {
                return String.valueOf(p.getFloatValue());
            } else if (token == JsonToken.VALUE_NULL) {
                return null;
            }

            return p.getText();
        }

        private String handleArrayForString(JsonParser p) throws IOException {
            p.nextToken(); // Move to first element
            String result = null;

            while (p.getCurrentToken() != JsonToken.END_ARRAY) {
                if (result == null && p.getCurrentToken() != JsonToken.VALUE_NULL) {
                    result = p.getText();
                }
                p.nextToken();
            }
            return result;
        }
    }
}