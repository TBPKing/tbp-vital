package com.tbpvital.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_profile_photos")
public class UserProfilePhoto {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "image_data", nullable = false, columnDefinition = "bytea")
    private byte[] imageData;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    protected UserProfilePhoto() {
    }

    public UserProfilePhoto(Long userId, byte[] imageData, String contentType) {
        this.userId = userId;
        this.imageData = imageData;
        this.contentType = contentType;
    }

    public Long getUserId() { return userId; }
    public byte[] getImageData() { return imageData; }
    public String getContentType() { return contentType; }
}
