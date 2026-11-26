package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.agent.AgentChatRequest;
import com.vagafolio.core.dto.agent.AgentChatResponse;
import com.vagafolio.core.dto.agent.AgentSummaryResponse;
import com.vagafolio.core.service.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @GetMapping("/summary")
    public ResponseEntity<AgentSummaryResponse> getSummary(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(agentService.getSummary(principal.getId()));
    }

    @PostMapping("/chat")
    public ResponseEntity<AgentChatResponse> chat(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AgentChatRequest request) {
        return ResponseEntity.ok(agentService.chat(principal.getId(), request));
    }
}
