package com.crisisnet.controller;

import com.crisisnet.model.Vehicle;
import com.crisisnet.repository.VehicleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * REST Controller — Vehicle Fleet Management
 *
 * Endpoints:
 *   GET  /api/vehicles              → all vehicles with current position
 *   PUT  /api/vehicles/{id}         → update position, status, city
 *   POST /api/vehicles/{id}/dispatch → set EN_ROUTE + assign mission
 *   POST /api/vehicles/{id}/arrive  → set ARRIVED + update city
 *   POST /api/vehicles/{id}/reset   → set IDLE + clear mission
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private static final Set<String> VALID_STATUSES = Set.of("IDLE", "EN_ROUTE", "ARRIVED");

    private final VehicleRepository vehicleRepository;

    public VehicleController(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    /** GET /api/vehicles — returns full fleet with live coordinates. */
    @GetMapping
    public ResponseEntity<List<Vehicle>> getAllVehicles() {
        return ResponseEntity.ok(vehicleRepository.findAll());
    }

    /**
     * PUT /api/vehicles/{id}
     * Update a vehicle's position and/or status.
     *
     * Request body (all fields optional):
     * {
     *   "latitude"    : 10.5276,
     *   "longitude"   : 76.2144,
     *   "status"      : "EN_ROUTE",
     *   "currentCity" : "Thrissur",
     *   "assignedMissionId" : 3
     * }
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateVehicle(@PathVariable Integer id,
                                           @RequestBody Map<String, Object> body) {
        Optional<Vehicle> opt = vehicleRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Vehicle v = opt.get();

        if (body.containsKey("latitude"))
            v.setLatitude(((Number) body.get("latitude")).doubleValue());
        if (body.containsKey("longitude"))
            v.setLongitude(((Number) body.get("longitude")).doubleValue());
        if (body.containsKey("currentCity"))
            v.setCurrentCity((String) body.get("currentCity"));
        if (body.containsKey("assignedMissionId")) {
            Object mid = body.get("assignedMissionId");
            v.setAssignedMissionId(mid == null ? null : ((Number) mid).intValue());
        }
        if (body.containsKey("status")) {
            String status = ((String) body.get("status")).toUpperCase();
            if (!VALID_STATUSES.contains(status))
                return ResponseEntity.badRequest().body("Invalid status: " + status);
            v.setStatus(status);
        }

        return ResponseEntity.ok(vehicleRepository.save(v));
    }

    /**
     * POST /api/vehicles/{id}/dispatch
     * Marks the vehicle EN_ROUTE and assigns it to a mission.
     * Body: { "missionId": 3, "destinationCity": "Kochi" }
     */
    @PostMapping("/{id}/dispatch")
    public ResponseEntity<?> dispatch(@PathVariable Integer id,
                                      @RequestBody Map<String, Object> body) {
        Optional<Vehicle> opt = vehicleRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Vehicle v = opt.get();
        v.setStatus("EN_ROUTE");
        if (body.containsKey("missionId"))
            v.setAssignedMissionId(((Number) body.get("missionId")).intValue());

        return ResponseEntity.ok(vehicleRepository.save(v));
    }

    /**
     * POST /api/vehicles/{id}/arrive
     * Marks vehicle ARRIVED and updates its city.
     * Body: { "city": "Kochi" }
     */
    @PostMapping("/{id}/arrive")
    public ResponseEntity<?> arrive(@PathVariable Integer id,
                                    @RequestBody Map<String, Object> body) {
        Optional<Vehicle> opt = vehicleRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Vehicle v = opt.get();
        v.setStatus("ARRIVED");
        if (body.containsKey("city"))    v.setCurrentCity((String) body.get("city"));
        if (body.containsKey("latitude"))
            v.setLatitude(((Number) body.get("latitude")).doubleValue());
        if (body.containsKey("longitude"))
            v.setLongitude(((Number) body.get("longitude")).doubleValue());

        return ResponseEntity.ok(vehicleRepository.save(v));
    }

    /**
     * POST /api/vehicles/{id}/reset
     * Returns vehicle to IDLE state and clears mission assignment.
     */
    @PostMapping("/{id}/reset")
    public ResponseEntity<?> reset(@PathVariable Integer id) {
        Optional<Vehicle> opt = vehicleRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Vehicle v = opt.get();
        v.setStatus("IDLE");
        v.setAssignedMissionId(null);

        return ResponseEntity.ok(vehicleRepository.save(v));
    }
}