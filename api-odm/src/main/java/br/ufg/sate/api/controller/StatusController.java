package br.ufg.sate.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Infraestrutura")
public class StatusController {

    private final Status status;

    public StatusController(@Value("${spring.application.name}") String name,
                            @Value("${sate.version}") String version) {
        this.status = new Status(name, version, "api-odm", "RUNNING");
    }

    @Operation(summary = "Identifica a API em execução")
    @GetMapping("/api/v1/status")
    public Status status() {
        return status;
    }

    public record Status(String name, String version, String module, String status) {}
}
