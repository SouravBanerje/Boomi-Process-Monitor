package com.example.Boomi_Process_Monitor.model;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class QueryRequest {
    @NotBlank(message = "Environment is required")
    private String environment;

    @NotBlank(message = "Start date is required")
    @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}",
            message = "Start date must be in format yyyy-MM-dd")
    private String startDate;

    @NotBlank(message = "End date is required")
    @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}",
            message = "End date must be in format yyyy-MM-dd")
    private String endDate;


    private String processName;

    public QueryRequest() {}

    public QueryRequest(String environment, String startDate, String endDate) {
        this.environment = environment;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public QueryRequest(String environment, String startDate, String endDate, String processName) {
        this.environment = environment;
        this.startDate = startDate;
        this.endDate = endDate;
        this.processName = processName;
    }

    // Getters and setters
    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    // Helper method to get atom ID based on environment
    public String getAtomId() {
        if ("Production".equalsIgnoreCase(environment)) {
            return "58e47187-dd6b-4cc9-b6a9-12adbe71b9b3"; // Production Atom ID
        } else if ("Dev Test".equalsIgnoreCase(environment) || "Dev".equalsIgnoreCase(environment)) {
            return "30a62030-becd-4b32-b792-a6eb9bcffddc"; // Dev Test Atom ID
        }
        return null;
    }

    // Helper method to convert user-friendly date to ISO format
    public String getFormattedStartDate() {
        if (startDate != null && !startDate.isEmpty()) {
            return startDate + "T00:00:00.000Z";
        }
        return null;
    }

    // Helper method to convert user-friendly date to ISO format for end date (end of day)
    public String getFormattedEndDate() {
        if (endDate != null && !endDate.isEmpty()) {
            return endDate + "T23:59:59.999Z";
        }
        return null;
    }
}