package com.makhubele.transportapi.run;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunEventRepository extends JpaRepository<RunEvent, Long> {
    List<RunEvent> findByRunId(Long runId);
}