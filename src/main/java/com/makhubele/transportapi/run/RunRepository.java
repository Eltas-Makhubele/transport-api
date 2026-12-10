package com.makhubele.transportapi.run;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RunRepository extends JpaRepository<Run, Long> {
    boolean existsByRouteIdAndRunDate(Long routeId, LocalDate runDate);
    List<Run> findByRouteDriverIdAndRunDate(Long driverId, LocalDate runDate);
}