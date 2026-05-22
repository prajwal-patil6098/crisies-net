package com.crisisnet.controller;

import com.crisisnet.model.Supply;
import com.crisisnet.repository.SupplyRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller — Supply Catalogue
 *
 * Base path: /api/supplies
 * Used by the frontend to populate the supply preview table.
 */
@RestController
@RequestMapping("/api/supplies")
public class SupplyController {

    private final SupplyRepository supplyRepository;

    public SupplyController(SupplyRepository supplyRepository) {
        this.supplyRepository = supplyRepository;
    }

    /**
     * GET /api/supplies
     * Returns every supply item in the catalogue.
     * The frontend displays this list so operators know what's available.
     *
     * Response: 200 OK  + JSON array of Supply objects
     */
    @GetMapping
    public ResponseEntity<List<Supply>> getAllSupplies() {
        List<Supply> supplies = supplyRepository.findAll();
        return ResponseEntity.ok(supplies);
    }
}