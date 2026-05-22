// ──────────────────────────────────────────────────────────────
// File: repository/LocationRepository.java
// ──────────────────────────────────────────────────────────────
package com.crisisnet.repository;

import com.crisisnet.model.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface LocationRepository extends JpaRepository<Location, Integer> {
    Optional<Location> findByCityName(String cityName);
}