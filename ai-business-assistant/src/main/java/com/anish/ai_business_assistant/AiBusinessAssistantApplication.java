package com.anish.ai_business_assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class AiBusinessAssistantApplication {

	public static void main(String[] args) {
		SpringApplication.run(AiBusinessAssistantApplication.class, args);
	}

}
