-- Normalize existing names and make them unique regardless of letter casing.
UPDATE users
SET display_name = BTRIM(display_name);

-- Resolve any historical duplicates deterministically before creating the index.
WITH duplicates AS (
    SELECT id, display_name,
           ROW_NUMBER() OVER (PARTITION BY LOWER(display_name) ORDER BY id) AS position
    FROM users
)
UPDATE users AS u
SET display_name = LEFT(d.display_name, 50 - LENGTH('-' || d.id::text)) || '-' || d.id::text
FROM duplicates AS d
WHERE u.id = d.id AND d.position > 1;

CREATE UNIQUE INDEX uq_users_display_name_lower
    ON users (LOWER(display_name));
