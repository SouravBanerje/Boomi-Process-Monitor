package com.example.Boomi_Process_Monitor.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class ExecutionDurationDeserializer extends JsonDeserializer<Integer> {

    @Override
    public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonToken token = p.getCurrentToken();

        if (token == JsonToken.START_ARRAY) {
            // Handle array case - read the array and return first numeric value
            p.nextToken(); // Move to first element
            Integer result = null;

            while (p.getCurrentToken() != JsonToken.END_ARRAY) {
                if (p.getCurrentToken() == JsonToken.VALUE_NUMBER_INT) {
                    if (result == null) {
                        result = p.getIntValue();
                    }
                } else if (p.getCurrentToken() == JsonToken.VALUE_STRING) {
                    try {
                        if (result == null) {
                            result = Integer.parseInt(p.getText());
                        }
                    } catch (NumberFormatException e) {
                        // Skip invalid numbers
                    }
                }
                p.nextToken();
            }
            return result;

        } else if (token == JsonToken.VALUE_NUMBER_INT) {
            // Handle simple integer case
            return p.getIntValue();

        } else if (token == JsonToken.VALUE_STRING) {
            // Handle string representation of number
            try {
                String text = p.getText();
                return text.isEmpty() ? null : Integer.parseInt(text);
            } catch (NumberFormatException e) {
                return null;
            }

        } else if (token == JsonToken.VALUE_NULL) {
            return null;
        }

        // For any other token type, return null
        return null;
    }
}