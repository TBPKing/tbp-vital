-- Stergerea contului elimina toate datele personale asociate.
-- Identificam cheile straine dupa tabele si coloane, nu dupa numele generate de Hibernate.

DO $$
DECLARE
    relation RECORD;
    fk RECORD;
BEGIN
    FOR relation IN
        SELECT *
        FROM (VALUES
            ('user_profiles', 'user_id', 'users', 'fk_user_profiles_user'),
            ('meals', 'user_id', 'users', 'fk_meals_user'),
            ('meal_items', 'meal_id', 'meals', 'fk_meal_items_meal'),
            ('nutrition_goals', 'user_id', 'users', 'fk_nutrition_goals_user'),
            ('weight_entries', 'user_id', 'users', 'fk_weight_entries_user'),
            ('nutrition_goal_history', 'user_id', 'users', 'fk_nutrition_goal_history_user')
        ) AS relations(child_table, child_column, parent_table, new_constraint)
    LOOP
        FOR fk IN
            SELECT c.conname
            FROM pg_constraint c
            JOIN pg_attribute a
                ON a.attrelid = c.conrelid
                AND a.attnum = ANY(c.conkey)
            WHERE c.contype = 'f'
              AND c.conrelid = to_regclass(relation.child_table)
              AND c.confrelid = to_regclass(relation.parent_table)
              AND a.attname = relation.child_column
        LOOP
            EXECUTE format(
                'ALTER TABLE %I DROP CONSTRAINT %I',
                relation.child_table,
                fk.conname
            );
        END LOOP;

        EXECUTE format(
            'ALTER TABLE %I ADD CONSTRAINT %I
             FOREIGN KEY (%I) REFERENCES %I(id) ON DELETE CASCADE',
            relation.child_table,
            relation.new_constraint,
            relation.child_column,
            relation.parent_table
        );
    END LOOP;
END $$;
