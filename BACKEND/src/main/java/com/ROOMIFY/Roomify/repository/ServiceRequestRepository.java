package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.ServiceRequest;
import com.ROOMIFY.Roomify.model.ServiceRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    List<ServiceRequest> findByClientUserIdOrderByCreatedAtDesc(Long clientUserId);
    List<ServiceRequest> findByFundiUserIdOrderByCreatedAtDesc(Long fundiUserId);
    List<ServiceRequest> findByQuickRequestGroupIdAndIdNot(String quickRequestGroupId, Long id);
    List<ServiceRequest> findByFundiUserIdAndRatingIsNotNull(Long fundiUserId);
    List<ServiceRequest> findByShopIdAndRatingIsNotNull(Long shopId);
    long countByFundiUserIdAndStatus(Long fundiUserId, ServiceRequestStatus status);
}
