package com.example.aiagent.controller;

import com.example.aiagent.model.AgentAnalysisRequest;
import com.example.aiagent.model.AgentAnalysisResponse;
import com.example.aiagent.service.OpenAiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AiAgentController {

    private final OpenAiService openAiService;

    @PostMapping("/analyze")
    public ResponseEntity<AgentAnalysisResponse> analyze(@Valid @RequestBody AgentAnalysisRequest request) {
        return ResponseEntity.ok(openAiService.analyze(request));
    }
}
