package com.crisisnet.dto;

public class MissionRequest {

    private Integer truckCapacity;
    private String  startLocation;
    private String  endLocation;

    public MissionRequest() {}

    public MissionRequest(Integer truckCapacity, String startLocation, String endLocation) {
        this.truckCapacity = truckCapacity;
        this.startLocation = startLocation;
        this.endLocation   = endLocation;
    }

    public Integer getTruckCapacity()  { return truckCapacity; }
    public String  getStartLocation()  { return startLocation; }
    public String  getEndLocation()    { return endLocation; }

    public void setTruckCapacity(Integer truckCapacity) { this.truckCapacity = truckCapacity; }
    public void setStartLocation(String startLocation)  { this.startLocation = startLocation; }
    public void setEndLocation(String endLocation)      { this.endLocation = endLocation; }
}