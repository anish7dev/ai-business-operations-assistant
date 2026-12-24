package com.anish.ai_business_assistant.customer.dto;

import java.time.LocalDateTime;

public record CustomerResponse(Long id,
                               String name,
                               String email,
                               String company,
                               String phone,
                               LocalDateTime createdAt,
                               LocalDateTime updatedAt) {
}
