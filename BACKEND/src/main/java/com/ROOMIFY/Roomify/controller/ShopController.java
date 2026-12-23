package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.MarketMapMarkerDTO;
import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/shops")
public class ShopController {

    @Autowired
    private ShopRepository repository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private com.ROOMIFY.Roomify.service.MediaStorageService mediaStorageService;

    @Value("${file.upload.dir:uploads}")
    private String uploadDir;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Shop>>> getAll() {
        List<Shop> all = repository.findAll();
        Map<String, Shop> unique = new LinkedHashMap<>();
        for (Shop s : all) {
            if (s.getId() != null) {
                String normName = s.getName() != null ? s.getName().trim().toLowerCase() : "";
                String normPhone = s.getContactPhone() != null ? s.getContactPhone().trim().replaceAll("[^0-9]", "") : "";
                String key = normName.isEmpty() ? ("id_" + s.getId()) : (normName + "_" + normPhone);
                unique.putIfAbsent(key, s);
            }
        }
        return ResponseEntity.ok(new ApiResponse<>(true, new ArrayList<>(unique.values()), "Shops retrieved"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Shop>> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(s -> ResponseEntity.ok(new ApiResponse<>(true, s, "Shop found")))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<ApiResponse<Shop>> getByOwnerId(@PathVariable Long ownerId) {
        List<Shop> shops = repository.findByOwnerId(ownerId);
        if (!shops.isEmpty()) {
            return ResponseEntity.ok(new ApiResponse<>(true, shops.get(0), "Seller profile found"));
        }
        return ResponseEntity.status(404).body(new ApiResponse<>(false, null, "Seller profile not found"));
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * Dedicated Market Map Viewport & Filter Marker Endpoint.
     * Strictly isolated from Rooms Map queries.
     */
    @GetMapping("/map-markers")
    public ResponseEntity<ApiResponse<List<MarketMapMarkerDTO>>> getMarketMapMarkers(
            @RequestParam(required = false) Double minLat,
            @RequestParam(required = false) Double maxLat,
            @RequestParam(required = false) Double minLng,
            @RequestParam(required = false) Double maxLng,
            @RequestParam(required = false) String listingType, // ALL, SHOPS, FUNDI, ITEMS
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double maxBudget,
            @RequestParam(required = false, defaultValue = "false") Boolean verifiedOnly,
            @RequestParam(required = false, defaultValue = "false") Boolean boostedOnly,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm
    ) {
        List<MarketMapMarkerDTO> markers = new ArrayList<>();

        boolean includeShops = listingType == null || listingType.isBlank() || 
                "ALL".equalsIgnoreCase(listingType) || 
                "SHOPS".equalsIgnoreCase(listingType) || 
                "SHOP".equalsIgnoreCase(listingType) ||
                "MARKET".equalsIgnoreCase(listingType);
        boolean includeFundi = listingType == null || listingType.isBlank() || 
                "ALL".equalsIgnoreCase(listingType) || 
                "FUNDI".equalsIgnoreCase(listingType) ||
                "MARKET".equalsIgnoreCase(listingType);
        boolean includeItems = listingType == null || listingType.isBlank() || 
                "ALL".equalsIgnoreCase(listingType) || 
                "ITEMS".equalsIgnoreCase(listingType) || 
                "BIDHAA".equalsIgnoreCase(listingType) || 
                "FURNITURE".equalsIgnoreCase(listingType) || 
                "SAMANI".equalsIgnoreCase(listingType) ||
                "MARKET".equalsIgnoreCase(listingType);

        // 1. Fetch Shops & Fundi Profiles
        if (includeShops || includeFundi) {
            List<Shop> shops = repository.findAll();
            for (Shop s : shops) {
                boolean isFundi = "Fundi / Service".equalsIgnoreCase(s.getSellerCategory());
                String typeStr = isFundi ? "FUNDI" : "SHOP";

                if (isFundi && !includeFundi) continue;
                if (!isFundi && !includeShops) continue;

                double lat = s.getLatitude();
                double lng = s.getLongitude();
                if (lat == 0.0 || lng == 0.0) {
                    lat = -6.7924 + ((s.getId() % 100) * 0.001);
                    lng = 39.2083 + ((s.getId() % 100) * 0.001);
                }

                // Viewport filter
                if (minLat != null && lat < minLat) continue;
                if (maxLat != null && lat > maxLat) continue;
                if (minLng != null && lng < minLng) continue;
                if (maxLng != null && lng > maxLng) continue;

                // Radius filter (Nearby Me)
                if (latitude != null && longitude != null && radiusKm != null && radiusKm > 0) {
                    if (haversineKm(latitude, longitude, lat, lng) > radiusKm) continue;
                }

                // Filters
                if (verifiedOnly && !s.isVerified()) continue;
                if (area != null && !area.isBlank() && !"All Areas".equalsIgnoreCase(area)) {
                    if (s.getAddress() == null || !s.getAddress().toLowerCase().contains(area.toLowerCase())) continue;
                }

                if (category != null && !category.isBlank() && !"Zote".equalsIgnoreCase(category)) {
                    if (s.getSellerCategory() != null && !s.getSellerCategory().equalsIgnoreCase(category)) continue;
                }

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("shop_" + s.getId());
                m.setType(typeStr);
                m.setName(s.getName() != null ? s.getName() : "Shop");
                m.setCategory(s.getSellerCategory() != null ? s.getSellerCategory() : (isFundi ? "Fundi & Huduma" : "Maduka"));
                m.setArea(s.getAddress() != null ? s.getAddress() : "Dar es Salaam");
                m.setLatitude(lat);
                m.setLongitude(lng);
                m.setVerified(s.isVerified());
                m.setBoosted("PRO_SHOP".equalsIgnoreCase(s.getSellerPlan()));
                m.setImageUrl(!s.getImages().isEmpty() ? s.getImages().get(0) : s.getLogoUrl());
                m.setShopId(s.getId());
                m.setSellerName(s.getName());
                m.setContactPhone(s.getContactPhone());
                m.setWhatsappPhone(s.getWhatsappPhone() != null ? s.getWhatsappPhone() : s.getContactPhone());

                markers.add(m);
            }
        }

        // 2. Fetch Market Items (Furniture)
        if (includeItems) {
            List<Furniture> items = furnitureRepository.findAll();
            for (Furniture f : items) {
                if (!"AVAILABLE".equalsIgnoreCase(f.getStatus())) continue;

                double lat = f.getLatitude();
                double lng = f.getLongitude();
                if (lat == 0.0 || lng == 0.0) {
                    lat = -6.7924 + ((f.getId() % 100) * 0.001);
                    lng = 39.2083 + ((f.getId() % 100) * 0.001);
                }

                if (minLat != null && lat < minLat) continue;
                if (maxLat != null && lat > maxLat) continue;
                if (minLng != null && lng < minLng) continue;
                if (maxLng != null && lng > maxLng) continue;

                if (latitude != null && longitude != null && radiusKm != null && radiusKm > 0) {
                    if (haversineKm(latitude, longitude, lat, lng) > radiusKm) continue;
                }

                if (maxBudget != null && maxBudget > 0 && f.getPrice() > maxBudget) continue;

                if (category != null && !category.isBlank() && !"Zote".equalsIgnoreCase(category)) {
                    if (f.getCategory() != null && !f.getCategory().equalsIgnoreCase(category)) continue;
                }

                if (boostedOnly && !f.isBoosted()) continue;

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("item_" + f.getId());
                m.setType("ITEM");
                m.setName(f.getTitle() != null ? f.getTitle() : "Bidhaa");
                m.setCategory(f.getCategory() != null ? f.getCategory() : "Samani");
                m.setArea(f.getAddress() != null ? f.getAddress() : "Dar es Salaam");
                m.setLatitude(lat);
                m.setLongitude(lng);
                m.setPrice(f.getPrice());
                m.setVerified(false);
                m.setBoosted(f.isBoosted());
                m.setImageUrl(!f.getImages().isEmpty() ? f.getImages().get(0) : null);
                m.setShopId(f.getShopId());
                m.setSellerName(f.getOwnerName());
                m.setContactPhone(f.getContactPhone());
                m.setWhatsappPhone(f.getContactPhone());

                markers.add(m);
            }
        }
            }
        }

        return ResponseEntity.ok(new ApiResponse<>(true, markers, "Market map markers retrieved"));
    }

    @PostMapping("/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackEvent(
            @PathVariable Long id,
            @RequestParam String event) {
        return repository.findById(id).map(shop -> {
            switch (event.toLowerCase()) {
                case "view":
                    shop.setViewsCount(shop.getViewsCount() + 1);
                    break;
                case "whatsapp":
                    shop.setWhatsappClicks(shop.getWhatsappClicks() + 1);
                    break;
                case "call":
                    shop.setCallClicks(shop.getCallClicks() + 1);
                    break;
                case "inquiry":
                    shop.setInquiriesCount(shop.getInquiriesCount() + 1);
                    break;
            }
            repository.save(shop);
            return ResponseEntity.ok(new ApiResponse<Void>(true, null, "Tracked " + event));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Shop>> create(@RequestBody Shop shop) {
        if (shop.getName() != null && !shop.getName().trim().isEmpty()) {
            String incomingName = shop.getName().trim().toLowerCase();
            String incomingPhone = shop.getContactPhone() != null ? shop.getContactPhone().trim().replaceAll("[^0-9]", "") : "";

            List<Shop> allShops = repository.findAll();
            for (Shop existing : allShops) {
                String existingName = existing.getName() != null ? existing.getName().trim().toLowerCase() : "";
                String existingPhone = existing.getContactPhone() != null ? existing.getContactPhone().trim().replaceAll("[^0-9]", "") : "";

                boolean nameMatches = incomingName.equals(existingName);
                boolean phoneMatches = !incomingPhone.isEmpty() && incomingPhone.equals(existingPhone);
                boolean ownerMatches = shop.getOwnerId() != null && shop.getOwnerId().equals(existing.getOwnerId());

                if (nameMatches && (phoneMatches || ownerMatches || incomingPhone.isEmpty())) {
                    existing.setName(shop.getName());
                    if (shop.getDescription() != null) existing.setDescription(shop.getDescription());
                    if (shop.getAddress() != null) existing.setAddress(shop.getAddress());
                    if (shop.getContactPhone() != null) existing.setContactPhone(shop.getContactPhone());
                    if (shop.getWhatsappPhone() != null) existing.setWhatsappPhone(shop.getWhatsappPhone());
                    if (shop.getContactEmail() != null) existing.setContactEmail(shop.getContactEmail());
                    if (shop.getWebsiteUrl() != null) existing.setWebsiteUrl(shop.getWebsiteUrl());
                    if (shop.getSellerCategory() != null) existing.setSellerCategory(shop.getSellerCategory());
                    if (shop.getLatitude() != 0.0) existing.setLatitude(shop.getLatitude());
                    if (shop.getLongitude() != 0.0) existing.setLongitude(shop.getLongitude());
                    if (shop.getLogoUrl() != null) existing.setLogoUrl(shop.getLogoUrl());
                    if (shop.getVideoUrl() != null) existing.setVideoUrl(shop.getVideoUrl());
                    if (shop.getImages() != null && !shop.getImages().isEmpty()) {
                        for (String img : shop.getImages()) {
                            if (!existing.getImages().contains(img)) {
                                existing.getImages().add(img);
                            }
                        }
                    }
                    existing.setUpdatedAt(java.time.LocalDateTime.now());
                    Shop updated = repository.save(existing);
                    return ResponseEntity.ok(new ApiResponse<>(true, updated, "Shop updated"));
                }
            }
        }
        Shop saved = repository.save(shop);
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Shop created"));
    }

    private Path getUploadBasePath() {
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(path) && Files.exists(Paths.get("BACKEND", uploadDir))) {
            return Paths.get("BACKEND", uploadDir).toAbsolutePath().normalize();
        }
        return path;
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<ApiResponse<List<String>>> uploadImages(
            @PathVariable Long id,
            @RequestParam("images") MultipartFile[] files) {
        try {
            Shop shop = repository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Shop not found"));

            List<String> imageUrls = new ArrayList<>();
            Path uploadPath = getUploadBasePath().resolve("shops").resolve(String.valueOf(id));
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            for (MultipartFile file : files) {
                String fileName = UUID.randomUUID().toString() + ".jpg";
                String fileUrl = "/uploads/shops/" + id + "/" + fileName;
                mediaStorageService.storeMedia(fileUrl, file.getContentType(), file.getBytes());
                imageUrls.add(fileUrl);
            }

            shop.getImages().addAll(imageUrls);
            repository.save(shop);

            return ResponseEntity.ok(new ApiResponse<>(true, imageUrls, "Images uploaded"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }
}
