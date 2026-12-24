package com.tbpvital.weight;

import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "weight_entries")
public class WeightEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private LocalDate measurementDate;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected WeightEntry() {
    }

    public WeightEntry(
            UserAccount user,
            BigDecimal weightKg,
            LocalDate measurementDate
    ) {
        this.user = user;
        this.weightKg = weightKg;
        this.measurementDate = measurementDate;
        this.createdAt = LocalDateTime.now();
    }

    public void update(
            BigDecimal weightKg,
            LocalDate measurementDate
    ) {
        this.weightKg = weightKg;
        this.measurementDate = measurementDate;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public LocalDate getMeasurementDate() {
        return measurementDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
