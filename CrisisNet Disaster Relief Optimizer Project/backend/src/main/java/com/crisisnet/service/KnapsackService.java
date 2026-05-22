package com.crisisnet.service;

import com.crisisnet.model.Supply;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ═══════════════════════════════════════════════════════════════
 *  KnapsackService — 0/1 Dynamic Programming Knapsack
 * ═══════════════════════════════════════════════════════════════
 *
 *  v2 UPGRADES
 *  ───────────
 *  1. STOCK AWARENESS
 *     Items where inStock = 0 are pre-filtered and NEVER entered into
 *     the DP table. You cannot allocate what does not exist in the
 *     warehouse. The decrement itself happens in MissionService after
 *     this service returns, keeping this class side-effect-free.
 *
 *  2. PERISHABLE PRIORITY BOOST
 *     Items marked perishable = true receive a 1.3× multiplier on their
 *     survivalPriorityValue when used inside the DP computation.
 *     This biases selection toward expiring items so they are dispatched
 *     BEFORE non-perishable alternatives with similar scores.
 *
 *     IMPORTANT: the boosted value is used ONLY inside the DP table.
 *     The KnapsackResult still returns the ORIGINAL survivalPriorityValue
 *     sum so the displayed total is honest to the database.
 *
 *  CORE ALGORITHM — unchanged 0/1 Bottom-Up DP
 *  ─────────────────────────────────────────────
 *  dp[i][w] = max priority using first i (in-stock) items, capacity w
 *
 *  Recurrence:
 *    weight[i] > w  → dp[i][w] = dp[i-1][w]
 *    otherwise      → dp[i][w] = max(dp[i-1][w],
 *                                    dp[i-1][w-weight[i]] + effectiveValue[i])
 *
 *  TIME  COMPLEXITY : O(n × W)   n = in-stock items, W = truck capacity
 *  SPACE COMPLEXITY : O(n × W)   2-D DP table kept for traceback
 * ═══════════════════════════════════════════════════════════════
 */
@Service
public class KnapsackService {

    /** Perishable items receive this priority multiplier inside the DP table. */
    private static final double PERISHABLE_BOOST = 1.3;

    // ── Public result ─────────────────────────────────────────────
    public record KnapsackResult(
            int          maxPriorityValue,  // sum of original (un-boosted) values
            int          totalWeightUsed,
            List<Supply> chosenItems        // Supply JPA entities; MissionService decrements these
    ) {}

    // ── Entry point ───────────────────────────────────────────────

    /**
     * Solves the 0/1 Knapsack problem with stock awareness and perishable bias.
     *
     * @param supplies       full supply catalogue from the DB
     * @param truckCapacity  maximum weight the truck can carry (integer kg)
     * @return               KnapsackResult containing chosen items and true value sum
     */
    public KnapsackResult solve(List<Supply> supplies, int truckCapacity) {

        // ── PRE-FILTER: remove out-of-stock items ─────────────────
        //
        //  Any item with inStock = null or inStock <= 0 is excluded.
        //  The DP table is built only over items that can physically be loaded.
        //
        List<Supply> available = supplies.stream()
                .filter(s -> s.getInStock() != null && s.getInStock() > 0)
                .collect(Collectors.toList());

        int n = available.size();
        int W = truckCapacity;

        if (n == 0 || W <= 0) {
            return new KnapsackResult(0, 0, new ArrayList<>());
        }

        // ── STEP 1: Build 2-D DP table ────────────────────────────
        //
        //  effectiveVal[i] = boosted value used in the DP table.
        //  For perishable items: Math.round(original × 1.3)
        //  This ensures the DP prefers to send perishables first.
        //
        int[][] dp = new int[n + 1][W + 1];

        for (int i = 1; i <= n; i++) {
            Supply item   = available.get(i - 1);
            int    wt     = item.getWeightKg();
            int    rawVal = item.getSurvivalPriorityValue();

            // Apply perishable boost only inside the DP table
            int effectiveVal = Boolean.TRUE.equals(item.getPerishable())
                    ? (int) Math.round(rawVal * PERISHABLE_BOOST)
                    : rawVal;

            for (int w = 0; w <= W; w++) {
                // Option A: skip item i
                dp[i][w] = dp[i - 1][w];

                // Option B: include item i (only if it fits)
                if (wt <= w) {
                    int ifTaken = dp[i - 1][w - wt] + effectiveVal;
                    if (ifTaken > dp[i][w]) {
                        dp[i][w] = ifTaken;
                    }
                }
            }
        }

        // ── STEP 2: Traceback to find which items were chosen ─────
        //
        //  Walk backwards from dp[n][W].
        //  If dp[i][w] != dp[i-1][w], item i was included.
        //  Reduce remaining capacity by item i's weight.
        //
        List<Supply> chosen = new ArrayList<>();
        int remaining = W;

        for (int i = n; i >= 1; i--) {
            if (dp[i][remaining] != dp[i - 1][remaining]) {
                Supply item = available.get(i - 1);
                chosen.add(item);
                remaining -= item.getWeightKg();
            }
        }

        // ── STEP 3: Compute honest totals (original, un-boosted) ──
        int trueValue  = chosen.stream().mapToInt(Supply::getSurvivalPriorityValue).sum();
        int weightUsed = chosen.stream().mapToInt(Supply::getWeightKg).sum();

        return new KnapsackResult(trueValue, weightUsed, chosen);
    }
}