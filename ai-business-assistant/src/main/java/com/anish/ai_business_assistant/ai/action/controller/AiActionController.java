package com.anish.ai_business_assistant.ai.action.controller;

import com.anish.ai_business_assistant.ai.action.dto.AiActionResponse;
import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/actions")
public class AiActionController {

    private final AiActionService aiActionService;

    public AiActionController(AiActionService aiActionService) {
        this.aiActionService = aiActionService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<AiActionResponse> getAction(@PathVariable Long id) {

        AiAction action = aiActionService.getPendingAction(id);

        return ResponseEntity.ok(AiActionResponse.from(action));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<AiActionResponse> approveAction(@PathVariable Long id) {

        AiAction action = aiActionService.approveAction(id);

        return ResponseEntity.ok(AiActionResponse.from(action));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<AiActionResponse> rejectAction(@PathVariable Long id) {

        AiAction action = aiActionService.rejectAction(id);

        return ResponseEntity.ok(AiActionResponse.from(action));
    }
}
