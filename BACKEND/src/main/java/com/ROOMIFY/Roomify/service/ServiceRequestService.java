package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.dto.FundiListingDTO;
import com.ROOMIFY.Roomify.dto.ServiceRequestCreateRequest;
import com.ROOMIFY.Roomify.dto.ServiceRequestDTO;
import com.ROOMIFY.Roomify.model.*;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.ServiceRequestRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ServiceRequestService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private ShopRepository shopRepository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired(required = false)
    private NotificationService notificationService;

    // =========================================================================
    // FIND & RANK FUNDIS
    // =========================================================================

    public List<FundiListingDTO> findFundis(String category, Double lat, Double lng, boolean verifiedOnly) {
        List<Shop> allShops = shopRepository.findAll();
        List<Furniture> allFurniture = furnitureRepository.findAll();

        Set<Long> ownerIds = allShops.stream()
                .map(Shop::getOwnerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> ownerMap = ownerIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(ownerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        Map<Long, List<Furniture>> cardsByShopId = new HashMap<>();
        Map<Long, List<Furniture>> cardsByUserId = new HashMap<>();
        for (Furniture f : allFurniture) {
            if (f.getStatus() != null && !"AVAILABLE".equalsIgnoreCase(f.getStatus())) {
                continue;
            }
            if (f.getShopId() != null) {
                cardsByShopId.computeIfAbsent(f.getShopId(), k -> new ArrayList<>()).add(f);
            }
            if (f.getPostedBy() != null) {
                cardsByUserId.computeIfAbsent(f.getPostedBy(), k -> new ArrayList<>()).add(f);
            }
        }

        List<FundiListingDTO> results = new ArrayList<>();
        for (Shop shop : allShops) {
            User owner = shop.getOwnerId() != null ? ownerMap.get(shop.getOwnerId()) : null;
            if (!isFundiProfile(shop, owner)) {
                continue;
            }

            boolean isVerified = shop.isVerified() || (owner != null && owner.isVerified());
            if (verifiedOnly && !isVerified) {
                continue;
            }

            List<Furniture> rateCards = collectRateCards(shop, cardsByShopId, cardsByUserId);
            if (!matchesServiceCategory(category, shop, rateCards)) {
                continue;
            }

            FundiListingDTO dto = new FundiListingDTO();
            dto.setShopId(shop.getId());
            dto.setFundiUserId(shop.getOwnerId());
            dto.setName(shop.getName() != null && !shop.getName().isBlank()
                    ? shop.getName()
                    : (owner != null ? owner.getName() : "Fundi"));
            dto.setCategory(shop.getSellerCategory() != null ? shop.getSellerCategory() : "Fundi / Service");
            dto.setDescription(shop.getDescription());
            dto.setAddress(shop.getAddress());
            dto.setLatitude(shop.getLatitude());
            dto.setLongitude(shop.getLongitude());
            dto.setContactPhone(shop.getContactPhone() != null ? shop.getContactPhone() : (owner != null ? owner.getPhone() : null));
            dto.setWhatsappPhone(shop.getWhatsappPhone() != null ? shop.getWhatsappPhone() : dto.getContactPhone());
            dto.setLogoUrl(shop.getLogoUrl());
            dto.setImages(shop.getImages() != null ? new ArrayList<>(shop.getImages()) : new ArrayList<>());
            dto.setVerified(isVerified);

            double rating = shop.getRating() > 0.0
                    ? shop.getRating()
                    : (owner != null && owner.getRating() != null ? owner.getRating() : 0.0);
            dto.setRating(rating);
            dto.setRatingCount(shop.getRatingCount());

            if (lat != null && lng != null && (shop.getLatitude() != 0.0 || shop.getLongitude() != 0.0)) {
                dto.setDistanceKm(Math.round(haversineKm(lat, lng, shop.getLatitude(), shop.getLongitude()) * 100.0) / 100.0);
            } else {
                dto.setDistanceKm(null);
            }

            List<FundiListingDTO.RateCardItemDTO> cardDtos = rateCards.stream()
                    .map(f -> new FundiListingDTO.RateCardItemDTO(
                            f.getId(),
                            f.getTitle(),
                            f.getDescription(),
                            f.getPrice(),
                            f.getCategory()
                    ))
                    .collect(Collectors.toList());
            dto.setRateCards(cardDtos);
            results.add(dto);
        }

        // Rank by: 1) distance ascending (nulls last), 2) rating descending, 3) verified status
        results.sort((a, b) -> {
            if (lat != null && lng != null) {
                Double da = a.getDistanceKm();
                Double db = b.getDistanceKm();
                if (da != null && db != null) {
                    int cmp = Double.compare(da, db);
                    if (cmp != 0) return cmp;
                } else if (da != null) {
                    return -1;
                } else if (db != null) {
                    return 1;
                }
            }
            int ratingCmp = Double.compare(b.getRating(), a.getRating());
            if (ratingCmp != 0) return ratingCmp;
            return Boolean.compare(b.isVerified(), a.isVerified());
        });

        return results;
    }

    // =========================================================================
    // CREATE REQUEST (DIRECT OR QUICK REQUEST)
    // =========================================================================

    @Transactional
    public ServiceRequestDTO createDirectRequest(User client, ServiceRequestCreateRequest req) {
        if (req.isQuickRequest()) {
            List<ServiceRequestDTO> created = createQuickRequest(client, req);
            return created.get(0);
        }

        validateCreateInput(client, req);

        Long fundiUserId = req.getFundiUserId();
        Shop shop = null;
        if (req.getShopId() != null) {
            shop = shopRepository.findById(req.getShopId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fundi profile not found"));
            if (fundiUserId == null) {
                fundiUserId = shop.getOwnerId();
            }
        }

        if (fundiUserId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target Fundi is required");
        }
        if (fundiUserId.equals(client.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot send a service request to yourself");
        }

        User fundi = userRepository.findById(fundiUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fundi user not found"));
        if (shop == null) {
            List<Shop> fundiShops = shopRepository.findByOwnerId(fundiUserId);
            if (!fundiShops.isEmpty()) {
                shop = fundiShops.get(0);
            }
        }

        ServiceRequest saved = saveNewRequest(client, fundi, shop, req, null);
        notifyParty(
                fundi.getId(),
                "New " + saved.getServiceCategory() + " Request",
                clientLabel(client) + " requested service at " + saved.getAddress(),
                saved.getId()
        );
        return ServiceRequestDTO.fromEntity(saved, client, fundi, shop);
    }

    @Transactional
    public List<ServiceRequestDTO> createQuickRequest(User client, ServiceRequestCreateRequest req) {
        validateCreateInput(client, req);

        List<FundiListingDTO> candidates = findFundis(
                req.getServiceCategory(),
                req.getLatitude(),
                req.getLongitude(),
                true
        ).stream()
                .filter(f -> f.getFundiUserId() != null && !f.getFundiUserId().equals(client.getId()))
                .limit(3)
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No verified Fundis available for " + req.getServiceCategory()
            );
        }

        String groupId = UUID.randomUUID().toString();
        List<ServiceRequestDTO> createdDtos = new ArrayList<>();

        for (FundiListingDTO candidate : candidates) {
            User fundi = userRepository.findById(candidate.getFundiUserId()).orElse(null);
            if (fundi == null) continue;
            Shop shop = candidate.getShopId() != null ? shopRepository.findById(candidate.getShopId()).orElse(null) : null;

            ServiceRequest saved = saveNewRequest(client, fundi, shop, req, groupId);
            notifyParty(
                    fundi.getId(),
                    "Quick " + saved.getServiceCategory() + " Job Available",
                    clientLabel(client) + " sent a quick request at " + saved.getAddress() + ". First Fundi to accept gets the job!",
                    saved.getId()
            );
            createdDtos.add(ServiceRequestDTO.fromEntity(saved, client, fundi, shop));
        }

        if (createdDtos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not dispatch quick request to Fundis");
        }
        return createdDtos;
    }

    // =========================================================================
    // QUERIES
    // =========================================================================

    public List<ServiceRequestDTO> getMyRequests(User client) {
        return toDTOList(serviceRequestRepository.findByClientUserIdOrderByCreatedAtDesc(client.getId()));
    }

    public List<ServiceRequestDTO> getIncomingRequests(User fundi) {
        return toDTOList(serviceRequestRepository.findByFundiUserIdOrderByCreatedAtDesc(fundi.getId()));
    }

    public ServiceRequestDTO getById(Long id, User caller) {
        ServiceRequest sr = getOwnedOrThrow(id);
        if (!sr.getClientUserId().equals(caller.getId()) && !sr.getFundiUserId().equals(caller.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this service request");
        }
        return toDTOList(List.of(sr)).get(0);
    }

    // =========================================================================
    // STATE TRANSITIONS (STRICT SERVER ENFORCEMENT)
    // =========================================================================

    @Transactional
    public ServiceRequestDTO acceptRequest(Long id, User caller, Double agreedPrice) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireFundi(sr, caller);
        requireStatus(sr, ServiceRequestStatus.REQUESTED, ServiceRequestStatus.ACCEPTED);

        if (agreedPrice != null) {
            if (agreedPrice <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agreed price must be positive");
            }
            sr.setAgreedPrice(agreedPrice);
        } else if (sr.getAgreedPrice() == null && sr.getQuotedPrice() != null) {
            sr.setAgreedPrice(sr.getQuotedPrice());
        }

        sr.setStatus(ServiceRequestStatus.ACCEPTED);
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        // If this was part of a Quick Request group, close sibling requests atomically in the same transaction
        if (saved.getQuickRequestGroupId() != null && !saved.getQuickRequestGroupId().isBlank()) {
            List<ServiceRequest> siblings = serviceRequestRepository.findByQuickRequestGroupIdAndIdNot(
                    saved.getQuickRequestGroupId(), saved.getId()
            );
            List<ServiceRequest> toClose = new ArrayList<>();
            for (ServiceRequest sibling : siblings) {
                if (sibling.getStatus() == ServiceRequestStatus.REQUESTED) {
                    sibling.setStatus(ServiceRequestStatus.CANCELLED);
                    sibling.setDeclineReason("Assigned to another Fundi");
                    sibling.setUpdatedAt(LocalDateTime.now());
                    toClose.add(sibling);
                }
            }
            if (!toClose.isEmpty()) {
                serviceRequestRepository.saveAll(toClose);
                for (ServiceRequest closed : toClose) {
                    notifyParty(
                            closed.getFundiUserId(),
                            "Quick Request Closed",
                            "Another Fundi accepted the " + closed.getServiceCategory() + " request first.",
                            closed.getId()
                    );
                }
            }
        }

        notifyParty(
                saved.getClientUserId(),
                "Service Request Accepted",
                callerLabel(caller) + " accepted your " + saved.getServiceCategory() + " request.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO declineRequest(Long id, User caller, String reason) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireFundi(sr, caller);
        requireStatus(sr, ServiceRequestStatus.REQUESTED, ServiceRequestStatus.DECLINED);

        sr.setStatus(ServiceRequestStatus.DECLINED);
        if (reason != null && !reason.isBlank()) {
            sr.setDeclineReason(reason.trim());
        }
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getClientUserId(),
                "Service Request Declined",
                callerLabel(caller) + " declined your " + saved.getServiceCategory() + " request.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO counterOffer(Long id, User caller, Double counterPrice, String note) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireFundi(sr, caller);
        if (sr.getStatus() != ServiceRequestStatus.REQUESTED && sr.getStatus() != ServiceRequestStatus.ACCEPTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Counter-offer is only allowed while status is REQUESTED or ACCEPTED (current: " + sr.getStatus() + ")"
            );
        }
        if (counterPrice == null || counterPrice <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Counter-offer price must be greater than 0");
        }

        sr.setQuotedPrice(counterPrice);
        sr.setAgreedPrice(counterPrice);
        if (note != null && !note.isBlank()) {
            sr.setCounterOfferNote(note.trim());
        }
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getClientUserId(),
                "New Price Offer from Fundi",
                callerLabel(caller) + " offered TZS " + Math.round(counterPrice) + " for your " + saved.getServiceCategory() + " request.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO startRequest(Long id, User caller) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireFundi(sr, caller);
        requireStatus(sr, ServiceRequestStatus.ACCEPTED, ServiceRequestStatus.IN_PROGRESS);

        sr.setStatus(ServiceRequestStatus.IN_PROGRESS);
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getClientUserId(),
                "Work Started",
                callerLabel(caller) + " has started your " + saved.getServiceCategory() + " job.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO completeRequest(Long id, User caller, Double finalAgreedPrice) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireFundi(sr, caller);
        requireStatus(sr, ServiceRequestStatus.IN_PROGRESS, ServiceRequestStatus.COMPLETED);

        if (finalAgreedPrice != null) {
            if (finalAgreedPrice <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agreed price must be positive");
            }
            sr.setAgreedPrice(finalAgreedPrice);
        }
        LocalDateTime now = LocalDateTime.now();
        sr.setStatus(ServiceRequestStatus.COMPLETED);
        sr.setCompletedAt(now);
        sr.setUpdatedAt(now);
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getClientUserId(),
                "Job Marked Completed",
                callerLabel(caller) + " completed your " + saved.getServiceCategory() + " job. Please confirm and leave a rating!",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO cancelRequest(Long id, User caller, String reason) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireClient(sr, caller);
        if (sr.getStatus() != ServiceRequestStatus.REQUESTED && sr.getStatus() != ServiceRequestStatus.ACCEPTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + sr.getStatus() + " to CANCELLED"
            );
        }

        sr.setStatus(ServiceRequestStatus.CANCELLED);
        if (reason != null && !reason.isBlank()) {
            sr.setDeclineReason(reason.trim());
        }
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getFundiUserId(),
                "Service Request Cancelled",
                callerLabel(caller) + " cancelled the " + saved.getServiceCategory() + " request.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO confirmCompletion(Long id, User caller) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireClient(sr, caller);
        if (sr.getStatus() != ServiceRequestStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completion can only be confirmed when status is COMPLETED (current: " + sr.getStatus() + ")"
            );
        }
        if (sr.isClientConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completion has already been confirmed");
        }

        sr.setClientConfirmed(true);
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = serviceRequestRepository.save(sr);

        notifyParty(
                saved.getFundiUserId(),
                "Client Confirmed Completion",
                callerLabel(caller) + " confirmed your " + saved.getServiceCategory() + " job is complete.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    @Transactional
    public ServiceRequestDTO rateRequest(Long id, User caller, Integer rating, String comment) {
        ServiceRequest sr = getOwnedOrThrow(id);
        requireClient(sr, caller);
        if (sr.getStatus() != ServiceRequestStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You can only rate a COMPLETED service request (current: " + sr.getStatus() + ")"
            );
        }
        if (sr.getRating() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This service request has already been rated");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5 stars");
        }

        LocalDateTime now = LocalDateTime.now();
        sr.setRating(rating);
        sr.setRatingComment(comment != null && !comment.isBlank() ? comment.trim() : null);
        sr.setRatedAt(now);
        sr.setClientConfirmed(true);
        sr.setUpdatedAt(now);
        ServiceRequest saved = serviceRequestRepository.save(sr);

        recomputeFundiAverageRating(saved.getFundiUserId(), saved.getShopId());

        notifyParty(
                saved.getFundiUserId(),
                "New " + rating + "-Star Rating",
                callerLabel(caller) + " rated your " + saved.getServiceCategory() + " service " + rating + "/5.",
                saved.getId()
        );
        return toDTOList(List.of(saved)).get(0);
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private void recomputeFundiAverageRating(Long fundiUserId, Long shopId) {
        if (shopId != null) {
            List<ServiceRequest> shopRated = serviceRequestRepository.findByShopIdAndRatingIsNotNull(shopId);
            if (!shopRated.isEmpty()) {
                double avg = shopRated.stream().mapToInt(ServiceRequest::getRating).average().orElse(0.0);
                double rounded = Math.round(avg * 10.0) / 10.0;
                shopRepository.findById(shopId).ifPresent(shop -> {
                    shop.setRating(rounded);
                    shop.setRatingCount(shopRated.size());
                    shop.setUpdatedAt(LocalDateTime.now());
                    shopRepository.save(shop);
                });
            }
        }
        if (fundiUserId != null) {
            List<ServiceRequest> fundiRated = serviceRequestRepository.findByFundiUserIdAndRatingIsNotNull(fundiUserId);
            if (!fundiRated.isEmpty()) {
                double avg = fundiRated.stream().mapToInt(ServiceRequest::getRating).average().orElse(0.0);
                double rounded = Math.round(avg * 10.0) / 10.0;
                userRepository.findById(fundiUserId).ifPresent(fundi -> {
                    fundi.setRating(rounded);
                    userRepository.save(fundi);
                });
            }
        }
    }

    private ServiceRequest saveNewRequest(
            User client,
            User fundi,
            Shop shop,
            ServiceRequestCreateRequest req,
            String quickGroupId
    ) {
        ServiceRequest sr = new ServiceRequest();
        sr.setClientUserId(client.getId());
        sr.setFundiUserId(fundi.getId());
        sr.setShopId(shop != null ? shop.getId() : req.getShopId());
        sr.setServiceCategory(req.getServiceCategory().trim());
        sr.setDescription(req.getDescription().trim());
        sr.setAddress(req.getAddress().trim());
        sr.setLatitude(req.getLatitude());
        sr.setLongitude(req.getLongitude());
        sr.setPreferredDate(req.getPreferredDate() != null ? req.getPreferredDate().trim() : null);
        sr.setPhotoUrls(req.getPhotoUrls() != null ? new ArrayList<>(req.getPhotoUrls()) : new ArrayList<>());
        sr.setStatus(ServiceRequestStatus.REQUESTED);
        sr.setQuotedPrice(req.getQuotedPrice());
        sr.setQuickRequestGroupId(quickGroupId);
        sr.setClientConfirmed(false);
        LocalDateTime now = LocalDateTime.now();
        sr.setCreatedAt(now);
        sr.setUpdatedAt(now);
        return serviceRequestRepository.save(sr);
    }

    private void validateCreateInput(User client, ServiceRequestCreateRequest req) {
        if (client == null || client.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (req == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (req.getServiceCategory() == null || req.getServiceCategory().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service category is required");
        }
        if (req.getDescription() == null || req.getDescription().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job description is required");
        }
        if (req.getAddress() == null || req.getAddress().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address is required");
        }
    }

    private ServiceRequest getOwnedOrThrow(Long id) {
        return serviceRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found"));
    }

    private void requireFundi(ServiceRequest sr, User caller) {
        if (caller == null || caller.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (!sr.getFundiUserId().equals(caller.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned Fundi can perform this action");
        }
    }

    private void requireClient(ServiceRequest sr, User caller) {
        if (caller == null || caller.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (!sr.getClientUserId().equals(caller.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the requesting client can perform this action");
        }
    }

    private void requireStatus(ServiceRequest sr, ServiceRequestStatus expected, ServiceRequestStatus target) {
        if (sr.getStatus() != expected) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + sr.getStatus() + " to " + target
            );
        }
    }

    private void notifyParty(Long targetUserId, String title, String message, Long requestId) {
        if (notificationService == null || targetUserId == null) return;
        try {
            notificationService.sendInAppAndPush(targetUserId, title, message, "SERVICE_REQUEST", requestId);
        } catch (Exception ignored) {
        }
    }

    private List<ServiceRequestDTO> toDTOList(List<ServiceRequest> list) {
        if (list.isEmpty()) return Collections.emptyList();
        Set<Long> userIds = new HashSet<>();
        Set<Long> shopIds = new HashSet<>();
        for (ServiceRequest sr : list) {
            if (sr.getClientUserId() != null) userIds.add(sr.getClientUserId());
            if (sr.getFundiUserId() != null) userIds.add(sr.getFundiUserId());
            if (sr.getShopId() != null) shopIds.add(sr.getShopId());
        }
        Map<Long, User> users = userIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Shop> shops = shopIds.isEmpty() ? Collections.emptyMap() :
                shopRepository.findAllById(shopIds).stream().collect(Collectors.toMap(Shop::getId, Function.identity()));

        return list.stream()
                .map(sr -> ServiceRequestDTO.fromEntity(
                        sr,
                        users.get(sr.getClientUserId()),
                        users.get(sr.getFundiUserId()),
                        sr.getShopId() != null ? shops.get(sr.getShopId()) : null
                ))
                .collect(Collectors.toList());
    }

    private static boolean isFundiProfile(Shop shop, User owner) {
        if (owner != null && UserRole.FUNDI.equals(owner.getRole())) {
            return true;
        }
        String cat = shop.getSellerCategory() != null ? shop.getSellerCategory().toLowerCase(Locale.ROOT) : "";
        return cat.contains("fundi") || cat.contains("service") || cat.contains("huduma");
    }

    private static List<Furniture> collectRateCards(
            Shop shop,
            Map<Long, List<Furniture>> cardsByShopId,
            Map<Long, List<Furniture>> cardsByUserId
    ) {
        Map<Long, Furniture> merged = new LinkedHashMap<>();
        if (shop.getId() != null) {
            for (Furniture f : cardsByShopId.getOrDefault(shop.getId(), Collections.emptyList())) {
                if (f.getId() != null) merged.put(f.getId(), f);
            }
        }
        if (shop.getOwnerId() != null) {
            for (Furniture f : cardsByUserId.getOrDefault(shop.getOwnerId(), Collections.emptyList())) {
                if (f.getId() != null) merged.putIfAbsent(f.getId(), f);
            }
        }
        return new ArrayList<>(merged.values());
    }

    private static boolean matchesServiceCategory(String requestedCategory, Shop shop, List<Furniture> rateCards) {
        if (requestedCategory == null || requestedCategory.isBlank()
                || "ALL".equalsIgnoreCase(requestedCategory.trim())
                || "ZOTE".equalsIgnoreCase(requestedCategory.trim())) {
            return true;
        }
        String req = requestedCategory.trim().toLowerCase(Locale.ROOT);
        StringBuilder corpus = new StringBuilder();
        if (shop.getSellerCategory() != null) corpus.append(shop.getSellerCategory().toLowerCase(Locale.ROOT)).append(' ');
        if (shop.getName() != null) corpus.append(shop.getName().toLowerCase(Locale.ROOT)).append(' ');
        if (shop.getDescription() != null) corpus.append(shop.getDescription().toLowerCase(Locale.ROOT)).append(' ');
        for (Furniture card : rateCards) {
            if (card.getCategory() != null) corpus.append(card.getCategory().toLowerCase(Locale.ROOT)).append(' ');
            if (card.getTitle() != null) corpus.append(card.getTitle().toLowerCase(Locale.ROOT)).append(' ');
        }
        String text = corpus.toString();
        if (text.contains(req)) return true;

        if (req.contains("plumb") || req.contains("bomba")) {
            return text.contains("plumb") || text.contains("bomba") || text.contains("pipe") || text.contains("sinki") || text.contains("water");
        }
        if (req.contains("electr") || req.contains("umeme")) {
            return text.contains("electr") || text.contains("umeme") || text.contains("wiring") || text.contains("taa") || text.contains("solar");
        }
        if (req.contains("carpent") || req.contains("seremala") || req.contains("wood")) {
            return text.contains("carpent") || text.contains("seremala") || text.contains("wood") || text.contains("mbao") || text.contains("kabati") || text.contains("mlango");
        }
        if (req.contains("paint") || req.contains("rangi")) {
            return text.contains("paint") || text.contains("rangi") || text.contains("wall") || text.contains("ukuta");
        }
        if (req.contains("decor") || req.contains("mapambo") || req.contains("interior")) {
            return text.contains("decor") || text.contains("mapambo") || text.contains("gypsum") || text.contains("curtain") || text.contains("interior") || text.contains("pazia");
        }
        return false;
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    private static String clientLabel(User u) {
        return u != null && u.getName() != null && !u.getName().isBlank() ? u.getName() : "A client";
    }

    private static String callerLabel(User u) {
        return u != null && u.getName() != null && !u.getName().isBlank() ? u.getName() : "User";
    }
}
