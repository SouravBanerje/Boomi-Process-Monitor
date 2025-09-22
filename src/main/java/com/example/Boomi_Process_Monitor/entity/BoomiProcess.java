package com.example.Boomi_Process_Monitor.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "boomi_process")
public class BoomiProcess {

    @Id
    @Column(name = "process_id")
    private Integer processId;

    @Column(name = "process_name", length = 50)
    private String processName;

    public BoomiProcess() {}

    public BoomiProcess(Integer processId, String processName) {
        this.processId = processId;
        this.processName = processName;
    }

    public Integer getProcessId() { return processId; }
    public void setProcessId(Integer processId) { this.processId = processId; }

    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    @Override
    public String toString() {
        return "BoomiProcess{" +
                "processId=" + processId +
                ", processName='" + processName + '\'' +
                '}';
    }
}