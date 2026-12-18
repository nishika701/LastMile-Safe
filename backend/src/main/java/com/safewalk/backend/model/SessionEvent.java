package com.safewalk.backend.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "session_events",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_session_events_idempotency_key", columnNames = "idempotency_key")
    }
)
public class SessionEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private WalkSession session;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @Column(length = 1000)
    private String note;

    @Column(name = "s3_object_key")
    private String s3ObjectKey;

    @Column(name = "idempotency_key", unique = true)
    private String idempotencyKey;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public SessionEvent() {}

    public SessionEvent(WalkSession session, EventType eventType, String note, String s3ObjectKey, String idempotencyKey) {
        this(session, eventType, note, s3ObjectKey, idempotencyKey, null, null);
    }

    public SessionEvent(WalkSession session, EventType eventType, String note, String s3ObjectKey, String idempotencyKey, Double latitude, Double longitude) {
        this.session = session;
        this.eventType = eventType;
        this.note = note;
        this.s3ObjectKey = s3ObjectKey;
        this.idempotencyKey = idempotencyKey;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public WalkSession getSession() { return session; }
    public void setSession(WalkSession session) { this.session = session; }

    public EventType getEventType() { return eventType; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public String getS3ObjectKey() { return s3ObjectKey; }
    public void setS3ObjectKey(String s3ObjectKey) { this.s3ObjectKey = s3ObjectKey; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
