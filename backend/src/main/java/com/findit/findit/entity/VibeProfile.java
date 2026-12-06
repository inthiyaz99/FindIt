package com.findit.findit.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
    name = "vibe_profiles",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_vibe_profiles_user", columnNames = "user_id")
    },
    indexes = {
        @Index(name = "idx_vibe_profiles_active_intent", columnList = "active, intent")
    }
)
public class VibeProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_vibe_profiles_user"))
    private User user;

    @Column(name = "display_alias", length = 80)
    private String displayAlias;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "campus_year", nullable = false, length = 40)
    private String campusYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VibeIntent intent = VibeIntent.CAMPUS_DATING;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String bio;

    @Column(nullable = false, length = 500)
    private String interests;

    @Column(name = "favorite_food", length = 150)
    private String favoriteFood;

    @Column(name = "vibe_prompt", length = 250)
    private String vibePrompt;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getDisplayAlias() {
        return displayAlias;
    }

    public void setDisplayAlias(String displayAlias) {
        this.displayAlias = displayAlias;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getCampusYear() {
        return campusYear;
    }

    public void setCampusYear(String campusYear) {
        this.campusYear = campusYear;
    }

    public VibeIntent getIntent() {
        return intent;
    }

    public void setIntent(VibeIntent intent) {
        this.intent = intent;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getInterests() {
        return interests;
    }

    public void setInterests(String interests) {
        this.interests = interests;
    }

    public String getFavoriteFood() {
        return favoriteFood;
    }

    public void setFavoriteFood(String favoriteFood) {
        this.favoriteFood = favoriteFood;
    }

    public String getVibePrompt() {
        return vibePrompt;
    }

    public void setVibePrompt(String vibePrompt) {
        this.vibePrompt = vibePrompt;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
