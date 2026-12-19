package com.safewalk.backend.controller;

import com.safewalk.backend.dto.ApiDtos.*;
import com.safewalk.backend.service.S3PresignService;
import com.safewalk.backend.service.WalkSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
public class WalkSessionController {

    private final WalkSessionService walkSessionService;
    private final S3PresignService s3PresignService;

    public WalkSessionController(WalkSessionService walkSessionService, S3PresignService s3PresignService) {
        this.walkSessionService = walkSessionService;
        this.s3PresignService = s3PresignService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WalkSessionResponse startWalk(
            @Valid @RequestBody StartWalkRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return walkSessionService.startWalk(request, idempotencyKey);
    }

    @GetMapping
    public List<WalkSessionResponse> listSessions() {
        return walkSessionService.listSessions();
    }

    @GetMapping("/{id}")
    public WalkSessionResponse getSession(@PathVariable UUID id) {
        return walkSessionService.getSession(id);
    }

    @PostMapping("/{id}/checkpoints")
    public WalkSessionResponse addCheckpoint(
            @PathVariable UUID id,
            @RequestBody(required = false) CheckpointRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        CheckpointRequest body = request != null ? request : new CheckpointRequest(null, null);
        return walkSessionService.addCheckpoint(id, body, idempotencyKey);
    }

    @PostMapping("/{id}/presign")
    public PresignResponse presignUpload(
            @PathVariable UUID id,
            @Valid @RequestBody PresignRequest request) {
        // Verify session exists before issuing presigned URL
        walkSessionService.getSession(id);
        var result = s3PresignService.createUploadUrl(id, request.fileName(), request.contentType());
        return new PresignResponse(result.uploadUrl(), result.objectKey(), result.expiresInSeconds());
    }

    @PostMapping("/{id}/extend")
    public WalkSessionResponse extendWalk(
            @PathVariable UUID id,
            @RequestBody(required = false) ExtendWalkRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        int extraSeconds = (request != null && request.extraSeconds() >= 60) ? request.extraSeconds() : 600;
        return walkSessionService.extendWalk(id, extraSeconds, idempotencyKey);
    }

    @PostMapping("/{id}/safe")
    public WalkSessionResponse markSafe(
            @PathVariable UUID id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return walkSessionService.markSafe(id, idempotencyKey);
    }

    @PostMapping("/{id}/sos")
    public WalkSessionResponse triggerSos(
            @PathVariable UUID id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return walkSessionService.triggerSos(id, idempotencyKey);
    }
}
