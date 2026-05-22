package com.crisisnet.dto;

/**
 * Request payload for PUT /api/routes/condition
 *
 * v2: isBlocked (Boolean) replaced by roadCondition (String).
 *
 * Valid roadCondition values:
 *   "CLEAR"      — road is fully passable
 *   "HEAVY_RAIN" — passable with 1.5× travel time penalty
 *   "FLOODED"    — passable with 2.5× travel time penalty
 *   "DAMAGED"    — impassable; excluded from route graph
 *
 * {
 *   "routeId"       : 1,
 *   "roadCondition" : "FLOODED"
 * }
 */
public class BlockRouteRequest {

    private Integer routeId;
    private String  roadCondition;

    public BlockRouteRequest() {}

    public BlockRouteRequest(Integer routeId, String roadCondition) {
        this.routeId       = routeId;
        this.roadCondition = roadCondition;
    }

    public Integer getRouteId()       { return routeId; }
    public String  getRoadCondition() { return roadCondition; }

    public void setRouteId(Integer routeId)           { this.routeId = routeId; }
    public void setRoadCondition(String roadCondition){ this.roadCondition = roadCondition; }

    public Object getIsBlocked() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getIsBlocked'");
    }
}