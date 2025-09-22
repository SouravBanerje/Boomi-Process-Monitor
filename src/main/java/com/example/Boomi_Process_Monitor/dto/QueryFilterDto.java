package com.example.Boomi_Process_Monitor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class QueryFilterDto {
    @NotBlank(message = "Atom ID is required")
    private String atomId;

    @NotNull(message = "Start date is required")
    private LocalDateTime startDate;

    @NotNull(message = "End date is required")
    private LocalDateTime endDate;

    // Constructors
    public QueryFilterDto() {}

    public QueryFilterDto(String atomId, LocalDateTime startDate, LocalDateTime endDate) {
        this.atomId = atomId;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    // Getters and Setters
    public String getAtomId() { return atomId; }
    public void setAtomId(String atomId) { this.atomId = atomId; }

    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }

    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
}