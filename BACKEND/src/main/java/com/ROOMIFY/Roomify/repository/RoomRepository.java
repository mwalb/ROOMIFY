package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    // ==================== OWNER QUERIES ====================

    // Find rooms posted by a specific user (owner)
    List<Room> findByPostedBy(Long postedBy);

    // Find all units in a building/complex
    List<Room> findByPropertyId(Long propertyId);

    // Find all available rooms
    List<Room> findByIsAvailableTrue();

    // Find all rooms by status
    List<Room> findByStatus(String status);

    // ==================== DALALI (AGENT) QUERIES ====================

    // Find properties managed by a specific dalali agent
    List<Room> findByDalaliId(Long dalaliId);

    // Find properties by dalali and status
    List<Room> findByDalaliIdAndStatus(Long dalaliId, String status);

    // Find pending properties for a dalali
    @Query("SELECT r FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'PENDING'")
    List<Room> findPendingPropertiesByDalali(@Param("dalaliId") Long dalaliId);

    // Find rented properties for a dalali
    @Query("SELECT r FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'RENTED'")
    List<Room> findRentedPropertiesByDalali(@Param("dalaliId") Long dalaliId);

    // Find available properties for a dalali
    @Query("SELECT r FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'AVAILABLE'")
    List<Room> findAvailablePropertiesByDalali(@Param("dalaliId") Long dalaliId);

    // Find rejected properties for a dalali
    @Query("SELECT r FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'REJECTED'")
    List<Room> findRejectedPropertiesByDalali(@Param("dalaliId") Long dalaliId);

    // ==================== STATISTICS QUERIES ====================

    // Count total properties by dalali
    @Query("SELECT COUNT(r) FROM Room r WHERE r.dalaliId = :dalaliId")
    int countByDalaliId(@Param("dalaliId") Long dalaliId);

    // Count active (available) properties by dalali
    @Query("SELECT COUNT(r) FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'AVAILABLE'")
    int countActiveByDalaliId(@Param("dalaliId") Long dalaliId);

    // Count pending properties by dalali
    @Query("SELECT COUNT(r) FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'PENDING'")
    int countPendingByDalaliId(@Param("dalaliId") Long dalaliId);

    // Count rented properties by dalali
    @Query("SELECT COUNT(r) FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'RENTED'")
    int countRentedByDalaliId(@Param("dalaliId") Long dalaliId);

    // Sum total commission earned by dalali
    @Query("SELECT COALESCE(SUM(r.commission), 0) FROM Room r WHERE r.dalaliId = :dalaliId AND r.status = 'RENTED'")
    Double sumCommissionByDalaliId(@Param("dalaliId") Long dalaliId);

    // Sum commission for current month
    @Query("SELECT COALESCE(SUM(r.commission), 0) FROM Room r WHERE r.dalaliId = :dalaliId " +
            "AND r.status = 'RENTED' AND FUNCTION('MONTH', r.rentedAt) = FUNCTION('MONTH', CURRENT_DATE) " +
            "AND FUNCTION('YEAR', r.rentedAt) = FUNCTION('YEAR', CURRENT_DATE)")
    Double sumMonthlyCommissionByDalaliId(@Param("dalaliId") Long dalaliId);

    // Sum total views for dalali's properties
    @Query("SELECT COALESCE(SUM(r.viewCount), 0) FROM Room r WHERE r.dalaliId = :dalaliId")
    Integer sumViewsByDalaliId(@Param("dalaliId") Long dalaliId);

    // Sum total interested tenants for dalali's properties
    @Query("SELECT COALESCE(SUM(r.interestedCount), 0) FROM Room r WHERE r.dalaliId = :dalaliId")
    Integer sumInterestedByDalaliId(@Param("dalaliId") Long dalaliId);

    // REMOVE THIS METHOD - dalaliRating doesn't exist in Room entity
    // @Query("SELECT COALESCE(AVG(r.dalaliRating), 0) FROM Room r WHERE r.dalaliId = :dalaliId AND r.dalaliRating > 0")
    // Double getAverageRatingByDalaliId(@Param("dalaliId") Long dalaliId);

    // ==================== FEATURED & PROMOTED QUERIES ====================

    // Get featured properties
    List<Room> findByFeaturedTrue();

    // Get featured properties by dalali
    List<Room> findByDalaliIdAndFeaturedTrue(Long dalaliId);

    // Get promoted properties
    List<Room> findByPromotedTrue();

    // ==================== SEARCH QUERIES ====================

    // Search properties by title or location
    @Query("SELECT r FROM Room r WHERE LOWER(r.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(r.address) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Room> searchByKeyword(@Param("keyword") String keyword);

    // Find properties by price range
    List<Room> findByPriceBetween(double minPrice, double maxPrice);

    // Find properties by location area
    @Query("SELECT r FROM Room r WHERE LOWER(r.address) LIKE LOWER(CONCAT('%', :area, '%'))")
    List<Room> findByLocationArea(@Param("area") String area);

    // ==================== UPDATE QUERIES ====================

    // Update property status
    @Modifying
    @Query("UPDATE Room r SET r.status = :status, r.updatedAt = CURRENT_TIMESTAMP WHERE r.id = :roomId")
    void updateRoomStatus(@Param("roomId") Long roomId, @Param("status") String status);

    // Increment view count
    @Modifying
    @Query("UPDATE Room r SET r.viewCount = r.viewCount + 1 WHERE r.id = :roomId")
    void incrementViewCount(@Param("roomId") Long roomId);

    // Increment interested count
    @Modifying
    @Query("UPDATE Room r SET r.interestedCount = r.interestedCount + 1 WHERE r.id = :roomId")
    void incrementInterestedCount(@Param("roomId") Long roomId);

    // ==================== VERIFICATION METHODS ====================

    // Check if room exists and is available
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Room r " +
            "WHERE r.id = :roomId AND r.status = 'AVAILABLE'")
    boolean isRoomAvailableForBooking(@Param("roomId") Long roomId);

    @Modifying
    @Transactional
    @Query("DELETE FROM Room r WHERE r.postedBy IS NULL AND r.id NOT IN (SELECT b.room.id FROM Booking b)")
    void deleteRoomsWithNoOwner();

    // Check if room belongs to dalali
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Room r " +
            "WHERE r.id = :roomId AND r.dalaliId = :dalaliId")
    boolean isRoomBelongsToDalali(@Param("roomId") Long roomId, @Param("dalaliId") Long dalaliId);

    // ==================== METADATA QUERIES ====================

    @Query("SELECT DISTINCT r.propertyType FROM Room r WHERE r.propertyType IS NOT NULL AND r.propertyType != ''")
    List<String> findDistinctPropertyTypes();

    @Query("SELECT DISTINCT r.address FROM Room r WHERE r.address IS NOT NULL AND r.address != ''")
    List<String> findDistinctAddresses();

    List<Room> findByVerificationStatus(VerificationStatus verificationStatus);

    List<Room> findByIsAvailableTrueAndVerificationStatus(VerificationStatus verificationStatus);

    List<Room> findByVerificationStatusAndStatus(VerificationStatus verificationStatus, String status);

    @Query("SELECT r FROM Room r WHERE r.dalaliId = :dalaliId OR r.postedBy = :postedBy")
    List<Room> findByDalaliIdOrPostedBy(@Param("dalaliId") Long dalaliId, @Param("postedBy") Long postedBy);

    // ==================== SPATIAL VIEWPORT DISCOVERY ====================

    /**
     * Uses JPA Specifications so optional filters (category, maxBudget, status) never bind
     * untyped NULL parameters into LOWER(...) or CONCAT(...) on PostgreSQL / Hibernate 6.
     */
    default List<Room> findRoomsInViewport(
            double minLat,
            double maxLat,
            double minLng,
            double maxLng,
            String category,
            Double maxBudget,
            String status,
            VerificationStatus verificationStatus) {
        Specification<Room> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("latitude"), minLat));
            predicates.add(cb.lessThanOrEqualTo(root.get("latitude"), maxLat));
            predicates.add(cb.greaterThanOrEqualTo(root.get("longitude"), minLng));
            predicates.add(cb.lessThanOrEqualTo(root.get("longitude"), maxLng));
            predicates.add(cb.isNotNull(root.get("latitude")));
            predicates.add(cb.notEqual(root.get("latitude"), 0.0));
            predicates.add(cb.isNotNull(root.get("longitude")));
            predicates.add(cb.notEqual(root.get("longitude"), 0.0));

            if (verificationStatus != null) {
                predicates.add(cb.equal(root.get("verificationStatus"), verificationStatus));
            }
            if (category != null && !category.isBlank()) {
                String pattern = "%" + category.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("propertyType")), pattern),
                        cb.like(cb.lower(root.get("category")), pattern)
                ));
            }
            if (maxBudget != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxBudget));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("status")), status.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return findAll(spec);
    }
}