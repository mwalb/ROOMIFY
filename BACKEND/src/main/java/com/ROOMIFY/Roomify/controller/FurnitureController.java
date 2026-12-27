package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.FurnitureResponseDTO;
import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/furniture")
public class FurnitureController {

    private static final Logger log = LoggerFactory.getLogger(FurnitureController.class);

    @Autowired
    private FurnitureRepository repository;

    @Autowired
    private ShopRepository shopRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MediaStorageService mediaStorageService;

    @Autowired
    private CurrentUserService currentUserService;

    private FurnitureResponseDTO toDTO(Furniture f) {
        Shop shop = (f.getShopId() != null) ? shopRepository.findById(f.getShopId()).orElse(null) : null;
        User user = (f.getPostedBy() != null) ? userRepository.findById(f.getPostedBy()).orElse(null) : null;
        return FurnitureResponseDTO.fromEntity(f, shop, user);
    }

    private List<FurnitureResponseDTO> toDTOList(List<Furniture> list) {
        if (list.isEmpty()) return Collections.emptyList();

        Set<Long> shopIds = list.stream()
                .map(Furniture::getShopId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> userIds = list.stream()
                .map(Furniture::getPostedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Shop> shopMap = shopIds.isEmpty() ? Collections.emptyMap() :
                shopRepository.findAllById(shopIds).stream()
                        .collect(Collectors.toMap(Shop::getId, Function.identity()));

        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return list.stream()
                .map(f -> {
                    Shop shop = f.getShopId() != null ? shopMap.get(f.getShopId()) : null;
                    User user = f.getPostedBy() != null ? userMap.get(f.getPostedBy()) : null;
                    return FurnitureResponseDTO.fromEntity(f, shop, user);
                })
                .collect(Collectors.toList());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FurnitureResponseDTO>>> getAll() {
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findAll()), "Furniture retrieved"));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<FurnitureResponseDTO>>> getMyFurniture() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (!currentUserService.canPostMarketplace(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Official Furniture Seller or Fundi account required"));
        }

        Map<Long, Furniture> owned = new LinkedHashMap<>();
        for (Furniture f : repository.findByPostedBy(currentUser.getId())) {
            if (f.getId() != null) owned.put(f.getId(), f);
        }
        for (Shop shop : shopRepository.findByOwnerId(currentUser.getId())) {
            if (shop.getId() != null) {
                for (Furniture f : repository.findByShopId(shop.getId())) {
                    if (f.getId() != null) owned.putIfAbsent(f.getId(), f);
                }
            }
        }
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(new ArrayList<>(owned.values())), "Seller furniture retrieved"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FurnitureResponseDTO>> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(furniture -> ResponseEntity.ok(new ApiResponse<>(true, toDTO(furniture), "Furniture found")))
                .orElse(ResponseEntity.status(404).body(new ApiResponse<>(false, null, "Furniture not found")));
    }

    @PostMapping("/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackEvent(
            @PathVariable Long id,
            @RequestParam String event) {
        return repository.findById(id).map(furniture -> {
            switch (event.toLowerCase()) {
                case "view":
                    furniture.setViewsCount(furniture.getViewsCount() + 1);
                    break;
                case "whatsapp":
                    furniture.setWhatsappClicks(furniture.getWhatsappClicks() + 1);
                    break;
                case "call":
                    furniture.setCallClicks(furniture.getCallClicks() + 1);
                    break;
                case "inquiry":
                    furniture.setInquiriesCount(furniture.getInquiriesCount() + 1);
                    break;
            }
            repository.save(furniture);
            return ResponseEntity.ok(new ApiResponse<Void>(true, null, "Tracked " + event));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/boost")
    public ResponseEntity<ApiResponse<FurnitureResponseDTO>> boostItem(
            @PathVariable Long id,
            @RequestParam(defaultValue = "7") int durationDays,
            @RequestParam(required = false) String paymentRef) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Furniture> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Furniture not found"));
        }
        Furniture furniture = opt.get();
        Shop linkedShop = furniture.getShopId() != null ? shopRepository.findById(furniture.getShopId()).orElse(null) : null;
        if (!currentUserService.canManageFurniture(currentUser, furniture, linkedShop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to boost this listing"));
        }

        if (!currentUserService.isAdmin(currentUser) && (paymentRef == null || paymentRef.isBlank())) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "A valid payment reference is required to activate a boost"));
        }

        int boundedDays = Math.max(1, Math.min(durationDays, 90));
        furniture.setPromotionStatus("FEATURED_BOOSTED");
        furniture.setBoostExpiresAt(LocalDateTime.now().plusDays(boundedDays));
        if (paymentRef != null && !paymentRef.isBlank()) {
            furniture.setPaymentReference(paymentRef.trim());
        }
        furniture.setUpdatedAt(LocalDateTime.now());
        Furniture saved = repository.save(furniture);
        return ResponseEntity.ok(new ApiResponse<>(true, toDTO(saved), "Boost activated for " + boundedDays + " days"));
    }

    private static boolean isMovingOutPeerItem(Furniture f) {
        return f != null
                && "USED_MOVING_OUT".equalsIgnoreCase(f.getSupplyType())
                && f.getShopId() == null;
    }

    private boolean canManageItemOrOwnMovingOut(User user, Furniture item, Shop linkedShop) {
        if (currentUserService.canManageFurniture(user, item, linkedShop)) {
            return true;
        }
        return user != null
                && isMovingOutPeerItem(item)
                && item.getPostedBy() != null
                && item.getPostedBy().equals(user.getId());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FurnitureResponseDTO>> create(@RequestBody Furniture furniture) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        boolean canManageCommercial = currentUserService.canPostMarketplace(currentUser);
        boolean peerMovingOut = isMovingOutPeerItem(furniture);
        if (!canManageCommercial && !peerMovingOut) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Only registered Furniture Sellers or Fundis can post marketplace listings"));
        }

        furniture.setId(null);
        furniture.setPostedBy(currentUser.getId());
        furniture.setPromotionStatus("NONE");
        furniture.setBoostExpiresAt(null);
        furniture.setCreatedAt(LocalDateTime.now());
        furniture.setUpdatedAt(LocalDateTime.now());
        if (!canManageCommercial && peerMovingOut) {
            furniture.setSupplyType("USED_MOVING_OUT");
            furniture.setConditionStatus("USED");
            furniture.setShopId(null);
        } else {
            if (furniture.getSupplyType() == null || furniture.getSupplyType().isBlank()) {
                String cond = furniture.getConditionStatus() != null ? furniture.getConditionStatus().trim().toUpperCase() : "";
                if (cond.contains("USED") || cond.contains("ZILIZOTUMIKA") || cond.contains("KUHAMA")) {
                    furniture.setSupplyType("USED_MOVING_OUT");
                } else if (cond.contains("CUSTOM") || cond.contains("SERVICE") || cond.contains("ODA")) {
                    furniture.setSupplyType("CUSTOM_FUNDI");
                } else {
                    furniture.setSupplyType("READY_MADE");
                }
            }
        }
        if (furniture.getPriceMode() == null || furniture.getPriceMode().isBlank()) {
            furniture.setPriceMode("FIXED");
        }
        if (furniture.getDeliveryMode() == null || furniture.getDeliveryMode().isBlank()) {
            furniture.setDeliveryMode("BUYER_COVERS");
        }
        if (furniture.getStockQuantity() < 0) {
            furniture.setStockQuantity(0);
        }
        if (furniture.getStatus() == null || furniture.getStatus().isBlank()) {
            furniture.setStatus(furniture.getStockQuantity() == 0 ? "SOLD" : "AVAILABLE");
        }

        if (furniture.getShopId() != null) {
            Optional<Shop> shopOpt = shopRepository.findById(furniture.getShopId());
            if (shopOpt.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Selected shop does not exist"));
            }
            Shop shop = shopOpt.get();
            if (!currentUserService.canManageShop(currentUser, shop)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "You cannot post items under another seller's shop"));
            }
            furniture.setOwnerName(shop.getName());
            furniture.setContactPhone(shop.getContactPhone());
            furniture.setWhatsappPhone(shop.getWhatsappPhone() != null ? shop.getWhatsappPhone() : shop.getContactPhone());
            furniture.setContactEmail(shop.getContactEmail());
            furniture.setAddress(shop.getAddress());
            if (furniture.getMtaa() == null || furniture.getMtaa().isBlank()) {
                furniture.setMtaa(shop.getMtaa());
            }
            furniture.setLatitude(shop.getLatitude());
            furniture.setLongitude(shop.getLongitude());
        } else {
            if (furniture.getOwnerName() == null || furniture.getOwnerName().isBlank()) {
                furniture.setOwnerName(currentUser.getBusinessName() != null && !currentUser.getBusinessName().isBlank()
                        ? currentUser.getBusinessName() : currentUser.getName());
            }
            if (furniture.getContactPhone() == null || furniture.getContactPhone().isBlank()) {
                furniture.setContactPhone(currentUser.getPhone());
            }
            if (furniture.getWhatsappPhone() == null || furniture.getWhatsappPhone().isBlank()) {
                furniture.setWhatsappPhone(furniture.getContactPhone());
            }
            if (furniture.getContactEmail() == null || furniture.getContactEmail().isBlank()) {
                furniture.setContactEmail(currentUser.getEmail());
            }
        }

        Furniture saved = repository.save(furniture);
        return ResponseEntity.ok(new ApiResponse<>(true, toDTO(saved), "Furniture created"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FurnitureResponseDTO>> update(@PathVariable Long id, @RequestBody Furniture updated) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Furniture> existingOpt = repository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Furniture not found"));
        }

        Furniture existing = existingOpt.get();
        Shop currentLinkedShop = existing.getShopId() != null ? shopRepository.findById(existing.getShopId()).orElse(null) : null;
        if (!canManageItemOrOwnMovingOut(currentUser, existing, currentLinkedShop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to edit this listing"));
        }

        boolean canManageCommercial = currentUserService.canPostMarketplace(currentUser);
        if (updated.getShopId() != null && !updated.getShopId().equals(existing.getShopId())) {
            if (!canManageCommercial) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Only registered sellers can link items to a shop"));
            }
            Optional<Shop> targetShopOpt = shopRepository.findById(updated.getShopId());
            if (targetShopOpt.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Selected shop does not exist"));
            }
            if (!currentUserService.canManageShop(currentUser, targetShopOpt.get())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "You cannot assign items to another seller's shop"));
            }
            existing.setShopId(updated.getShopId());
        }

        if (updated.getTitle() != null) existing.setTitle(updated.getTitle());
        if (updated.getDescription() != null) existing.setDescription(updated.getDescription());
        if (updated.getPrice() >= 0) existing.setPrice(updated.getPrice());
        if (updated.getCategory() != null) existing.setCategory(updated.getCategory());
        if (updated.getConditionStatus() != null && canManageCommercial) {
            existing.setConditionStatus(updated.getConditionStatus());
        }
        if (updated.getSupplyType() != null && !updated.getSupplyType().isBlank()) {
            if (canManageCommercial || "USED_MOVING_OUT".equalsIgnoreCase(updated.getSupplyType())) {
                existing.setSupplyType(updated.getSupplyType());
            }
        }
        if (updated.getLeadTime() != null) existing.setLeadTime(updated.getLeadTime());
        if (updated.getMaterialType() != null) existing.setMaterialType(updated.getMaterialType());
        if (updated.getPriceMode() != null && !updated.getPriceMode().isBlank()) existing.setPriceMode(updated.getPriceMode());
        if (updated.getMtaa() != null) existing.setMtaa(updated.getMtaa());
        if (updated.getDeliveryMode() != null && !updated.getDeliveryMode().isBlank()) existing.setDeliveryMode(updated.getDeliveryMode());
        existing.setAssemblyIncluded(updated.isAssemblyIncluded());
        if (updated.getRecommendedTransport() != null) existing.setRecommendedTransport(updated.getRecommendedTransport());
        existing.setPayOnDelivery(updated.isPayOnDelivery());
        existing.setInstallmentsAccepted(updated.isInstallmentsAccepted());
        if (updated.getOwnerName() != null) existing.setOwnerName(updated.getOwnerName());
        if (updated.getContactPhone() != null) existing.setContactPhone(updated.getContactPhone());
        if (updated.getWhatsappPhone() != null) existing.setWhatsappPhone(updated.getWhatsappPhone());
        if (updated.getContactEmail() != null) existing.setContactEmail(updated.getContactEmail());
        if (updated.getAddress() != null) existing.setAddress(updated.getAddress());
        if (updated.getLatitude() != 0.0) existing.setLatitude(updated.getLatitude());
        if (updated.getLongitude() != 0.0) existing.setLongitude(updated.getLongitude());
        if (updated.getStatus() != null) existing.setStatus(updated.getStatus());
        if (updated.getStockQuantity() >= 0) existing.setStockQuantity(updated.getStockQuantity());
        if (updated.getVariants() != null) existing.setVariants(updated.getVariants());
        if (updated.getImages() != null) existing.setImages(new ArrayList<>(updated.getImages()));
        if (updated.getVideoUrl() != null) {
            existing.setVideoUrl(updated.getVideoUrl());
            existing.setHasVideo(!updated.getVideoUrl().isBlank());
        }

        if (existing.getShopId() != null) {
            shopRepository.findById(existing.getShopId()).ifPresent(shop -> {
                existing.setOwnerName(shop.getName());
                existing.setContactPhone(shop.getContactPhone());
                existing.setWhatsappPhone(shop.getWhatsappPhone() != null ? shop.getWhatsappPhone() : shop.getContactPhone());
                existing.setContactEmail(shop.getContactEmail());
                existing.setAddress(shop.getAddress());
                existing.setLatitude(shop.getLatitude());
                existing.setLongitude(shop.getLongitude());
            });
        }

        existing.setUpdatedAt(LocalDateTime.now());
        Furniture saved = repository.save(existing);
        return ResponseEntity.ok(new ApiResponse<>(true, toDTO(saved), "Furniture updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Furniture> existingOpt = repository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Furniture not found"));
        }

        Furniture existing = existingOpt.get();
        Shop linkedShop = existing.getShopId() != null ? shopRepository.findById(existing.getShopId()).orElse(null) : null;
        if (!canManageItemOrOwnMovingOut(currentUser, existing, linkedShop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to delete this listing"));
        }

        repository.deleteById(id);
        return ResponseEntity.ok(new ApiResponse<>(true, null, "Furniture deleted"));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<FurnitureResponseDTO>>> getByShop(@PathVariable Long shopId) {
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findByShopId(shopId)), "Shop furniture retrieved"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<FurnitureResponseDTO>>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findByPostedBy(userId)), "User furniture retrieved"));
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<ApiResponse<List<String>>> uploadImages(
            @PathVariable Long id,
            @RequestParam("images") MultipartFile[] files) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Furniture> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Furniture not found"));
        }

        Furniture furniture = opt.get();
        Shop linkedShop = furniture.getShopId() != null ? shopRepository.findById(furniture.getShopId()).orElse(null) : null;
        if (!canManageItemOrOwnMovingOut(currentUser, furniture, linkedShop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to upload images for this listing"));
        }

        try {
            List<String> imageUrls = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                String fileName = UUID.randomUUID() + ".jpg";
                String fileUrl = "/uploads/furniture/" + id + "/" + fileName;
                mediaStorageService.storeMedia(fileUrl, file.getContentType(), file.getBytes());
                imageUrls.add(fileUrl);
            }

            furniture.getImages().addAll(imageUrls);
            furniture.setUpdatedAt(LocalDateTime.now());
            repository.save(furniture);

            return ResponseEntity.ok(new ApiResponse<>(true, imageUrls, "Images uploaded"));
        } catch (Exception e) {
            log.error("Failed uploading images for furnitureId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @PostMapping("/{id}/video")
    public ResponseEntity<ApiResponse<String>> uploadVideo(
            @PathVariable Long id,
            @RequestParam("video") MultipartFile file) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Furniture> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Furniture not found"));
        }

        Furniture furniture = opt.get();
        Shop linkedShop = furniture.getShopId() != null ? shopRepository.findById(furniture.getShopId()).orElse(null) : null;
        if (!canManageItemOrOwnMovingOut(currentUser, furniture, linkedShop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to upload video for this listing"));
        }

        try {
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Video file is empty"));
            }
            String fileName = UUID.randomUUID() + ".mp4";
            String fileUrl = "/uploads/furniture/" + id + "/" + fileName;
            String contentType = file.getContentType() != null ? file.getContentType() : "video/mp4";
            mediaStorageService.storeMedia(fileUrl, contentType, file.getBytes());

            furniture.setVideoUrl(fileUrl);
            furniture.setHasVideo(true);
            furniture.setUpdatedAt(LocalDateTime.now());
            repository.save(furniture);

            return ResponseEntity.ok(new ApiResponse<>(true, fileUrl, "Video uploaded"));
        } catch (Exception e) {
            log.error("Failed uploading video for furnitureId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }
}
