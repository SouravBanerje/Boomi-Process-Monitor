package com.example.Boomi_Process_Monitor.service;

import com.example.Boomi_Process_Monitor.entity.BoomiProcess;
import com.example.Boomi_Process_Monitor.repository.BoomiProcessRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BoomiProcessService {

    private final BoomiProcessRepository repository;

    public BoomiProcessService(BoomiProcessRepository repository) {
        this.repository = repository;
    }

    /**
     * Fetch all process names sorted alphabetically
     */
    public List<String> getAllProcessNames() {
        return repository.findAllProcessNames();
    }

    /**
     * Fetch all processes sorted by name
     */
    public List<BoomiProcess> getAllProcesses() {
        return repository.findAllOrderByProcessName();
    }

    /**
     * Find a process by name
     */
    public Optional<BoomiProcess> getProcessByName(String processName) {
        return repository.findByProcessName(processName);
    }

    /**
     * Save or update a process
     */
    public BoomiProcess saveProcess(BoomiProcess process) {
        return repository.save(process);
    }

    /**
     * Delete a process by id
     */
    public void deleteProcess(Integer processId) {
        repository.deleteById(processId);
    }
}
