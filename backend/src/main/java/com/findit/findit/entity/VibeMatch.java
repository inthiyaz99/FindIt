package com.findit.findit.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
    name = "vibe_matches",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_vibe_matches_pair", columnNames = {"sender_id", "receiver_id"})
    },
    indexes = {
        @Index(name = "idx_vibe_matches_receiver_status", columnList = "receiver_id, status"),
        @Index(name = "idx_vibe_matches_sender_status", columnList = "sender_id, status")
    }
)
public class VibeMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false, foreignKey = @ForeignKey(name = "fk_vibe_matches_sender"))
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false, foreignKey = @ForeignKey(name = "fk_vibe_matches_receiver"))
    private User receiver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VibeMatchStatus status = VibeMatchStatus.PENDING;

    @Column(name = "intro_note", length = 400)
    private String introNote;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public User getSender() {
        return sender;
    }

    public void setSender(User sender) {
        this.sender = sender;
    }

    public User getReceiver() {
        return receiver;
    }

    public void setReceiver(User receiver) {
        this.receiver = receiver;
    }

    public VibeMatchStatus getStatus() {
        return status;
    }

    public void setStatus(VibeMatchStatus status) {
        this.status = status;
    }

    public String getIntroNote() {
        return introNote;
    }

    public void setIntroNote(String introNote) {
        this.introNote = introNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
