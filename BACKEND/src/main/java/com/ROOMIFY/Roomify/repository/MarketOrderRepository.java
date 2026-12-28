package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.MarketOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarketOrderRepository extends JpaRepository<MarketOrder, Long> {
    List<MarketOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
}
