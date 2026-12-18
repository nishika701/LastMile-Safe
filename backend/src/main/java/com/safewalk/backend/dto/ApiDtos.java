package com.safewalk.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ApiDtos {

    private ApiDtos() {}

    public record StartWalkRequest(
            @NotBlank(message = "routeLabel is required") String routeLabel,
            @NotBlank(message = "winterTag is required") String winterTag,
            @Min(value = 10, message = "durationSeconds must be at least 10") int durationSeconds
    ) {}

    public record CheckpointRequest(
            String note,
            String s3ObjectKey
    ) {}

    public record PresignRequest(
            @NotBlank(message = "fileName is required") String fileName,
            String contentType
    ) {}

    public record PresignResponse(
            String uploadUrl,
            String objectKey,
            int expiresInSeconds
    ) {}

    public record CreateContactRequest(
            @NotBlank(message = "name is required") String name,
            @NotBlank(message = "email is required") @Email(message = "valid email is required") String email,
            String phone
    ) {}

    public record ContactResponse(
            UUID id,
            String name,
            String email,
            String phone
    ) {}

    public record ContactsOverviewResponse(
            UUID userId,
            String userName,
            String userEmail,
            List<ContactResponse> contacts
    ) {}

    public record SessionEventResponse(
            UUID id,
            String eventType,
            String note,
            String s3ObjectKey,
            String photoUrl,
            String idempotencyKey,
            Instant createdAt
    ) {}

    public record WalkSessionResponse(
            UUID id,
            String commuterName,
            String routeLabel,
            String winterTag,
            String status,
            String shareToken,
            int durationSeconds,
            Instant startedAt,
            Instant expiresAt,
            Instant completedAt,
            String scheduleName,
            Long version,
            List<SessionEventResponse> events
    ) {}
}
