package org.example._k5felix_liden.controller;

import jakarta.validation.Valid;
import org.example._k5felix_liden.dto.AiAnalyzeRequestDto;
import org.example._k5felix_liden.dto.AiResponseDto;
import org.example._k5felix_liden.service.AiClientService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiClientService aiClientService;

    public AiController(AiClientService aiClientService) {
        this.aiClientService = aiClientService;
    }

    @PostMapping("/analyze")
    public AiResponseDto analyze(@Valid @RequestBody AiAnalyzeRequestDto request) {
        return aiClientService.sendUserPrompt(request.text());
    }
}
