package com.example.Boomi_Process_Monitor.config;

import com.example.Boomi_Process_Monitor.util.FlexibleFieldDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();

        // Register deserializer for flexible field handling
        module.addDeserializer(Integer.class, new FlexibleFieldDeserializer.IntegerDeserializer());
        module.addDeserializer(String.class, new FlexibleFieldDeserializer.StringDeserializer());

        mapper.registerModule(module);
        return mapper;
    }
}