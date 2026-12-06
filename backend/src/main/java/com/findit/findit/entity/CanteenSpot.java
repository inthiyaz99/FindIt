package com.findit.findit.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "canteen_spots",
    indexes = {
        @Index(name = "idx_canteen_spots_active", columnList = "active")
    }
)
public class CanteenSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "campus_zone", nullable = false, length = 120)
    private String campusZone;

    @Column(nullable = false, length = 400)
    private String description;

    @Column(name = "food_options", nullable = false, length = 600)
    private String foodOptions;

    @Column(name = "seating_vibe", nullable = false, length = 120)
    private String seatingVibe;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCampusZone() {
        return campusZone;
    }

    public void setCampusZone(String campusZone) {
        this.campusZone = campusZone;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFoodOptions() {
        return foodOptions;
    }

    public void setFoodOptions(String foodOptions) {
        this.foodOptions = foodOptions;
    }

    public String getSeatingVibe() {
        return seatingVibe;
    }

    public void setSeatingVibe(String seatingVibe) {
        this.seatingVibe = seatingVibe;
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
}
