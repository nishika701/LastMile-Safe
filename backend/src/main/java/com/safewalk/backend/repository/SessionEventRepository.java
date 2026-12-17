package com.safewalk.backend.repository;

import com.safewalk.backend.model.SessionEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionEventRepository extends JpaRepository<SessionEvent, UUID> {
    List<SessionEvent> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);
    Optional<SessionEvent> findByIdempotencyKey(String idempotencyKey);
    boolean existsByIdempotencyKey(String idempotencyKey);
}
