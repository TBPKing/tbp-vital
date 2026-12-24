package com.tbpvital.meal;

import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "meals")
public class Meal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType mealType;

    @Column(nullable = false)
    private LocalDate mealDate;

    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(
            mappedBy = "meal",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<MealItem> items = new ArrayList<>();

    protected Meal() {
    }

    public Meal(
            UserAccount user,
            MealType mealType,
            LocalDate mealDate,
            String note
    ) {
        this.user = user;
        this.mealType = mealType;
        this.mealDate = mealDate;
        this.note = note;
        this.createdAt = LocalDateTime.now();
    }

    public void addItem(MealItem item) {
        items.add(item);
        item.setMeal(this);
    }

    public void removeItem(MealItem item) {
        items.remove(item);
        item.setMeal(null);
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public MealType getMealType() {
        return mealType;
    }

    public LocalDate getMealDate() {
        return mealDate;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<MealItem> getItems() {
        return items;
    }
}
