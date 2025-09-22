package com.example.Boomi_Process_Monitor.controller;
import com.example.Boomi_Process_Monitor.model.ExecutionRecord;
import com.example.Boomi_Process_Monitor.model.QueryRequest;
import com.example.Boomi_Process_Monitor.service.BoomiApiService;
import com.example.Boomi_Process_Monitor.service.BoomiProcessService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@Controller
public class BoomiVisualizerController {

    private final BoomiApiService boomiApiService;
    private final BoomiProcessService boomiProcessService;

    public BoomiVisualizerController(BoomiApiService boomiApiService, BoomiProcessService boomiProcessService) {
        this.boomiApiService = boomiApiService;
        this.boomiProcessService = boomiProcessService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("queryRequest", new QueryRequest());
        model.addAttribute("processNames", boomiProcessService.getAllProcessNames());
        return "index";
    }

    @PostMapping("/query")
    public Mono<String> queryExecutionRecords(@Valid @ModelAttribute QueryRequest queryRequest,
                                              BindingResult bindingResult,
                                              Model model) {
        // Always add process names for the dropdown
        model.addAttribute("processNames", boomiProcessService.getAllProcessNames());

        if (bindingResult.hasErrors()) {
            model.addAttribute("queryRequest", queryRequest);
            return Mono.just("index");
        }

        return boomiApiService.getExecutionRecords(queryRequest)
                .map(records -> {
                    model.addAttribute("queryRequest", queryRequest);
                    model.addAttribute("executionRecords", records);
                    model.addAttribute("recordCount", records.size());
                    return "results";
                });
    }

    @GetMapping("/api/execution-records")
    @ResponseBody
    public Mono<List<ExecutionRecord>> getExecutionRecordsApi(@RequestParam String environment,
                                                              @RequestParam String startDate,
                                                              @RequestParam String endDate,
                                                              @RequestParam(required = false) String processName) {
        QueryRequest request = new QueryRequest(environment, startDate, endDate, processName);
        return boomiApiService.getExecutionRecords(request);
    }

    @GetMapping("/api/processes")
    @ResponseBody
    public List<String> getProcessNames() {
        return boomiProcessService.getAllProcessNames();
    }



}