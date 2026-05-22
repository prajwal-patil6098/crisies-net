package com.crisisnet.controller;

import com.crisisnet.model.Location;
import com.crisisnet.repository.LocationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller — Location Catalogue
 *
 * Base path: /api/locations
 * Used by the frontend to populate the "Start City" and
 * "Target Disaster Zone" dropdown menus dynamically.
 */
@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationRepository locationRepository;

    public LocationController(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    /**
     * GET /api/locations
     * Returns all cities in the network.
     *
     * Response: 200 OK + JSON array of Location objects
     */
    @GetMapping
    public ResponseEntity<List<Location>> getAllLocations() {
        List<Location> locations = locationRepository.findAll();
        return ResponseEntity.ok(locations);
    }
}