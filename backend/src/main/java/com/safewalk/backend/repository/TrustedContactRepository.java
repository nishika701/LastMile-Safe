package com.safewalk.backend.repository;

import com.safewalk.backend.model.TrustedContact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TrustedContactRepository extends JpaRepository<TrustedContact, UUID> {
    List<TrustedContact> findByUserIdOrderByNameAsc(UUID userId);
}
