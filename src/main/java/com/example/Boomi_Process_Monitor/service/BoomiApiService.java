package com.example.Boomi_Process_Monitor.service;

import com.example.Boomi_Process_Monitor.model.BoomiQueryFilter;
import com.example.Boomi_Process_Monitor.model.ExecutionRecord;
import com.example.Boomi_Process_Monitor.model.QueryRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class BoomiApiService {

    @Value("${boomi.api.base-url:https://api.boomi.com/api/rest/v1}")
    private String baseUrl;

    @Value("${boomi.api.account-id:jadeglobalinc-LPA4UJ}")
    private String accountId;

    @Value("${boomi.api.username:}")
    private String username;

    @Value("${boomi.api.password:}")
    private String password;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public BoomiApiService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public Mono<List<ExecutionRecord>> getExecutionRecords(QueryRequest request) {
        // Create the query as a Map to ensure correct JSON structure
        Map<String, Object> queryFilter = buildQueryAsMap(request);

        // Debug: Print the query being sent
        try {
            String queryJson = objectMapper.writeValueAsString(queryFilter);
            System.out.println("Sending query: " + queryJson);
        } catch (Exception e) {
            System.err.println("Error serializing query: " + e.getMessage());
        }

        // Create authorization header
        String auth = Base64.getEncoder().encodeToString((username + ":" + password).getBytes());

        return webClient.post()
                .uri(baseUrl + "/" + accountId + "/ExecutionRecord/query")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + auth)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(queryFilter)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class).flatMap(errorBody -> {
                        System.err.println("HTTP Error " + response.statusCode() + ": " + errorBody);
                        return Mono.error(new RuntimeException("API Error: " + response.statusCode() + " - " + errorBody));
                    });
                })
                .bodyToMono(String.class)
                .map(response -> {
                    try {
                        List<ExecutionRecord> records = parseExecutionRecords(response);
                        System.out.println("Successfully retrieved " + records.size() + " records");
                        return records;
                    } catch (Exception e) {
                        System.err.println("Error processing response: " + e.getMessage());
                        e.printStackTrace();
                        return new ArrayList<ExecutionRecord>();
                    }
                })
                .onErrorReturn(new ArrayList<>());
    }

    private Map<String, Object> buildQueryAsMap(QueryRequest request) {
        List<Map<String, Object>> nestedExpressions = new ArrayList<>();

        // Atom ID filter (using environment-based atom ID)
        String atomId = request.getAtomId();
        if (atomId != null) {
            nestedExpressions.add(Map.of(
                    "argument", List.of(atomId),
                    "operator", "EQUALS",
                    "property", "atomId"
            ));
        }

        // Date range filters (using formatted dates)
        String formattedStartDate = request.getFormattedStartDate();
        String formattedEndDate = request.getFormattedEndDate();

        if (formattedStartDate != null) {
            nestedExpressions.add(Map.of(
                    "argument", List.of(formattedStartDate),
                    "operator", "GREATER_THAN_OR_EQUAL",
                    "property", "executionTime"
            ));
        }

        if (formattedEndDate != null) {
            nestedExpressions.add(Map.of(
                    "argument", List.of(formattedEndDate),
                    "operator", "LESS_THAN_OR_EQUAL",
                    "property", "executionTime"
            ));
        }

        // Process name filter
        if (request.getProcessName() != null && !request.getProcessName().trim().isEmpty()
                && !request.getProcessName().equals("all")) {
            nestedExpressions.add(Map.of(
                    "argument", List.of(request.getProcessName()),
                    "operator", "EQUALS",
                    "property", "processName"
            ));
        }

        Map<String, Object> expression = Map.of(
                "operator", "and",
                "nestedExpression", nestedExpressions
        );

        Map<String, Object> queryFilter = Map.of("expression", expression);

        return Map.of("QueryFilter", queryFilter);
    }

    private BoomiQueryFilter buildQueryFilter(QueryRequest request) {
        return buildQueryFilter(request, null);
    }

    private BoomiQueryFilter buildQueryFilter(QueryRequest request, String cursor) {
        List<BoomiQueryFilter.NestedExpression> nestedExpressions = List.of(
                new BoomiQueryFilter.NestedExpression(
                        List.of(request.getAtomId()),
                        "EQUALS",
                        "atomId"
                ),
                new BoomiQueryFilter.NestedExpression(
                        List.of(request.getStartDate()),
                        "GREATER_THAN_OR_EQUAL",
                        "executionTime"
                ),
                new BoomiQueryFilter.NestedExpression(
                        List.of(request.getEndDate()),
                        "LESS_THAN_OR_EQUAL",
                        "executionTime"
                )
        );

        BoomiQueryFilter.Expression expression = new BoomiQueryFilter.Expression("and", nestedExpressions);
        BoomiQueryFilter.QueryFilter filter = new BoomiQueryFilter.QueryFilter(expression);

        // Add cursor for pagination if provided
        if (cursor != null && !cursor.isEmpty()) {
            filter.setCursor(cursor);
        }

        return new BoomiQueryFilter(filter);
    }

    private BoomiApiResponse parseBoomiResponse(String jsonResponse) {
        try {
            System.out.println("Raw JSON Response: " + jsonResponse.substring(0, Math.min(500, jsonResponse.length())) + "...");

            JsonNode rootNode = objectMapper.readTree(jsonResponse);
            List<ExecutionRecord> records = new ArrayList<>();
            boolean hasMoreResults = false;
            String nextCursor = null;

            // Handle Boomi API response structure
            JsonNode resultNode = rootNode.get("result");
            if (resultNode == null) {
                resultNode = rootNode;
            }

            // Check for pagination info - Boomi uses different fields
            JsonNode moreResultsNode = rootNode.get("@moreResults");
            if (moreResultsNode != null) {
                hasMoreResults = moreResultsNode.asBoolean();
            }

            // Check for cursor field
            JsonNode cursorNode = rootNode.get("cursor");
            if (cursorNode != null && !cursorNode.isNull()) {
                nextCursor = cursorNode.asText();
            }

            // Alternative: check numberOfResults vs total
            JsonNode numberOfResultsNode = rootNode.get("numberOfResults");
            if (numberOfResultsNode != null) {
                int numberOfResults = numberOfResultsNode.asInt();
                // Boomi typically returns 100 records per page by default
                hasMoreResults = numberOfResults >= 100;
            }

            if (resultNode.isArray()) {
                for (JsonNode recordNode : resultNode) {
                    try {
                        ExecutionRecord record = parseExecutionRecordManually(recordNode);
                        records.add(record);
                    } catch (Exception e) {
                        System.err.println("Error parsing individual record: " + e.getMessage());
                        // Continue processing other records
                    }
                }

                // If we got exactly 100 records and no explicit pagination info, assume more might exist
                if (records.size() == 100 && !hasMoreResults && nextCursor == null) {
                    hasMoreResults = true;
                    // Use the last record's executionTime as cursor
                    if (!records.isEmpty()) {
                        ExecutionRecord lastRecord = records.get(records.size() - 1);
                        if (lastRecord.getExecutionTime() != null) {
                            nextCursor = lastRecord.getExecutionTime();
                        }
                    }
                }
            } else if (resultNode.isObject()) {
                try {
                    ExecutionRecord record = parseExecutionRecordManually(resultNode);
                    records.add(record);
                } catch (Exception e) {
                    System.err.println("Error parsing single record: " + e.getMessage());
                }
            }

            System.out.println("Parsed " + records.size() + " records, hasMoreResults: " + hasMoreResults + ", nextCursor: " + nextCursor);
            return new BoomiApiResponse(records, hasMoreResults, nextCursor);

        } catch (Exception e) {
            System.err.println("Error parsing Boomi response: " + e.getMessage());
            e.printStackTrace();
            return new BoomiApiResponse(new ArrayList<>(), false, null);
        }
    }

    private static class BoomiApiResponse {
        private final List<ExecutionRecord> records;
        private final boolean hasMoreResults;
        private final String nextCursor;

        public BoomiApiResponse(List<ExecutionRecord> records, boolean hasMoreResults, String nextCursor) {
            this.records = records;
            this.hasMoreResults = hasMoreResults;
            this.nextCursor = nextCursor;
        }

        public List<ExecutionRecord> getRecords() { return records; }
        public boolean hasMoreResults() { return hasMoreResults; }
        public String getNextCursor() { return nextCursor; }
    }
    private List<ExecutionRecord> parseExecutionRecords(String jsonResponse) {
        try {
            System.out.println("Raw JSON Response: " + jsonResponse.substring(0, Math.min(1000, jsonResponse.length())) + "...");

            JsonNode rootNode = objectMapper.readTree(jsonResponse);
            List<ExecutionRecord> records = new ArrayList<>();

            // Handle Boomi API response structure
            JsonNode resultNode = rootNode.get("result");
            if (resultNode == null) {
                resultNode = rootNode;
            }

            if (resultNode.isArray()) {
                System.out.println("Processing array of " + resultNode.size() + " records");
                for (JsonNode recordNode : resultNode) {
                    try {
                        ExecutionRecord record = parseExecutionRecordManually(recordNode);
                        records.add(record);
                    } catch (Exception e) {
                        System.err.println("Error parsing individual record: " + e.getMessage());
                        System.err.println("Record JSON: " + recordNode.toString());
                    }
                }
            } else if (resultNode.isObject()) {
                System.out.println("Processing single record");
                try {
                    ExecutionRecord record = parseExecutionRecordManually(resultNode);
                    records.add(record);
                } catch (Exception e) {
                    System.err.println("Error parsing single record: " + e.getMessage());
                }
            } else {
                System.err.println("Unexpected result structure: " + resultNode.getNodeType());
                System.err.println("Root node keys: " + rootNode.fieldNames());
            }

            System.out.println("Successfully parsed " + records.size() + " execution records");
            return records;

        } catch (Exception e) {
            System.err.println("Error parsing execution records: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    private ExecutionRecord parseExecutionRecordManually(JsonNode recordNode) {
        ExecutionRecord record = new ExecutionRecord();

        record.setExecutionId(getStringValue(recordNode, "executionId"));
        record.setProcessId(getStringValue(recordNode, "processId"));
        record.setProcessName(getStringValue(recordNode, "processName"));
        record.setAtomId(getStringValue(recordNode, "atomId"));
        record.setAtomName(getStringValue(recordNode, "atomName"));
        record.setExecutionTime(getStringValue(recordNode, "executionTime"));
        record.setStatus(getStringValue(recordNode, "status"));
        record.setExecutionType(getStringValue(recordNode, "executionType"));
        record.setErrorType(getStringValue(recordNode, "errorType"));
        record.setErrorMessage(getStringValue(recordNode, "errorMessage"));
        record.setInboundDocumentCount(getStringValue(recordNode, "inboundDocumentCount"));
        record.setOutboundDocumentCount(getStringValue(recordNode, "outboundDocumentCount"));

        // Handle executionDuration specially
        record.setExecutionDuration(getIntegerValue(recordNode, "executionDuration"));

        return record;
    }

    private String getStringValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }

        if (fieldNode.isArray()) {
            // Return first non-null element from array
            for (JsonNode element : fieldNode) {
                if (!element.isNull()) {
                    return element.asText();
                }
            }
            return null;
        }

        return fieldNode.asText();
    }

    private Integer getIntegerValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }

        if (fieldNode.isArray()) {
            // Return first numeric element from array
            for (JsonNode element : fieldNode) {
                if (element.isNumber()) {
                    return element.asInt();
                } else if (element.isTextual()) {
                    try {
                        return Integer.parseInt(element.asText());
                    } catch (NumberFormatException e) {
                        // Continue to next element
                    }
                }
            }
            return null;
        }

        if (fieldNode.isNumber()) {
            return fieldNode.asInt();
        }

        if (fieldNode.isTextual()) {
            try {
                return Integer.parseInt(fieldNode.asText());
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return null;
    }
}