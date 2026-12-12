package com.shop.inventory.repository;

import com.shop.inventory.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    @Modifying
    @Query(value = "INSERT INTO processed_events (event_id, processed_at) VALUES (:eventId, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (event_id) DO NOTHING", nativeQuery = true)
    int markProcessedIfAbsent(@Param("eventId") String eventId);
}
