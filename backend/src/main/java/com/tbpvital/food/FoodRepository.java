
package com.tbpvital.food;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FoodRepository extends JpaRepository<Food, Long> {

    Optional<Food> findBySourceAndExternalId(
            String source,
            String externalId
    );

    Optional<Food> findByBarcode(String barcode);

    boolean existsBySourceAndExternalId(
            String source,
            String externalId
    );

    Page<Food> findByNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );
}
