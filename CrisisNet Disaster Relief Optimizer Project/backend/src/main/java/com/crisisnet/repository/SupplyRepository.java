// ──────────────────────────────────────────────────────────────
// File: repository/SupplyRepository.java
// ──────────────────────────────────────────────────────────────
package com.crisisnet.repository;

import com.crisisnet.model.Supply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplyRepository extends JpaRepository<Supply, Integer> {
    // findAll() from JpaRepository is sufficient for the Knapsack use case
}