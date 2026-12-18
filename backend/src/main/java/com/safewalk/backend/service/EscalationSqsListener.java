package com.safewalk.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EscalationSqsListener {

    private static final Logger log = LoggerFactory.getLogger(EscalationSqsListener.class);

    private final WalkSessionService walkSessionService;
    private final ObjectMapper objectMapper;

    public EscalationSqsListener(WalkSessionService walkSessionService, ObjectMapper objectMapper) {
        this.walkSessionService = walkSessionService;
        this.objectMapper = objectMapper;
    }

    @SqsListener("${safewalk.aws.sqs-queue-name}")
    public void onEscalationMessage(String messageBody) {
        try {
            JsonNode root = objectMapper.readTree(messageBody);
            String sessionIdText = root.path("sessionId").asText(null);
            if (sessionIdText == null || sessionIdText.isBlank()) {
                log.warn("Received SQS message without sessionId: {}", messageBody);
                return;
            }
            UUID sessionId = UUID.fromString(sessionIdText);
            log.info("SQS escalation trigger received for session {}", sessionId);
            walkSessionService.autoEscalate(sessionId, sessionIdText);
        } catch (ObjectOptimisticLockingFailureException ex) {
            log.info("SQS auto-escalation lost optimistic lock race (session likely marked SAFE concurrently).");
        } catch (Exception ex) {
            log.error("Failed to process SQS escalation message '{}': {}", messageBody, ex.getMessage(), ex);
            throw new IllegalStateException("SQS escalation processing failed", ex);
        }
    }
}
