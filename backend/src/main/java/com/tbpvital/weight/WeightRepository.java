package com.tbpvital.weight;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WeightRepository extends JpaRepository<WeightEntry, Long> {

    List<WeightEntry> findAllByUser_IdOrderByMeasurementDateDescIdDesc(Long userId);

    Optional<WeightEntry> findByIdAndUser_Id(Long id, Long userId);

    Optional<WeightEntry> findFirstByUser_IdOrderByMeasurementDateDescIdDesc(Long userId);
}
