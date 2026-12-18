package com.safewalk.backend.service;

import com.safewalk.backend.config.AwsProperties;
import com.safewalk.backend.model.TrustedContact;
import com.safewalk.backend.model.WalkSession;
import com.safewalk.backend.repository.TrustedContactRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AlertNotificationService {

    private static final Logger log = LoggerFactory.getLogger(AlertNotificationService.class);
    private static final DateTimeFormatter IST_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm:ss a z").withZone(ZoneId.of("Asia/Kolkata"));

    private final SesClient sesClient;
    private final TrustedContactRepository trustedContactRepository;
    private final AwsProperties awsProperties;

    public AlertNotificationService(
            SesClient sesClient,
            TrustedContactRepository trustedContactRepository,
            AwsProperties awsProperties) {
        this.sesClient = sesClient;
        this.trustedContactRepository = trustedContactRepository;
        this.awsProperties = awsProperties;
    }

    public void sendEscalationAlert(WalkSession session, String triggerReason) {
        List<TrustedContact> contacts = trustedContactRepository.findByUserIdOrderByNameAsc(session.getUser().getId());
        if (contacts.isEmpty()) {
            log.warn("No trusted contacts found for user {} during escalation of session {}",
                    session.getUser().getId(), session.getId());
            return;
        }

        List<String> recipients = contacts.stream()
                .map(TrustedContact::getEmail)
                .toList();

        String subject = "[URGENT] Winter Safe-Walk Alert: " + session.getUser().getName() + " (" + triggerReason + ")";
        String body = """
                Winter Safe-Walk Check-In Alert
                --------------------------------
                Commuter: %s (%s)
                Trigger: %s
                Route: %s
                Winter Condition: %s
                Started At: %s
                Expected Check-In: %s
                Live Guardian Link Token: %s

                Please check on them immediately or view the Guardian Live Timeline.
                India Emergency Helplines: 112 (Emergency) | 1091 (Women Helpline) | 100 (Police)
                """.formatted(
                session.getUser().getName(),
                session.getUser().getEmail(),
                triggerReason,
                session.getRouteLabel(),
                session.getWinterTag(),
                IST_FORMAT.format(session.getStartedAt()),
                IST_FORMAT.format(session.getExpiresAt()),
                session.getShareToken()
        );

        try {
            SendEmailRequest emailRequest = SendEmailRequest.builder()
                    .source(awsProperties.getSesFromEmail())
                    .destination(Destination.builder().toAddresses(recipients).build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).charset("UTF-8").build())
                            .body(Body.builder()
                                    .text(Content.builder().data(body).charset("UTF-8").build())
                                    .build())
                            .build())
                    .build();

            SendEmailResponse response = sesClient.sendEmail(emailRequest);
            log.info("Sent SES escalation email (messageId={}) to {} for session {}",
                    response.messageId(), recipients, session.getId());
        } catch (Exception ex) {
            log.warn("SES alert dispatch failed for session {} (recipients={}): {}",
                    session.getId(), recipients, ex.getMessage());
        }
    }
}
