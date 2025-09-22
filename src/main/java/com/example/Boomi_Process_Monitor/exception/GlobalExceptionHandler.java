package com.example.Boomi_Process_Monitor.exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.reactive.function.client.WebClientException;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(WebClientException.class)
    public String handleWebClientException(WebClientException ex, Model model) {
        model.addAttribute("error", "Failed to connect to Boomi API: " + ex.getMessage());
        model.addAttribute("queryRequest", new com.example.Boomi_Process_Monitor.model.QueryRequest());
        return "index";
    }

    @ExceptionHandler(Exception.class)
    public String handleGenericException(Exception ex, Model model) {
        model.addAttribute("error", "An unexpected error occurred: " + ex.getMessage());
        model.addAttribute("queryRequest", new com.example.Boomi_Process_Monitor.model.QueryRequest());
        return "index";
    }
}