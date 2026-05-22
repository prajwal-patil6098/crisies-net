package com.crisisnet.model;

import jakarta.persistence.*;

/**
 * JPA Entity — supplies table.
 *
 * v2 additions
 * ────────────
 * inStock    → available inventory count for this item.
 *              KnapsackService only selects items where inStock > 0.
 *              MissionService decrements by 1 for each mission allocation.
 *
 * perishable → if true, KnapsackService applies a 1.3× priority boost so
 *              expiring items are dispatched before non-perishable ones.
 */
@Entity
@Table(name = "supplies")
public class Supply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "item_name", nullable = false, unique = true, length = 150)
    private String itemName;

    @Column(name = "weight_kg", nullable = false)
    private Integer weightKg;

    @Column(name = "survival_priority_value", nullable = false)
    private Integer survivalPriorityValue;

    /** Available units in the warehouse. Decremented on each mission dispatch. */
    @Column(name = "in_stock", nullable = false)
    private Integer inStock;

    /** True = item expires; Knapsack gives it a 1.3× priority multiplier. */
    @Column(name = "perishable", nullable = false)
    private Boolean perishable;

    // ── Constructors ─────────────────────────────────────────────
    public Supply() {}

    public Supply(Integer id, String itemName, Integer weightKg,
                  Integer survivalPriorityValue, Integer inStock, Boolean perishable) {
        this.id                   = id;
        this.itemName             = itemName;
        this.weightKg             = weightKg;
        this.survivalPriorityValue = survivalPriorityValue;
        this.inStock              = inStock;
        this.perishable           = perishable;
    }

    // ── Getters ──────────────────────────────────────────────────
    public Integer getId()                    { return id; }
    public String  getItemName()              { return itemName; }
    public Integer getWeightKg()              { return weightKg; }
    public Integer getSurvivalPriorityValue() { return survivalPriorityValue; }
    public Integer getInStock()               { return inStock; }
    public Boolean getPerishable()            { return perishable; }

    // ── Setters ──────────────────────────────────────────────────
    public void setId(Integer id)                          { this.id = id; }
    public void setItemName(String itemName)               { this.itemName = itemName; }
    public void setWeightKg(Integer weightKg)              { this.weightKg = weightKg; }
    public void setSurvivalPriorityValue(Integer v)        { this.survivalPriorityValue = v; }
    public void setInStock(Integer inStock)                { this.inStock = inStock; }
    public void setPerishable(Boolean perishable)          { this.perishable = perishable; }
}