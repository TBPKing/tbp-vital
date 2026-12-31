ALTER TABLE users
    ADD COLUMN display_name VARCHAR(50) NOT NULL DEFAULT 'Utilizator';

UPDATE users
SET display_name = split_part(email, '@', 1)
WHERE display_name = 'Utilizator';

CREATE TABLE user_profile_photos (
    user_id BIGINT PRIMARY KEY,
    image_data BYTEA NOT NULL,
    content_type VARCHAR(50) NOT NULL,

    CONSTRAINT fk_user_profile_photos_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    CONSTRAINT chk_user_profile_photos_content_type
        CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp'))
);
