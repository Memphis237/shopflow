package com.shopflow.inventory.repository;
import com.shopflow.inventory.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
