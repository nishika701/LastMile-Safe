package com.safewalk.backend.repository;

import com.safewalk.backend.model.WalkSession;
import com.safewalk.backend.model.WalkStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalkSessionRepository extends JpaRepository<WalkSession, UUID> {
    Optional<WalkSession> findByShareToken(String shareToken);
    List<WalkSession> findByUserIdOrderByStartedAtDesc(UUID userId);
    List<WalkSession> findByStatus(WalkStatus status);
}
