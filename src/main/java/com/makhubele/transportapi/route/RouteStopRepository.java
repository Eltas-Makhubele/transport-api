package com.makhubele.transportapi.route;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RouteStopRepository extends JpaRepository<RouteStop, Long> {
    List<RouteStop> findByRouteIdOrderByStopOrder(Long routeId);
    long countByRouteId(Long routeId);
    boolean existsByRouteIdAndStudentId(Long routeId, Long studentId);
}