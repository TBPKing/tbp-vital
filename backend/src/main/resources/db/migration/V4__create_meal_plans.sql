CREATE TABLE meal_plans (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    saved_meal_id BIGINT NOT NULL REFERENCES saved_meals(id) ON DELETE CASCADE,
    planned_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    consumed_at TIMESTAMP,
    diary_meal_id BIGINT REFERENCES meals(id) ON DELETE SET NULL
);

CREATE INDEX idx_meal_plans_user_date
    ON meal_plans(user_id, planned_date);

CREATE INDEX idx_meal_plans_saved_meal
    ON meal_plans(saved_meal_id);
