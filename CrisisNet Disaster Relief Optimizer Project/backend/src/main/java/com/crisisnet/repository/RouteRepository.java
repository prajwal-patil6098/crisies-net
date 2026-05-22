package com.crisisnet.repository;

import com.crisisnet.model.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RouteRepository extends JpaRepository<Route, Integer> {

    /**
     * Eagerly fetch source and destination Location objects in one JPQL JOIN,
     * avoiding N+1 queries when DijkstraService iterates every route.
     */
    @Query("SELECT r FROM Route r JOIN FETCH r.sourceLocation JOIN FETCH r.destinationLocation")
    List<Route> findAllWithLocations();
}