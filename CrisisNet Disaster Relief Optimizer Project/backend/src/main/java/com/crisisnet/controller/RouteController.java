package com.crisisnet.controller;

import com.crisisnet.dto.BlockRouteRequest;
import com.crisisnet.model.Route;
import com.crisisnet.repository.RouteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * REST Controller — Road Network Management (v2)
 *
 * Base path: /api/routes
 *
 * Endpoints:
 *   GET  /api/routes            → all routes with road condition details
 *   PUT  /api/routes/condition  → update a road's condition string
 */
@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private static final Set<String> VALID_CONDITIONS =
            Set.of("CLEAR", "HEAVY_RAIN", "FLOODED", "DAMAGED");

    private final RouteRepository routeRepository;

    public RouteController(RouteRepository routeRepository) {
        this.routeRepository = routeRepository;
    }

    /**
     * GET /api/routes
     * Returns all road segments with their current road condition.
     * Response: 200 OK + JSON array of Route objects
     */
    @GetMapping
    public ResponseEntity<List<Route>> getAllRoutes() {
        return ResponseEntity.ok(routeRepository.findAllWithLocations());
    }

    /**
     * PUT /api/routes/condition
     *
     * Updates the road condition for a specific route.
     * Valid roadCondition values: CLEAR | HEAVY_RAIN | FLOODED | DAMAGED
     *
     * Request body:
     * {
     *   "routeId"       : 3,
     *   "roadCondition" : "HEAVY_RAIN"
     * }
     *
     * Response:
     *   200 OK  + updated Route JSON
     *   400 Bad Request if roadCondition value is invalid
     *   404 Not Found if routeId doesn't exist
     */
    @PutMapping("/condition")
    public ResponseEntity<?> updateCondition(@RequestBody BlockRouteRequest request) {

        String condition = request.getRoadCondition();
        if (condition == null || !VALID_CONDITIONS.contains(condition.toUpperCase())) {
            return ResponseEntity.badRequest().body(
                    "Invalid roadCondition. Must be one of: CLEAR, HEAVY_RAIN, FLOODED, DAMAGED");
        }

        Optional<Route> optional = routeRepository.findById(request.getRouteId());
        if (optional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Route route = optional.get();
        route.setRoadCondition(condition.toUpperCase());
        return ResponseEntity.ok(routeRepository.save(route));
    }
}