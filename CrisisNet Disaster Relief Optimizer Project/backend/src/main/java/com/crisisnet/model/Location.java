package com.crisisnet.model;

import jakarta.persistence.*;

@Entity
@Table(name = "locations")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "city_name", nullable = false, unique = true, length = 100)
    private String cityName;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    public Location() {}

    public Location(Integer id, String cityName, Double latitude, Double longitude) {
        this.id = id; this.cityName = cityName;
        this.latitude = latitude; this.longitude = longitude;
    }

    public Integer getId()         { return id; }
    public String  getCityName()   { return cityName; }
    public Double  getLatitude()   { return latitude; }
    public Double  getLongitude()  { return longitude; }

    public void setId(Integer id)              { this.id = id; }
    public void setCityName(String cityName)   { this.cityName = cityName; }
    public void setLatitude(Double latitude)   { this.latitude = latitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
}