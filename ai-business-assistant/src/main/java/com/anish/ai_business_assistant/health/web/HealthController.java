package com.anish.ai_business_assistant.health.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

	@GetMapping
	public HealthResponse health() {
		return new HealthResponse("UP", "AI Business Operations Assistant");
	}

}
