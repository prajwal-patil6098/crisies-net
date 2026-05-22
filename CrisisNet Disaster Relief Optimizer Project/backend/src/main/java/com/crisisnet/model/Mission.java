package com.crisisnet.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "missions")
public class Mission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "destination_city", nullable = false, length = 100)
    private String destinationCity;

    @Column(name = "total_weight", nullable = false)
    private Integer totalWeight;

    @Column(name = "total_priority", nullable = false)
    private Integer totalPriority;

    @Column(name = "optimized_path", nullable = false, columnDefinition = "TEXT")
    private String optimizedPath;

    @Column(name = "execution_timestamp", nullable = false)
    private LocalDateTime executionTimestamp;

    @PrePersist
    protected void onCreate() {
        this.executionTimestamp = LocalDateTime.now();
    }

    // ── Builder inner class (replaces @Builder) ──────────────────
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String  destinationCity;
        private Integer totalWeight;
        private Integer totalPriority;
        private String  optimizedPath;

        public Builder destinationCity(String v)  { this.destinationCity = v; return this; }
        public Builder totalWeight(Integer v)      { this.totalWeight = v;     return this; }
        public Builder totalPriority(Integer v)    { this.totalPriority = v;   return this; }
        public Builder optimizedPath(String v)     { this.optimizedPath = v;   return this; }

        public Mission build() {
            Mission m = new Mission();
            m.destinationCity = this.destinationCity;
            m.totalWeight     = this.totalWeight;
            m.totalPriority   = this.totalPriority;
            m.optimizedPath   = this.optimizedPath;
            return m;
        }
    }

    public Mission() {}

    public Integer       getId()               { return id; }
    public String        getDestinationCity()  { return destinationCity; }
    public Integer       getTotalWeight()      { return totalWeight; }
    public Integer       getTotalPriority()    { return totalPriority; }
    public String        getOptimizedPath()    { return optimizedPath; }
    public LocalDateTime getExecutionTimestamp(){ return executionTimestamp; }

    public void setId(Integer id)                        { this.id = id; }
    public void setDestinationCity(String v)             { this.destinationCity = v; }
    public void setTotalWeight(Integer v)                { this.totalWeight = v; }
    public void setTotalPriority(Integer v)              { this.totalPriority = v; }
    public void setOptimizedPath(String v)               { this.optimizedPath = v; }
    public void setExecutionTimestamp(LocalDateTime v)   { this.executionTimestamp = v; }
}