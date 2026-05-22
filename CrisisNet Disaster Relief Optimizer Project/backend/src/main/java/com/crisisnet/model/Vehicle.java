package com.crisisnet.model;

import jakarta.persistence.*;

/**
 * JPA Entity — vehicles table.
 *
 * Represents a physical rescue truck in the field.
 * Latitude/longitude are updated in real-time as the vehicle moves.
 *
 * Status values:
 *   IDLE      → vehicle is at base, awaiting assignment
 *   EN_ROUTE  → vehicle is travelling to disaster zone
 *   ARRIVED   → vehicle has reached the destination
 */
@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "vehicle_name", nullable = false, unique = true, length = 100)
    private String vehicleName;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    /** IDLE | EN_ROUTE | ARRIVED */
    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "current_city", length = 100)
    private String currentCity;

    /** FK to missions.id — null when vehicle is IDLE. */
    @Column(name = "assigned_mission_id")
    private Integer assignedMissionId;

    // ── Constructors ──────────────────────────────────────────────
    public Vehicle() {}

    public Vehicle(Integer id, String vehicleName, Double latitude, Double longitude,
                   String status, String currentCity, Integer assignedMissionId) {
        this.id               = id;
        this.vehicleName      = vehicleName;
        this.latitude         = latitude;
        this.longitude        = longitude;
        this.status           = status;
        this.currentCity      = currentCity;
        this.assignedMissionId = assignedMissionId;
    }

    // ── Getters ───────────────────────────────────────────────────
    public Integer getId()                { return id; }
    public String  getVehicleName()       { return vehicleName; }
    public Double  getLatitude()          { return latitude; }
    public Double  getLongitude()         { return longitude; }
    public String  getStatus()            { return status; }
    public String  getCurrentCity()       { return currentCity; }
    public Integer getAssignedMissionId() { return assignedMissionId; }

    // ── Setters ───────────────────────────────────────────────────
    public void setId(Integer id)                           { this.id = id; }
    public void setVehicleName(String vehicleName)          { this.vehicleName = vehicleName; }
    public void setLatitude(Double latitude)                { this.latitude = latitude; }
    public void setLongitude(Double longitude)              { this.longitude = longitude; }
    public void setStatus(String status)                    { this.status = status; }
    public void setCurrentCity(String currentCity)          { this.currentCity = currentCity; }
    public void setAssignedMissionId(Integer id)            { this.assignedMissionId = id; }
}