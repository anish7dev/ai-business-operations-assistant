package com.anish.ai_business_assistant.ai.action.scheduler;

import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AiActionScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(AiActionScheduler.class);

    private final AiActionService aiActionService;

    public AiActionScheduler(AiActionService aiActionService) {
        this.aiActionService = aiActionService;
    }

//    The scheduler checks for expired actions every 60 seconds by default.
    @Scheduled(fixedDelayString = "${ai.actions.expiration.interval:60000}")
    public void expirePendingActions() {

        int expiredCount = aiActionService.expirePendingActions();

        if (expiredCount > 0) {
            log.info("{} pending AI actions expired.", expiredCount);
        }
    }
}
