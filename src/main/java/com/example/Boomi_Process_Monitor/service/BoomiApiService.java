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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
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
        return getAllExecutionRecordsWithDateChunking(request);
    }

    private Mono<List<ExecutionRecord>> getAllExecutionRecordsWithDateChunking(QueryRequest request) {
        // First try to get all records with a simple query
        return getSingleBatchRecords(request)
                .flatMap(initialRecords -> {
                    System.out.println("Initial batch retrieved: " + initialRecords.size() + " records");

                    // If we got exactly 100 records, there might be more - use date chunking
                    if (initialRecords.size() >= 100) {
                        System.out.println("Potential for more records detected. Using date-based chunking strategy...");
                        return getRecordsWithDateChunking(request);
                    } else {
                        System.out.println("All records retrieved in single batch: " + initialRecords.size());
                        return Mono.just(initialRecords);
                    }
                });
    }

    private Mono<List<ExecutionRecord>> getSingleBatchRecords(QueryRequest request) {
        // Create the query as a Map without pagination parameters
        Map<String, Object> queryFilter = buildSimpleQueryAsMap(request);

        // Debug: Print the query being sent
        try {
            String queryJson = objectMapper.writeValueAsString(queryFilter);
            System.out.println("Sending simple query: " + queryJson);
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
                .map(this::parseExecutionRecords);
    }

    private Mono<List<ExecutionRecord>> getRecordsWithDateChunking(QueryRequest request) {
        try {
            // Parse the date range
            LocalDate startDate = LocalDate.parse(request.getStartDate());
            LocalDate endDate = LocalDate.parse(request.getEndDate());

            long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);

            // If the date range is small (1-2 days), try hourly chunks
            if (daysBetween <= 2) {
                return getRecordsWithHourlyChunks(request, startDate, endDate);
            }
            // If medium range (3-30 days), try daily chunks
            else if (daysBetween <= 30) {
                return getRecordsWithDailyChunks(request, startDate, endDate);
            }
            // For larger ranges, try weekly chunks
            else {
                return getRecordsWithWeeklyChunks(request, startDate, endDate);
            }
        } catch (Exception e) {
            System.err.println("Error in date chunking: " + e.getMessage());
            // Fallback to simple query
            return getSingleBatchRecords(request);
        }
    }

    private Mono<List<ExecutionRecord>> getRecordsWithDailyChunks(QueryRequest request, LocalDate startDate, LocalDate endDate) {
        List<Mono<List<ExecutionRecord>>> dailyQueries = new ArrayList<>();
        LocalDate currentDate = startDate;

        System.out.println("Using daily chunking strategy from " + startDate + " to " + endDate);

        while (!currentDate.isAfter(endDate)) {
            final LocalDate queryDate = currentDate;

            // Create a query for this specific day
            QueryRequest dayRequest = new QueryRequest(
                    request.getEnvironment(),
                    queryDate.toString(),
                    queryDate.toString(),
                    request.getProcessName()
            );

            Mono<List<ExecutionRecord>> dayQuery = getSingleBatchRecords(dayRequest)
                    .doOnNext(records -> System.out.println("Day " + queryDate + ": " + records.size() + " records"))
                    .onErrorResume(error -> {
                        System.err.println("Error fetching records for " + queryDate + ": " + error.getMessage());
                        return Mono.just(new ArrayList<>());
                    });

            dailyQueries.add(dayQuery);
            currentDate = currentDate.plusDays(1);
        }

        // Execute all daily queries and combine results
        return Mono.zip(dailyQueries, objects -> {
            List<ExecutionRecord> allRecords = new ArrayList<>();
            for (Object obj : objects) {
                @SuppressWarnings("unchecked")
                List<ExecutionRecord> dayRecords = (List<ExecutionRecord>) obj;
                allRecords.addAll(dayRecords);
            }
            System.out.println("Daily chunking complete. Total records: " + allRecords.size());
            return allRecords;
        });
    }

    private Mono<List<ExecutionRecord>> getRecordsWithHourlyChunks(QueryRequest request, LocalDate startDate, LocalDate endDate) {
        // For very recent data, try 6-hour chunks
        List<Mono<List<ExecutionRecord>>> hourlyQueries = new ArrayList<>();
        LocalDateTime currentDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);

        System.out.println("Using 6-hour chunking strategy");

        while (!currentDateTime.isAfter(endDateTime)) {
            LocalDateTime chunkEnd = currentDateTime.plusHours(6);
            if (chunkEnd.isAfter(endDateTime)) {
                chunkEnd = endDateTime;
            }

            final LocalDateTime queryStart = currentDateTime;
            final LocalDateTime queryEnd = chunkEnd;

            // Create ISO format strings
            String startISO = queryStart.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + ".000Z";
            String endISO = queryEnd.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + ".999Z";

            Map<String, Object> chunkQuery = buildQueryWithCustomDates(request, startISO, endISO);

            Mono<List<ExecutionRecord>> chunkQueryMono = executeCustomQuery(chunkQuery)
                    .doOnNext(records -> System.out.println("6-hour chunk " + queryStart + " to " + queryEnd + ": " + records.size() + " records"))
                    .onErrorResume(error -> {
                        System.err.println("Error fetching chunk " + queryStart + " to " + queryEnd + ": " + error.getMessage());
                        return Mono.just(new ArrayList<>());
                    });

            hourlyQueries.add(chunkQueryMono);
            currentDateTime = currentDateTime.plusHours(6);
        }

        // Execute all chunk queries and combine results
        return Mono.zip(hourlyQueries, objects -> {
            List<ExecutionRecord> allRecords = new ArrayList<>();
            for (Object obj : objects) {
                @SuppressWarnings("unchecked")
                List<ExecutionRecord> chunkRecords = (List<ExecutionRecord>) obj;
                allRecords.addAll(chunkRecords);
            }
            System.out.println("6-hour chunking complete. Total records: " + allRecords.size());
            return allRecords;
        });
    }

    private Mono<List<ExecutionRecord>> getRecordsWithWeeklyChunks(QueryRequest request, LocalDate startDate, LocalDate endDate) {
        List<Mono<List<ExecutionRecord>>> weeklyQueries = new ArrayList<>();
        LocalDate currentDate = startDate;

        System.out.println("Using weekly chunking strategy from " + startDate + " to " + endDate);

        while (!currentDate.isAfter(endDate)) {
            LocalDate weekEnd = currentDate.plusWeeks(1).minusDays(1);
            if (weekEnd.isAfter(endDate)) {
                weekEnd = endDate;
            }

            final LocalDate queryStart = currentDate;
            final LocalDate queryEnd = weekEnd;

            // Create a query for this week
            QueryRequest weekRequest = new QueryRequest(
                    request.getEnvironment(),
                    queryStart.toString(),
                    queryEnd.toString(),
                    request.getProcessName()
            );

            Mono<List<ExecutionRecord>> weekQuery = getSingleBatchRecords(weekRequest)
                    .doOnNext(records -> System.out.println("Week " + queryStart + " to " + queryEnd + ": " + records.size() + " records"))
                    .onErrorResume(error -> {
                        System.err.println("Error fetching records for week " + queryStart + " to " + queryEnd + ": " + error.getMessage());
                        return Mono.just(new ArrayList<>());
                    });

            weeklyQueries.add(weekQuery);
            currentDate = currentDate.plusWeeks(1);
        }

        // Execute all weekly queries and combine results
        return Mono.zip(weeklyQueries, objects -> {
            List<ExecutionRecord> allRecords = new ArrayList<>();
            for (Object obj : objects) {
                @SuppressWarnings("unchecked")
                List<ExecutionRecord> weekRecords = (List<ExecutionRecord>) obj;
                allRecords.addAll(weekRecords);
            }
            System.out.println("Weekly chunking complete. Total records: " + allRecords.size());
            return allRecords;
        });
    }

    private Map<String, Object> buildQueryWithCustomDates(QueryRequest request, String startISO, String endISO) {
        List<Map<String, Object>> nestedExpressions = new ArrayList<>();

        // Atom ID filter
        String atomId = request.getAtomId();
        if (atomId != null) {
            nestedExpressions.add(Map.of(
                    "argument", List.of(atomId),
                    "operator", "EQUALS",
                    "property", "atomId"
            ));
        }

        // Custom date range filters
        nestedExpressions.add(Map.of(
                "argument", List.of(startISO),
                "operator", "GREATER_THAN_OR_EQUAL",
                "property", "executionTime"
        ));

        nestedExpressions.add(Map.of(
                "argument", List.of(endISO),
                "operator", "LESS_THAN_OR_EQUAL",
                "property", "executionTime"
        ));

        // Process name filter (optional)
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

        return Map.of("QueryFilter", Map.of("expression", expression));
    }

    private Mono<List<ExecutionRecord>> executeCustomQuery(Map<String, Object> queryFilter) {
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
                .map(this::parseExecutionRecords);
    }

    private Map<String, Object> buildQueryAsMap(QueryRequest request) {
        return buildSimpleQueryAsMap(request);
    }

    private Map<String, Object> buildSimpleQueryAsMap(QueryRequest request) {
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

        // Process name filter (optional)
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

        return Map.of("QueryFilter", Map.of("expression", expression));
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
        record.setExecutionDuration(getIntegerValue(recordNode, "executionDuration"));

        return record;
    }

    private String getStringValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }

        if (fieldNode.isArray()) {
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
            for (JsonNode element : fieldNode) {
                if (element.isNumber()) {
                    return element.asInt();
                } else if (element.isTextual()) {
                    try {
                        return Integer.parseInt(element.asText());
                    } catch (NumberFormatException ignored) {}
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