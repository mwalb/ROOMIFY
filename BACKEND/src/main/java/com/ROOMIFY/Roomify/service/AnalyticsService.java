package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.dto.AreaBookingDTO;
import com.ROOMIFY.Roomify.dto.PriceRangeDTO;
import com.ROOMIFY.Roomify.model.Booking;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final DateTimeFormatter YEAR_MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Autowired
    private BookingRepository bookingRepository;

    private List<Booking> loadScopedAcceptedBookings(Long ownerId) {
        if (ownerId == null) {
            return bookingRepository.findAcceptedBookingsWithRoom();
        }
        return bookingRepository.findAcceptedBookingsByOwnerOrDalali(ownerId);
    }

    // ========== PRICE RANGE ANALYTICS ==========

    public List<PriceRangeDTO> getMostFrequentPriceRanges() {
        return getMostFrequentPriceRanges(null);
    }

    public List<PriceRangeDTO> getMostFrequentPriceRanges(Long ownerId) {
        List<Booking> bookings = loadScopedAcceptedBookings(ownerId);
        Map<String, List<Double>> grouped = new LinkedHashMap<>();

        for (Booking booking : bookings) {
            Room room = booking.getRoom();
            if (room == null) continue;
            double price = room.getPrice();
            String bucket = classifyPriceRange(price);
            grouped.computeIfAbsent(bucket, k -> new ArrayList<>()).add(price);
        }

        List<PriceRangeDTO> priceRanges = new ArrayList<>();
        for (Map.Entry<String, List<Double>> entry : grouped.entrySet()) {
            List<Double> prices = entry.getValue();
            double avg = prices.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            PriceRangeDTO dto = new PriceRangeDTO();
            dto.setPriceRange(entry.getKey());
            dto.setBookingCount((long) prices.size());
            dto.setAveragePrice(avg);
            priceRanges.add(dto);
        }

        priceRanges.sort(Comparator.comparingLong(PriceRangeDTO::getBookingCount).reversed());
        return priceRanges;
    }

    private String classifyPriceRange(double price) {
        if (price < 50) return "Under $50";
        if (price <= 100) return "$50 - $100";
        if (price <= 200) return "$101 - $200";
        if (price <= 500) return "$201 - $500";
        return "Over $500";
    }

    public List<PriceRangeDTO> getMostFrequentExactPrices() {
        return getMostFrequentExactPrices(null);
    }

    public List<PriceRangeDTO> getMostFrequentExactPrices(Long ownerId) {
        List<Booking> bookings = loadScopedAcceptedBookings(ownerId);
        Map<Double, Long> counts = new HashMap<>();

        for (Booking booking : bookings) {
            Room room = booking.getRoom();
            if (room == null) continue;
            counts.merge(room.getPrice(), 1L, Long::sum);
        }

        return counts.entrySet().stream()
                .sorted(Map.Entry.<Double, Long>comparingByValue().reversed())
                .limit(10)
                .map(entry -> {
                    PriceRangeDTO dto = new PriceRangeDTO();
                    dto.setPriceRange("$" + entry.getKey());
                    dto.setBookingCount(entry.getValue());
                    dto.setAveragePrice(entry.getKey());
                    return dto;
                })
                .toList();
    }

    // ========== AREA ANALYTICS ==========

    public List<AreaBookingDTO> getMostBookedAreas() {
        return getMostBookedAreas(null);
    }

    public List<AreaBookingDTO> getMostBookedAreas(Long ownerId) {
        List<Booking> bookings = loadScopedAcceptedBookings(ownerId);
        Map<String, List<Double>> areaPrices = new HashMap<>();
        long totalCount = 0;

        for (Booking booking : bookings) {
            Room room = booking.getRoom();
            if (room == null) continue;
            String area = extractArea(room);
            if (area == null) continue;
            areaPrices.computeIfAbsent(area, k -> new ArrayList<>()).add(room.getPrice());
            totalCount++;
        }

        final long denominator = totalCount;
        List<AreaBookingDTO> areas = new ArrayList<>();
        for (Map.Entry<String, List<Double>> entry : areaPrices.entrySet()) {
            List<Double> prices = entry.getValue();
            double avg = prices.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double occupancy = denominator > 0 ? (prices.size() * 100.0 / denominator) : 0.0;

            AreaBookingDTO dto = new AreaBookingDTO();
            dto.setArea(entry.getKey());
            dto.setBookingCount((long) prices.size());
            dto.setAveragePrice(avg);
            dto.setOccupancyRate(occupancy);
            areas.add(dto);
        }

        areas.sort(Comparator.comparingLong(AreaBookingDTO::getBookingCount).reversed());
        return areas;
    }

    private String extractArea(Room room) {
        if (room.getAddress() != null && !room.getAddress().isBlank()) {
            String firstPart = room.getAddress().split(",")[0].trim();
            if (!firstPart.isEmpty()) return firstPart;
        }
        if (room.getMtaa() != null && !room.getMtaa().isBlank()) {
            return room.getMtaa().trim();
        }
        if (room.getDistrict() != null && !room.getDistrict().isBlank()) {
            return room.getDistrict().trim();
        }
        return null;
    }

    public List<AreaBookingDTO> getAveragePriceByArea() {
        List<AreaBookingDTO> areas = getMostBookedAreas(null);
        areas.sort(Comparator.comparingDouble(AreaBookingDTO::getAveragePrice).reversed());
        return areas;
    }

    // ========== TREND ANALYTICS ==========

    public List<Map<String, Object>> getMonthlyBookingTrends() {
        return getMonthlyBookingTrends(null);
    }

    public List<Map<String, Object>> getMonthlyBookingTrends(Long ownerId) {
        List<Booking> bookings = loadScopedAcceptedBookings(ownerId);
        LocalDateTime cutoff = LocalDateTime.now().minusMonths(12);
        Map<YearMonth, long[]> counts = new HashMap<>();
        Map<YearMonth, Double> revenues = new HashMap<>();

        for (Booking booking : bookings) {
            Room room = booking.getRoom();
            if (room == null || booking.getCreatedAt() == null || booking.getCreatedAt().isBefore(cutoff)) {
                continue;
            }
            YearMonth ym = YearMonth.from(booking.getCreatedAt());
            counts.computeIfAbsent(ym, k -> new long[1])[0]++;
            revenues.merge(ym, room.getPrice(), Double::sum);
        }

        return counts.keySet().stream()
                .sorted(Comparator.reverseOrder())
                .map(ym -> {
                    Map<String, Object> trend = new HashMap<>();
                    trend.put("month", ym.format(YEAR_MONTH_FORMATTER));
                    trend.put("bookingCount", counts.get(ym)[0]);
                    trend.put("totalRevenue", revenues.getOrDefault(ym, 0.0));
                    return trend;
                })
                .toList();
    }

    public List<Map<String, Object>> getMonthlyRevenueCurrentYear() {
        List<Object[]> results = bookingRepository.getMonthlyRevenueCurrentYear();
        List<Map<String, Object>> revenues = new ArrayList<>();

        for (Object[] result : results) {
            Map<String, Object> revenue = new HashMap<>();
            revenue.put("month", result[0]);
            revenue.put("totalRevenue", ((Number) result[1]).doubleValue());
            revenues.add(revenue);
        }

        return revenues;
    }

    // ========== ROOM ANALYTICS ==========

    public List<Map<String, Object>> getTopRevenueRooms() {
        return getTopRevenueRooms(null);
    }

    public List<Map<String, Object>> getTopRevenueRooms(Long ownerId) {
        List<Booking> bookings = loadScopedAcceptedBookings(ownerId);
        Map<Long, Room> roomById = new HashMap<>();
        Map<Long, Long> bookingCounts = new HashMap<>();
        Map<Long, Double> revenueSums = new HashMap<>();

        for (Booking booking : bookings) {
            Room room = booking.getRoom();
            if (room == null || room.getId() == null) continue;
            roomById.putIfAbsent(room.getId(), room);
            bookingCounts.merge(room.getId(), 1L, Long::sum);
            revenueSums.merge(room.getId(), room.getPrice(), Double::sum);
        }

        return revenueSums.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(10)
                .map(entry -> {
                    Long roomId = entry.getKey();
                    Room room = roomById.get(roomId);
                    Map<String, Object> item = new HashMap<>();
                    item.put("title", room != null ? room.getTitle() : "Room #" + roomId);
                    item.put("roomId", roomId);
                    item.put("bookingCount", bookingCounts.getOrDefault(roomId, 0L));
                    item.put("totalRevenue", entry.getValue());
                    return item;
                })
                .toList();
    }

    // ========== STATUS DISTRIBUTION ==========

    public List<Map<String, Object>> getBookingStatusDistribution() {
        List<Object[]> results = bookingRepository.getBookingStatusDistribution();
        List<Map<String, Object>> distribution = new ArrayList<>();

        for (Object[] result : results) {
            Map<String, Object> status = new HashMap<>();
            status.put("status", result[0]);
            status.put("count", ((Number) result[1]).longValue());
            distribution.add(status);
        }

        return distribution;
    }

    public Map<String, Object> getCancellationRate() {
        Double rate = bookingRepository.getCancellationRate();
        Map<String, Object> cancellationStats = new HashMap<>();
        cancellationStats.put("cancellationRate", rate != null ? rate : 0.0);
        cancellationStats.put("cancellationRateFormatted", String.format("%.2f%%", rate != null ? rate : 0.0));
        return cancellationStats;
    }

    public List<Map<String, Object>> getBookingStatusCountsByRoom(Long roomId) {
        List<Object[]> results = bookingRepository.getBookingStatusCountsByRoom(roomId);
        List<Map<String, Object>> statusCounts = new ArrayList<>();

        for (Object[] result : results) {
            Map<String, Object> status = new HashMap<>();
            status.put("status", result[0]);
            status.put("count", ((Number) result[1]).longValue());
            statusCounts.add(status);
        }

        return statusCounts;
    }

    // ========== USER ANALYTICS ==========

    public List<Map<String, Object>> getTopActiveUsers() {
        List<Object[]> results = bookingRepository.getTopActiveUsers();
        List<Map<String, Object>> topUsers = new ArrayList<>();

        for (Object[] result : results) {
            Map<String, Object> user = new HashMap<>();
            user.put("name", result[0]);
            user.put("email", result[1]);
            user.put("bookingCount", ((Number) result[2]).longValue());
            topUsers.add(user);
        }

        return topUsers;
    }

    // ========== TIME-BASED ANALYTICS ==========

    public List<Map<String, Object>> getBookingsByDayOfWeek() {
        List<Object[]> results = bookingRepository.getBookingsByDayOfWeek();
        List<Map<String, Object>> dayStats = new ArrayList<>();

        for (Object[] result : results) {
            Map<String, Object> day = new HashMap<>();
            day.put("day", result[0]);
            day.put("bookingCount", ((Number) result[1]).longValue());
            dayStats.add(day);
        }

        return dayStats;
    }

    public Map<String, Object> getAverageApprovalTime() {
        Double avgHours = bookingRepository.getAverageApprovalTimeHours();
        Map<String, Object> approvalStats = new HashMap<>();
        approvalStats.put("averageApprovalTimeHours", avgHours != null ? avgHours : 0.0);
        approvalStats.put("averageApprovalTimeFormatted", formatHours(avgHours != null ? avgHours : 0.0));
        return approvalStats;
    }

    public List<Booking> getBookingsBetweenDates(String startDate, String endDate) {
        return bookingRepository.findBookingsBetweenDatesNative(startDate, endDate);
    }

    // ========== SUMMARY DASHBOARD ==========

    public Map<String, Object> getAnalyticsDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        dashboard.put("mostFrequentPriceRanges", getMostFrequentPriceRanges());
        dashboard.put("mostBookedAreas", getMostBookedAreas());
        dashboard.put("monthlyTrends", getMonthlyBookingTrends());
        dashboard.put("topRevenueRooms", getTopRevenueRooms());
        dashboard.put("bookingStatusDistribution", getBookingStatusDistribution());
        dashboard.put("cancellationRate", getCancellationRate());
        dashboard.put("topActiveUsers", getTopActiveUsers());
        dashboard.put("bookingsByDayOfWeek", getBookingsByDayOfWeek());
        dashboard.put("averageApprovalTime", getAverageApprovalTime());
        dashboard.put("totalBookings", getTotalBookingsCount());
        dashboard.put("totalRevenue", getTotalRevenue());
        dashboard.put("pendingBookings", getPendingBookingsCount());

        return dashboard;
    }

    // ========== HELPER METHODS ==========

    public long getTotalBookingsCount() {
        return bookingRepository.count();
    }

    public long getPendingBookingsCount() {
        List<Booking> allBookings = bookingRepository.findAll();
        return allBookings.stream()
                .filter(b -> "PENDING".equals(b.getStatus()))
                .count();
    }

    public long getApprovedBookingsCount() {
        List<Object[]> statusDistribution = bookingRepository.getBookingStatusDistribution();
        for (Object[] status : statusDistribution) {
            String statusName = (String) status[0];
            if ("ACCEPTED".equals(statusName) || "CONFIRMED".equals(statusName)) {
                return ((Number) status[1]).longValue();
            }
        }
        return 0;
    }

    public double getTotalRevenue() {
        List<Map<String, Object>> topRooms = getTopRevenueRooms();
        double totalRevenue = 0;
        for (Map<String, Object> room : topRooms) {
            totalRevenue += ((Number) room.get("totalRevenue")).doubleValue();
        }
        return totalRevenue;
    }

    public double getAverageBookingValue() {
        long totalBookings = getTotalBookingsCount();
        if (totalBookings == 0) return 0;
        return getTotalRevenue() / totalBookings;
    }

    public Map<String, Object> getQuickStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBookings", getTotalBookingsCount());
        stats.put("approvedBookings", getApprovedBookingsCount());
        stats.put("pendingBookings", getPendingBookingsCount());
        stats.put("totalRevenue", String.format("$%.2f", getTotalRevenue()));
        stats.put("averageBookingValue", String.format("$%.2f", getAverageBookingValue()));
        return stats;
    }

    private String formatHours(double hours) {
        if (hours < 1) {
            int minutes = (int) (hours * 60);
            return minutes + " minute" + (minutes != 1 ? "s" : "");
        } else if (hours < 24) {
            int hrs = (int) hours;
            return hrs + " hour" + (hrs != 1 ? "s" : "");
        } else {
            int days = (int) (hours / 24);
            int remainingHours = (int) (hours % 24);
            if (remainingHours > 0) {
                return days + " day" + (days != 1 ? "s" : "") + " and " + remainingHours + " hour" + (remainingHours != 1 ? "s" : "");
            }
            return days + " day" + (days != 1 ? "s" : "");
        }
    }
}
