package com.safewalk.backend;

import com.safewalk.backend.dto.ApiDtos.CheckpointRequest;
import com.safewalk.backend.dto.ApiDtos.StartWalkRequest;
import com.safewalk.backend.dto.ApiDtos.WalkSessionResponse;
import com.safewalk.backend.service.AlertNotificationService;
import com.safewalk.backend.service.WalkSessionService;
import com.safewalk.backend.service.WalkTimerSchedulerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalkSessionServiceTest {

    @Autowired
    private WalkSessionService walkSessionService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WalkTimerSchedulerService schedulerService;

    @MockitoBean
    private AlertNotificationService alertNotificationService;

    @Test
    void startWalk_andMarkSafe_cancelsScheduleAndPreventsFurtherTransitions() {
        when(schedulerService.scheduleEscalation(any(), any(Instant.class)))
                .thenReturn("safewalk-test-schedule");

        WalkSessionResponse started = walkSessionService.startWalk(
                new StartWalkRequest("North Station to Dorms", "Dense Fog", 30),
                "start-key-1"
        );

        assertThat(started.status()).isEqualTo("ACTIVE");
        assertThat(started.shareToken()).isNotBlank();
        assertThat(started.events()).hasSize(1);
        assertThat(started.events().get(0).eventType()).isEqualTo("STARTED");

        WalkSessionResponse safe = walkSessionService.markSafe(started.id(), "safe-key-1");
        assertThat(safe.status()).isEqualTo("SAFE");
        assertThat(safe.events()).hasSize(2);
        assertThat(safe.events().get(1).eventType()).isEqualTo("MARKED_SAFE");
        verify(schedulerService).cancelEscalation("safewalk-test-schedule");

        // Terminal state invariant: SAFE -> ESCALATED via SOS must fail with 409 CONFLICT
        assertThatThrownBy(() -> walkSessionService.triggerSos(started.id(), "sos-after-safe"))
                .isInstanceOf(ResponseStatusException.class);

        // Auto-escalation after SAFE must be a no-op
        walkSessionService.autoEscalate(started.id(), "sqs-msg-1");
        verifyNoInteractions(alertNotificationService);
    }

    @Test
    void checkpointIdempotencyKey_deduplicatesOfflineReplays() {
        when(schedulerService.scheduleEscalation(any(), any(Instant.class)))
                .thenReturn("safewalk-test-schedule-2");

        WalkSessionResponse started = walkSessionService.startWalk(
                new StartWalkRequest("Elm St Bridge", "Black Ice", 900),
                "start-key-2"
        );

        String replayKey = "offline-cp-" + UUID.randomUUID();
        WalkSessionResponse first = walkSessionService.addCheckpoint(
                started.id(),
                new CheckpointRequest("Crossed bridge safely", null),
                replayKey
        );
        WalkSessionResponse replay = walkSessionService.addCheckpoint(
                started.id(),
                new CheckpointRequest("Crossed bridge safely", null),
                replayKey
        );

        assertThat(first.events()).hasSize(2);
        assertThat(replay.events()).hasSize(2);
    }

    @Test
    void autoEscalate_isIdempotentAndSendsSingleSesAlert() {
        when(schedulerService.scheduleEscalation(any(), any(Instant.class)))
                .thenReturn("safewalk-test-schedule-3");

        WalkSessionResponse started = walkSessionService.startWalk(
                new StartWalkRequest("Canal Path", "Freezing Rain", 30),
                "start-key-3"
        );

        walkSessionService.autoEscalate(started.id(), "sqs-1");
        walkSessionService.autoEscalate(started.id(), "sqs-2");

        WalkSessionResponse updated = walkSessionService.getSession(started.id());
        assertThat(updated.status()).isEqualTo("ESCALATED");
        assertThat(updated.events()).hasSize(2);
        assertThat(updated.events().get(1).eventType()).isEqualTo("AUTO_ESCALATED");

        verify(alertNotificationService, times(1))
                .sendEscalationAlert(any(), eq("TIMER EXPIRED (AUTO-ESCALATION)"));
    }

    @Test
    void publicTrackAndContactsEndpoints_workEndToEnd() throws Exception {
        when(schedulerService.scheduleEscalation(any(), any(Instant.class)))
                .thenReturn("safewalk-test-schedule-4");

        mockMvc.perform(get("/api/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contacts.length()").value(2));

        String responseJson = mockMvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "routeLabel": "Library to Bus Stop",
                                  "winterTag": "Sub-zero Windchill",
                                  "durationSeconds": 30
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String shareToken = responseJson.replaceAll(".*\"shareToken\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/public/track/" + shareToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routeLabel").value("Library to Bus Stop"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }
}
