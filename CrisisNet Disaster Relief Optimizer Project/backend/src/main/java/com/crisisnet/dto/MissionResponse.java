package com.crisisnet.dto;

import com.crisisnet.model.Supply;
import java.util.List;

public class MissionResponse {

    private Integer      missionId;
    private List<String> routePath;
    private Double       totalDistanceKm;
    private boolean      routeFound;
    private List<Supply> selectedSupplies;
    private Integer      totalWeightUsed;
    private Integer      totalPriorityValue;
    private Integer      truckCapacity;

    public MissionResponse() {}

    // ── Builder inner class (replaces @Builder) ──────────────────
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Integer      missionId;
        private List<String> routePath;
        private Double       totalDistanceKm;
        private boolean      routeFound;
        private List<Supply> selectedSupplies;
        private Integer      totalWeightUsed;
        private Integer      totalPriorityValue;
        private Integer      truckCapacity;

        public Builder missionId(Integer v)             { this.missionId = v;           return this; }
        public Builder routePath(List<String> v)        { this.routePath = v;           return this; }
        public Builder totalDistanceKm(Double v)        { this.totalDistanceKm = v;     return this; }
        public Builder routeFound(boolean v)            { this.routeFound = v;          return this; }
        public Builder selectedSupplies(List<Supply> v) { this.selectedSupplies = v;    return this; }
        public Builder totalWeightUsed(Integer v)       { this.totalWeightUsed = v;     return this; }
        public Builder totalPriorityValue(Integer v)    { this.totalPriorityValue = v;  return this; }
        public Builder truckCapacity(Integer v)         { this.truckCapacity = v;       return this; }

        public MissionResponse build() {
            MissionResponse r = new MissionResponse();
            r.missionId          = this.missionId;
            r.routePath          = this.routePath;
            r.totalDistanceKm    = this.totalDistanceKm;
            r.routeFound         = this.routeFound;
            r.selectedSupplies   = this.selectedSupplies;
            r.totalWeightUsed    = this.totalWeightUsed;
            r.totalPriorityValue = this.totalPriorityValue;
            r.truckCapacity      = this.truckCapacity;
            return r;
        }
    }

    public Integer      getMissionId()          { return missionId; }
    public List<String> getRoutePath()          { return routePath; }
    public Double       getTotalDistanceKm()    { return totalDistanceKm; }
    public boolean      isRouteFound()          { return routeFound; }
    public List<Supply> getSelectedSupplies()   { return selectedSupplies; }
    public Integer      getTotalWeightUsed()    { return totalWeightUsed; }
    public Integer      getTotalPriorityValue() { return totalPriorityValue; }
    public Integer      getTruckCapacity()      { return truckCapacity; }

    public void setMissionId(Integer v)             { this.missionId = v; }
    public void setRoutePath(List<String> v)        { this.routePath = v; }
    public void setTotalDistanceKm(Double v)        { this.totalDistanceKm = v; }
    public void setRouteFound(boolean v)            { this.routeFound = v; }
    public void setSelectedSupplies(List<Supply> v) { this.selectedSupplies = v; }
    public void setTotalWeightUsed(Integer v)       { this.totalWeightUsed = v; }
    public void setTotalPriorityValue(Integer v)    { this.totalPriorityValue = v; }
    public void setTruckCapacity(Integer v)         { this.truckCapacity = v; }
}