package com.crisisnet.controller;

import com.crisisnet.dto.MissionRequest;
import com.crisisnet.dto.MissionResponse;
import com.crisisnet.service.MissionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller — Mission Optimisation
 *
 * Base path: /api/missions
 *
 * This is the primary endpoint of the entire system.
 * It receives mission parameters, delegates to MissionService
 * (which runs both algorithms), persists the result, and returns
 * a fully optimised mission plan as JSON.
 */
@RestController
@RequestMapping("/api/missions")
public class MissionController {

    private final MissionService missionService;

    public MissionController(MissionService missionService) {
        this.missionService = missionService;
    }

    /**
     * POST /api/missions/optimize
     *
     * Orchestrates the full mission planning workflow:
     *   1. 0/1 Knapsack  → selects optimal supplies within truck capacity
     *   2. Dijkstra      → computes shortest unblocked route
     *   3. Persists      → writes audit record to missions table
     *   4. Returns       → complete MissionResponse JSON
     *
     * Request body:
     * {
     *   "truckCapacity" : 50,
     *   "startLocation" : "Command HQ",
     *   "endLocation"   : "Kochi"
     * }
     *
     * Response: 200 OK + MissionResponse JSON
     *
     * Error handling: returns 400 if request is malformed,
     * or 500 if the algorithm encounters an unexpected state.
     */
    @PostMapping("/optimize")
    public ResponseEntity<?> optimizeMission(@RequestBody MissionRequest request) {

        // Basic input validation
        if (request.getTruckCapacity() == null || request.getTruckCapacity() <= 0) {
            return ResponseEntity.badRequest()
                    .body("truckCapacity must be a positive integer.");
        }
        if (request.getStartLocation() == null || request.getStartLocation().isBlank()) {
            return ResponseEntity.badRequest()
                    .body("startLocation must not be empty.");
        }
        if (request.getEndLocation() == null || request.getEndLocation().isBlank()) {
            return ResponseEntity.badRequest()
                    .body("endLocation must not be empty.");
        }
        if (request.getStartLocation().equalsIgnoreCase(request.getEndLocation())) {
            return ResponseEntity.badRequest()
                    .body("startLocation and endLocation must be different cities.");
        }

        MissionResponse response = missionService.optimise(request);
        return ResponseEntity.ok(response);
    }
}