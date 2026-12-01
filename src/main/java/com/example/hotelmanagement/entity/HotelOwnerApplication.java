
package com.example.hotelmanagement.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "hotel_owner_applications")
public class HotelOwnerApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 150)
    private String hotelName;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 15)
    private String contactNumber;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal roomPrice;

    @Column(nullable = false)
    private Integer totalRooms;

    @Column(length = 500)
    private String hotelImagePath;

    @Column(length = 500)
    private String ownershipDocumentPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OwnerApplicationStatus status = OwnerApplicationStatus.PENDING;

    @Column(length = 500)
    private String adminRemark;

    private LocalDateTime submittedAt;

    private LocalDateTime reviewedAt;

    @PrePersist
    protected void onCreate() {
        submittedAt = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getHotelName() {
        return hotelName;
    }

    public void setHotelName(String hotelName) {
        this.hotelName = hotelName;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public String getHotelImagePath() {
        return hotelImagePath;
    }

    public void setHotelImagePath(String hotelImagePath) {
        this.hotelImagePath = hotelImagePath;
    }

    public String getOwnershipDocumentPath() {
        return ownershipDocumentPath;
    }

    public void setOwnershipDocumentPath(String ownershipDocumentPath) {
        this.ownershipDocumentPath = ownershipDocumentPath;
    }

    public OwnerApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(OwnerApplicationStatus status) {
        this.status = status;
    }

    public String getAdminRemark() {
        return adminRemark;
    }

    public void setAdminRemark(String adminRemark) {
        this.adminRemark = adminRemark;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public BigDecimal getRoomPrice() {
        return roomPrice;
    }

    public void setRoomPrice(BigDecimal roomPrice) {
        this.roomPrice = roomPrice;
    }

    public Integer getTotalRooms() {
        return totalRooms;
    }

    public void setTotalRooms(Integer totalRooms) {
        this.totalRooms = totalRooms;
    }
}
