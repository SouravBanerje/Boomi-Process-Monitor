package com.example.Boomi_Process_Monitor.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ExecutionRecord {
    private String executionId;
    private String processId;
    private String processName;
    private String atomId;
    private String atomName;
    private String executionTime;
    private String status;
    private String executionType;
    private Integer executionDuration;
    private String errorType;
    private String errorMessage;
    private String inboundDocumentCount;
    private String outboundDocumentCount;

    // Default constructor
    public ExecutionRecord() {}

    // Getters and setters
    public String getExecutionId() { return executionId; }
    public void setExecutionId(String executionId) { this.executionId = executionId; }

    public String getProcessId() { return processId; }
    public void setProcessId(String processId) { this.processId = processId; }

    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    public String getAtomId() { return atomId; }
    public void setAtomId(String atomId) { this.atomId = atomId; }

    public String getAtomName() { return atomName; }
    public void setAtomName(String atomName) { this.atomName = atomName; }

    public String getExecutionTime() { return executionTime; }
    public void setExecutionTime(String executionTime) { this.executionTime = executionTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getExecutionType() { return executionType; }
    public void setExecutionType(String executionType) { this.executionType = executionType; }

    public Integer getExecutionDuration() { return executionDuration; }
    public void setExecutionDuration(Integer executionDuration) { this.executionDuration = executionDuration; }

    public String getErrorType() { return errorType; }
    public void setErrorType(String errorType) { this.errorType = errorType; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getInboundDocumentCount() { return inboundDocumentCount; }
    public void setInboundDocumentCount(String inboundDocumentCount) { this.inboundDocumentCount = inboundDocumentCount; }

    public String getOutboundDocumentCount() { return outboundDocumentCount; }
    public void setOutboundDocumentCount(String outboundDocumentCount) { this.outboundDocumentCount = outboundDocumentCount; }
}