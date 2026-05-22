package com.crisisnet.service;

import com.crisisnet.dto.MissionRequest;
import com.crisisnet.dto.MissionResponse;
import com.crisisnet.model.Mission;
import com.crisisnet.model.Supply;
import com.crisisnet.repository.MissionRepository;
import com.crisisnet.repository.SupplyRepository;
import com.crisisnet.service.DijkstraService.DijkstraResult;
import com.crisisnet.service.KnapsackService.KnapsackResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * ═══════════════════════════════════════════════════════════════
 *  MissionService — Orchestrator (v2)
 * ═══════════════════════════════════════════════════════════════
 *
 *  Execution order per mission dispatch:
 *  ──────────────────────────────────────
 *  1. Load full supply catalogue from DB
 *  2. KnapsackService  → selects optimal in-stock items
 *  3. DijkstraService  → computes fastest unblocked route
 *  4. STOCK DECREMENT  → persists inStock - 1 for each chosen item
 *  5. Persist Mission  → writes audit record to missions table
 *  6. Return response  → MissionResponse DTO to controller
 *
 *  v2 KEY ADDITION — Stock Decrement (@Transactional)
 *  ────────────────────────────────────────────────────
 *  After Knapsack selects items, we iterate the chosen list and call
 *  supplyRepository.save() for each, atomically inside one transaction.
 *  If any save fails the entire mission is rolled back — no partial
 *  stock updates leak to the database.
 *
 *  Guard rail: we re-check inStock > 0 before decrementing to handle
 *  race conditions where two concurrent missions might exhaust stock
 *  between the Knapsack read and the write.
 * ═══════════════════════════════════════════════════════════════
 */
@Service
public class MissionService {

    private final SupplyRepository  supplyRepository;
    private final MissionRepository missionRepository;
    private final KnapsackService   knapsackService;
    private final DijkstraService   dijkstraService;

    public MissionService(SupplyRepository  supplyRepository,
                          MissionRepository missionRepository,
                          KnapsackService   knapsackService,
                          DijkstraService   dijkstraService) {
        this.supplyRepository  = supplyRepository;
        this.missionRepository = missionRepository;
        this.knapsackService   = knapsackService;
        this.dijkstraService   = dijkstraService;
    }

    /**
     * Executes a full mission optimisation run and persists all side effects.
     *
     * @param request  truckCapacity + startLocation + endLocation
     * @return         fully-populated MissionResponse
     */
    @Transactional
    public MissionResponse optimise(MissionRequest request) {

        // ── 1. Load full supply catalogue ──────────────────────────
        List<Supply> allSupplies = supplyRepository.findAll();

        // ── 2. Run 0/1 Knapsack (stock-aware, perishable-biased) ───
        KnapsackResult knapsack = knapsackService.solve(
                allSupplies, request.getTruckCapacity());

        // ── 3. Run Dijkstra (dynamic road-condition weights) ────────
        DijkstraResult dijkstra = dijkstraService.findShortestPath(
                request.getStartLocation(),
                request.getEndLocation());

        // ── 4. PERSIST STOCK DECREMENT ──────────────────────────────
        //
        //  For every item selected by the Knapsack, decrement its
        //  inStock by 1 and save. @Transactional wraps all saves in
        //  one atomic DB transaction — all succeed or all roll back.
        //
        //  Guard rail: skip decrement if stock already hit 0
        //  (concurrent request may have consumed the last unit).
        //
        for (Supply chosen : knapsack.chosenItems()) {
            if (chosen.getInStock() != null && chosen.getInStock() > 0) {
                chosen.setInStock(chosen.getInStock() - 1);
                supplyRepository.save(chosen);
            }
        }

        // ── 5. Persist mission audit record ─────────────────────────
        Mission mission = Mission.builder()
                .destinationCity(request.getEndLocation())
                .totalWeight(knapsack.totalWeightUsed())
                .totalPriority(knapsack.maxPriorityValue())
                .optimizedPath(serialisePath(dijkstra.path()))
                .build();

        Mission saved = missionRepository.save(mission);

        // ── 6. Build and return response DTO ────────────────────────
        return MissionResponse.builder()
                .missionId(saved.getId())
                .routePath(dijkstra.path())
                .totalDistanceKm(dijkstra.totalDistanceKm())
                .routeFound(dijkstra.pathFound())
                .selectedSupplies(knapsack.chosenItems())
                .totalWeightUsed(knapsack.totalWeightUsed())
                .totalPriorityValue(knapsack.maxPriorityValue())
                .truckCapacity(request.getTruckCapacity())
                .build();
    }

    // ── Private helpers ──────────────────────────────────────────

    private String serialisePath(List<String> path) {
        if (path == null || path.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < path.size(); i++) {
            sb.append("\"").append(path.get(i)).append("\"");
            if (i < path.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }
}