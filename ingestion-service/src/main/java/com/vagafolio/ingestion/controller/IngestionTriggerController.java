package com.vagafolio.ingestion.controller;

import com.vagafolio.ingestion.service.IngestionOrchestratorService;
import com.vagafolio.ingestion.service.IngestionOrchestratorService.IngestionSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoint interno para acionamento manual do ciclo de ingestão.
 */
@RestController
@RequestMapping("/internal/ingestion")
@RequiredArgsConstructor
public class IngestionTriggerController {

    private final IngestionOrchestratorService orchestratorService;

    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> triggerIngestion() {
        IngestionSummary summary = orchestratorService.runIngestion();
        return ResponseEntity.ok(Map.of(
                "status", "completed",
                "collected", summary.collected(),
                "published", summary.published(),
                "discarded", summary.discarded()
        ));
    }
}
