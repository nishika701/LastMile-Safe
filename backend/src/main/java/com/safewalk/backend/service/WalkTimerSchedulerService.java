package com.safewalk.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.safewalk.backend.config.AwsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

@Service
public class WalkTimerSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(WalkTimerSchedulerService.class);
    private static final DateTimeFormatter SCHEDULER_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);

    private final SchedulerClient schedulerClient;
    private final SqsClient sqsClient;
    private final AwsProperties awsProperties;
    private final ObjectMapper objectMapper;

    private final ScheduledExecutorService localExecutor = Executors.newScheduledThreadPool(2);
    private final ConcurrentMap<String, ScheduledFuture<?>> localTimers = new ConcurrentHashMap<>();

    public WalkTimerSchedulerService(
            SchedulerClient schedulerClient,
            SqsClient sqsClient,
            AwsProperties awsProperties,
            ObjectMapper objectMapper) {
        this.schedulerClient = schedulerClient;
        this.sqsClient = sqsClient;
        this.awsProperties = awsProperties;
        this.objectMapper = objectMapper;
    }

    public String scheduleEscalation(UUID sessionId, Instant expiresAt) {
        String scheduleName = "safewalk-" + sessionId;
        String payload = buildPayload(sessionId, scheduleName);

        if (awsProperties.isSchedulerEnabled()) {
            CreateScheduleRequest request = CreateScheduleRequest.builder()
                    .name(scheduleName)
                    .scheduleExpression("at(" + SCHEDULER_AT_FORMAT.format(expiresAt) + ")")
                    .flexibleTimeWindow(FlexibleTimeWindow.builder()
                            .mode(FlexibleTimeWindowMode.OFF)
                            .build())
                    .actionAfterCompletion(ActionAfterCompletion.DELETE)
                    .target(Target.builder()
                            .arn(awsProperties.getSqsQueueArn())
                            .roleArn(awsProperties.getSchedulerRoleArn())
                            .input(payload)
                            .build())
                    .build();

            schedulerClient.createSchedule(request);
            log.info("Created EventBridge Scheduler job '{}' for session {} at {}", scheduleName, sessionId, expiresAt);
            return scheduleName;
        }

        long delayMillis = Math.max(0L, Duration.between(Instant.now(), expiresAt).toMillis());
        ScheduledFuture<?> future = localExecutor.schedule(() -> {
            localTimers.remove(scheduleName);
            dispatchToSqs(scheduleName, payload);
        }, delayMillis, TimeUnit.MILLISECONDS);

        localTimers.put(scheduleName, future);
        log.info("Scheduled zero-cost local timer '{}' -> SQS in {} ms for session {}", scheduleName, delayMillis, sessionId);
        return scheduleName;
    }

    public String rescheduleEscalation(String existingScheduleName, UUID sessionId, Instant newExpiresAt) {
        cancelEscalation(existingScheduleName);
        return scheduleEscalation(sessionId, newExpiresAt);
    }

    public void cancelEscalation(String scheduleName) {
        if (scheduleName == null || scheduleName.isBlank()) {
            return;
        }

        if (awsProperties.isSchedulerEnabled()) {
            try {
                schedulerClient.deleteSchedule(DeleteScheduleRequest.builder()
                        .name(scheduleName)
                        .build());
                log.info("Deleted EventBridge Scheduler job '{}'", scheduleName);
            } catch (ResourceNotFoundException ex) {
                log.debug("EventBridge Scheduler job '{}' already deleted or completed.", scheduleName);
            } catch (Exception ex) {
                log.warn("Failed to delete EventBridge Scheduler job '{}': {}", scheduleName, ex.getMessage());
            }
            return;
        }

        ScheduledFuture<?> future = localTimers.remove(scheduleName);
        if (future != null) {
            future.cancel(false);
            log.info("Cancelled local timer '{}'", scheduleName);
        }
    }

    private void dispatchToSqs(String scheduleName, String payload) {
        try {
            String queueUrl = sqsClient.getQueueUrl(GetQueueUrlRequest.builder()
                    .queueName(awsProperties.getSqsQueueName())
                    .build()).queueUrl();

            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(payload)
                    .build());

            log.info("Dispatched timeout message to SQS queue '{}' for schedule '{}'",
                    awsProperties.getSqsQueueName(), scheduleName);
        } catch (Exception ex) {
            log.error("Failed to dispatch timeout message to SQS for schedule '{}': {}", scheduleName, ex.getMessage(), ex);
        }
    }

    private String buildPayload(UUID sessionId, String scheduleName) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "sessionId", sessionId.toString(),
                    "scheduleName", scheduleName
            ));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize escalation payload", ex);
        }
    }
}
