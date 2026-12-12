package com.grocery.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ValidationProbeController {

    @PostMapping("/api/v1/system/validation-probe")
    void create(@Valid @RequestBody ProbeRequest request) {
    }

    public record ProbeRequest(@NotBlank String name) {
    }
}
