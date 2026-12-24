package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.PromoCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromoCampaignRepository extends JpaRepository<PromoCampaign, Long> {
    List<PromoCampaign> findByActiveTrueOrderByPriorityDescIdDesc();
    List<PromoCampaign> findAllByOrderByPriorityDescIdDesc();
}
