package com.crisisnet.service;

import com.crisisnet.model.Route;
import com.crisisnet.repository.RouteRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * ═══════════════════════════════════════════════════════════════
 *  DijkstraService — Shortest Path with Dynamic Road-Condition Weights
 * ═══════════════════════════════════════════════════════════════
 *
 *  v2 UPGRADE — Dynamic Edge Weight Calculation
 *  ──────────────────────────────────────────────
 *  Instead of a binary blocked/unblocked flag, each road now carries
 *  a `roadCondition` string that determines its effective travel cost:
 *
 *    CONDITION    MULTIPLIER   MEANING
 *    ─────────────────────────────────────────────────────────────
 *    CLEAR        × 1.0        Normal speed — cost = distance
 *    HEAVY_RAIN   × 1.5        50% speed reduction due to rain
 *    FLOODED      × 2.5        Severely slowed; still passable
 *    DAMAGED      EXCLUDED     Road is structurally impassable
 *
 *  DAMAGED roads are filtered out at graph-build time — they never
 *  enter the adjacency list, so Dijkstra cannot route through them.
 *
 *  The returned `totalDistanceKm` is the EFFECTIVE TRAVEL COST
 *  (i.e., distance × multiplier), not raw physical distance.
 *  This reflects real rescue mission logistics more accurately.
 *
 *  ALGORITHM — Dijkstra with Min-Heap (PriorityQueue)
 *  ────────────────────────────────────────────────────
 *  TIME  COMPLEXITY : O((V + E) log V)
 *  SPACE COMPLEXITY : O(V + E)
 * ═══════════════════════════════════════════════════════════════
 */
@Service
public class DijkstraService {

    // Cost multipliers by road condition
    private static final double MULTIPLIER_CLEAR       = 1.0;
    private static final double MULTIPLIER_HEAVY_RAIN  = 1.5;
    private static final double MULTIPLIER_FLOODED     = 2.5;
    // DAMAGED → excluded from graph (treated as infinite cost)

    private final RouteRepository routeRepository;

    public DijkstraService(RouteRepository routeRepository) {
        this.routeRepository = routeRepository;
    }

    // ── Internal record types ────────────────────────────────────

    /** Adjacency-list edge: neighbour city + effective (weighted) cost. */
    private record Edge(String neighbour, double effectiveCost) {}

    /** Min-heap entry keyed on cumulative effective cost. */
    private record HeapNode(double cost, String city) implements Comparable<HeapNode> {
        @Override
        public int compareTo(HeapNode o) { return Double.compare(this.cost, o.cost); }
    }

    // ── Public result ────────────────────────────────────────────

    public record DijkstraResult(
            boolean      pathFound,
            List<String> path,
            double       totalDistanceKm   // effective weighted cost
    ) {}

    // ── Entry point ──────────────────────────────────────────────

    /**
     * Finds the minimum-cost unblocked path between two cities.
     * Road conditions affect edge weight; DAMAGED roads are excluded.
     *
     * @param startCity        source city name
     * @param destinationCity  target disaster-zone city name
     * @return                 DijkstraResult with ordered path + effective cost
     */
    public DijkstraResult findShortestPath(String startCity, String destinationCity) {

        // ── STEP 1: Load all routes once and build adjacency list ──
        List<Route> allRoutes = routeRepository.findAllWithLocations();
        Map<String, List<Edge>> graph = buildGraph(allRoutes);

        // ── STEP 2: Initialise Dijkstra data structures ────────────
        Map<String, Double> dist    = new HashMap<>();
        Map<String, String> prev    = new HashMap<>();
        Set<String>         visited = new HashSet<>();

        for (String city : graph.keySet()) dist.put(city, Double.MAX_VALUE);
        dist.put(startCity, 0.0);

        PriorityQueue<HeapNode> minHeap = new PriorityQueue<>();
        minHeap.offer(new HeapNode(0.0, startCity));

        // ── STEP 3: Dijkstra main loop ─────────────────────────────
        while (!minHeap.isEmpty()) {
            HeapNode current = minHeap.poll();
            String   u       = current.city();

            if (visited.contains(u)) continue;  // stale entry — skip
            visited.add(u);

            if (u.equals(destinationCity)) break;  // early exit — optimal found

            for (Edge edge : graph.getOrDefault(u, Collections.emptyList())) {
                String v       = edge.neighbour();
                double newCost = dist.get(u) + edge.effectiveCost();

                if (newCost < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, newCost);
                    prev.put(v, u);
                    minHeap.offer(new HeapNode(newCost, v));
                }
            }
        }

        // ── STEP 4: Reachability check ─────────────────────────────
        Double finalCost = dist.get(destinationCity);
        if (finalCost == null || finalCost == Double.MAX_VALUE) {
            return new DijkstraResult(false, Collections.emptyList(), 0.0);
        }

        // ── STEP 5: Path reconstruction via prev[] chain ───────────
        List<String> path = new ArrayList<>();
        String node = destinationCity;
        while (node != null) {
            path.add(node);
            node = prev.get(node);
        }
        Collections.reverse(path);

        return new DijkstraResult(true, path, finalCost);
    }

    // ── Private helpers ──────────────────────────────────────────

    /**
     * Builds the adjacency list from all DB routes.
     *
     * KEY LOGIC: each route's effective edge weight is computed by
     * multiplying physical distance × road-condition multiplier.
     * DAMAGED roads are never inserted into the graph.
     */
    private Map<String, List<Edge>> buildGraph(List<Route> routes) {
        Map<String, List<Edge>> graph = new HashMap<>();

        for (Route route : routes) {
            double effectiveCost = computeEffectiveCost(route);

            // DAMAGED roads are impassable — never enter the graph
            if (effectiveCost == Double.MAX_VALUE) {
                // Still register the source/dest as nodes (may have other edges)
                graph.computeIfAbsent(
                    route.getSourceLocation().getCityName(), k -> new ArrayList<>());
                graph.computeIfAbsent(
                    route.getDestinationLocation().getCityName(), k -> new ArrayList<>());
                continue;
            }

            String src  = route.getSourceLocation().getCityName();
            String dest = route.getDestinationLocation().getCityName();

            graph.computeIfAbsent(src,  k -> new ArrayList<>())
                 .add(new Edge(dest, effectiveCost));
            graph.computeIfAbsent(dest, k -> new ArrayList<>());
        }

        return graph;
    }

    /**
     * Computes the effective travel cost for a single road segment.
     *
     * Interview talking point:
     *   This is a form of "weighted graph transformation" — we encode
     *   domain knowledge (road hazards) directly into edge weights so
     *   the core Dijkstra algorithm stays generic and unmodified.
     *
     * @param route  the Route entity from the DB
     * @return       effective cost (physical km × multiplier), or
     *               Double.MAX_VALUE for DAMAGED roads
     */
    private double computeEffectiveCost(Route route) {
        String condition = route.getRoadCondition();
        if (condition == null) condition = "CLEAR";

        double distance = route.getDistanceKm();

        return switch (condition.toUpperCase()) {
            case "CLEAR"      -> distance * MULTIPLIER_CLEAR;
            case "HEAVY_RAIN" -> distance * MULTIPLIER_HEAVY_RAIN;
            case "FLOODED"    -> distance * MULTIPLIER_FLOODED;
            case "DAMAGED"    -> Double.MAX_VALUE;   // impassable
            default           -> distance * MULTIPLIER_CLEAR;
        };
    }
}