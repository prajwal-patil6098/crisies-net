package com.crisisnet.model;

import jakarta.persistence.*;

/**
 * JPA Entity — routes table.
 *
 * v2 change
 * ─────────
 * isBlocked (Boolean) removed.
 * roadCondition (String) added — four legal values:
 *   "CLEAR"      → passable, no delay   (cost multiplier ×1.0)
 *   "HEAVY_RAIN" → passable with delay  (cost multiplier ×1.5)
 *   "FLOODED"    → severely slowed      (cost multiplier ×2.5)
 *   "DAMAGED"    → impassable, excluded from Dijkstra graph entirely
 *
 * DijkstraService reads this field when computing edge weights.
 */
@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_location_id", nullable = false)
    private Location sourceLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_location_id", nullable = false)
    private Location destinationLocation;

    @Column(name = "distance_km", nullable = false)
    private Double distanceKm;

    /**
     * Road passability condition.
     * Allowed values: CLEAR | HEAVY_RAIN | FLOODED | DAMAGED
     * Defaults to "CLEAR" for any unset / legacy row.
     */
    @Column(name = "road_condition", nullable = false, length = 20)
    private String roadCondition;

    // ── Constructors ─────────────────────────────────────────────
    public Route() {}

    public Route(Integer id, Location sourceLocation, Location destinationLocation,
                 Double distanceKm, String roadCondition) {
        this.id                  = id;
        this.sourceLocation      = sourceLocation;
        this.destinationLocation = destinationLocation;
        this.distanceKm          = distanceKm;
        this.roadCondition       = roadCondition;
    }

    // ── Getters ──────────────────────────────────────────────────
    public Integer  getId()                  { return id; }
    public Location getSourceLocation()      { return sourceLocation; }
    public Location getDestinationLocation() { return destinationLocation; }
    public Double   getDistanceKm()          { return distanceKm; }
    public String   getRoadCondition()       { return roadCondition; }

    // ── Setters ──────────────────────────────────────────────────
    public void setId(Integer id)                            { this.id = id; }
    public void setSourceLocation(Location sourceLocation)   { this.sourceLocation = sourceLocation; }
    public void setDestinationLocation(Location dest)        { this.destinationLocation = dest; }
    public void setDistanceKm(Double distanceKm)             { this.distanceKm = distanceKm; }
    public void setRoadCondition(String roadCondition)       { this.roadCondition = roadCondition; }

    public void setIsBlocked(Object isBlocked) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'setIsBlocked'");
    }
}