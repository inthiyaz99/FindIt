package com.findit.findit.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "canteen_bookings",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_canteen_booking_code", columnNames = "booking_code")
    },
    indexes = {
        @Index(name = "idx_canteen_bookings_requester", columnList = "requester_id"),
        @Index(name = "idx_canteen_bookings_partner", columnList = "partner_id"),
        @Index(name = "idx_canteen_bookings_date", columnList = "booking_date")
    }
)
public class CanteenBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_code", nullable = false, length = 24)
    private String bookingCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "canteen_spot_id", nullable = false, foreignKey = @ForeignKey(name = "fk_canteen_bookings_spot"))
    private CanteenSpot canteenSpot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false, foreignKey = @ForeignKey(name = "fk_canteen_bookings_requester"))
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false, foreignKey = @ForeignKey(name = "fk_canteen_bookings_partner"))
    private User partner;

    @Column(name = "food_choice", nullable = false, length = 180)
    private String foodChoice;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "time_slot", nullable = false, length = 40)
    private String timeSlot;

    @Column(name = "table_preference", length = 80)
    private String tablePreference;

    @Column(length = 400)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CanteenBookingStatus status = CanteenBookingStatus.PENDING;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public void setBookingCode(String bookingCode) {
        this.bookingCode = bookingCode;
    }

    public CanteenSpot getCanteenSpot() {
        return canteenSpot;
    }

    public void setCanteenSpot(CanteenSpot canteenSpot) {
        this.canteenSpot = canteenSpot;
    }

    public User getRequester() {
        return requester;
    }

    public void setRequester(User requester) {
        this.requester = requester;
    }

    public User getPartner() {
        return partner;
    }

    public void setPartner(User partner) {
        this.partner = partner;
    }

    public String getFoodChoice() {
        return foodChoice;
    }

    public void setFoodChoice(String foodChoice) {
        this.foodChoice = foodChoice;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public String getTablePreference() {
        return tablePreference;
    }

    public void setTablePreference(String tablePreference) {
        this.tablePreference = tablePreference;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public CanteenBookingStatus getStatus() {
        return status;
    }

    public void setStatus(CanteenBookingStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
