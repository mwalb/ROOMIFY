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

    private static boolean matchesMarketCategory(String itemCategory, String filterCategory, String title, String description, boolean isShop) {
        if (filterCategory == null || filterCategory.isBlank() ||
                "Zote".equalsIgnoreCase(filterCategory) ||
                "All".equalsIgnoreCase(filterCategory)) {
            return true;
        }
        String fLow = filterCategory.trim().toLowerCase();
        String iLow = itemCategory != null ? itemCategory.trim().toLowerCase() : "";
        String tLow = title != null ? title.toLowerCase() : "";
        String dLow = description != null ? description.toLowerCase() : "";
        String combined = (iLow + " " + tLow + " " + dLow).trim();

        if (!iLow.isEmpty() && (iLow.equals(fLow) || iLow.contains(fLow) || fLow.contains(iLow))) {
            return true;
        }

        // Furniture subcategories <-> English/Swahili & general "Samani"/"Furniture"
        if (fLow.contains("bed") || fLow.contains("mattress") || fLow.contains("vitanda") || fLow.contains("magodoro")) {
            if (isShop && (iLow.contains("furniture") || iLow.contains("samani"))) return true;
            return combined.contains("bed") || combined.contains("mattress") || combined.contains("kitanda") || combined.contains("vitanda") || combined.contains("godoro") || combined.contains("magodoro");
        }
        if (fLow.contains("sofa") || fLow.contains("seating") || fLow.contains("viti")) {
            if (isShop && (iLow.contains("furniture") || iLow.contains("samani"))) return true;
            return combined.contains("sofa") || combined.contains("couch") || combined.contains("chair") || combined.contains("kiti") || combined.contains("viti") || combined.contains("seating");
        }
        if (fLow.contains("table") || fLow.contains("desk") || fLow.contains("meza") || fLow.contains("dawati") || fLow.contains("wardrobe") || fLow.contains("storage") || fLow.contains("kabati") || fLow.contains("hifadhi")) {
            if (isShop && (iLow.contains("furniture") || iLow.contains("samani"))) return true;
            return combined.contains("table") || combined.contains("desk") || combined.contains("meza") || combined.contains("dawati") || combined.contains("kabati") || combined.contains("makabati") || combined.contains("wardrobe") || combined.contains("storage");
        }
        if (fLow.contains("curtain") || fLow.contains("carpet") || fLow.contains("pazia") || fLow.contains("mazulia")) {
            if (isShop && (iLow.contains("decor") || iLow.contains("mapambo"))) return true;
            return combined.contains("curtain") || combined.contains("carpet") || combined.contains("rug") || combined.contains("pazia") || combined.contains("zulia") || combined.contains("mazulia") || combined.contains("mapambo") || combined.contains("decor");
        }
        if (fLow.contains("kitchen") || fLow.contains("jikoni")) {
            if (isShop && (iLow.contains("home") || iLow.contains("nyumbani") || iLow.contains("accessories"))) return true;
            return combined.contains("kitchen") || combined.contains("jiko") || combined.contains("jikoni") || combined.contains("sahani") || combined.contains("cook") || combined.contains("vifaa vya ndani");
        }
        if (fLow.contains("bath") || fLow.contains("sanitary") || fLow.contains("bafu") || fLow.contains("usafi")) {
            if (isShop && (iLow.contains("home") || iLow.contains("nyumbani") || iLow.contains("accessories"))) return true;
            return combined.contains("bath") || combined.contains("sanitary") || combined.contains("bafu") || combined.contains("sinki") || combined.contains("toilet") || combined.contains("usafi");
        }
        if (fLow.contains("light") || fLow.contains("taa") || fLow.contains("mwanga")) {
            return combined.contains("light") || combined.contains("lamp") || combined.contains("taa") || combined.contains("mwanga");
        }
        if (fLow.contains("electronic") || fLow.contains("appliance") || fLow.contains("umeme") || fLow.contains("nyumbani")) {
            if (isShop && (iLow.contains("home") || iLow.contains("appliance") || iLow.contains("nyumbani") || iLow.contains("electronic"))) return true;
            return combined.contains("electronic") || combined.contains("appliance") || combined.contains("tv") || combined.contains("fridge") || combined.contains("umeme") || combined.contains("vifaa vya nyumbani") || combined.contains("vifaa vya ndani");
        }
        if (fLow.contains("office") || fLow.contains("workspace") || fLow.contains("ofisi") || fLow.contains("fremu") || fLow.contains("frame")) {
            if (isShop && (iLow.contains("furniture") || iLow.contains("samani") || iLow.contains("office"))) return true;
            return combined.contains("office") || combined.contains("workspace") || combined.contains("ofisi") || combined.contains("fremu") || combined.contains("frame") || combined.contains("desk") || combined.contains("dawati");
        }
        if (fLow.contains("craft") || fLow.contains("fundi") || fLow.contains("service") || fLow.contains("huduma")) {
            return combined.contains("fundi") || combined.contains("service") || combined.contains("craft") || combined.contains("huduma");
        }
        if (fLow.contains("furniture") || fLow.contains("samani")) {
            return combined.contains("furniture") || combined.contains("samani") || combined.contains("bed") || combined.contains("kitanda") || combined.contains("sofa") || combined.contains("table") || combined.contains("meza") || combined.contains("kabati");
        }

        return iLow.isEmpty();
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
            @RequestParam(required = false) Double minBudget,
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

        List<Shop> allShops = repository.findAll();
        Map<Long, Shop> shopById = new HashMap<>();
        for (Shop s : allShops) {
            if (s.getId() != null) {
                shopById.put(s.getId(), s);
            }
        }

        // 1. Fetch Shops & Fundi Profiles
        if (includeShops || includeFundi) {
            for (Shop s : allShops) {
                String sellerCat = s.getSellerCategory() != null ? s.getSellerCategory().toLowerCase() : "";
                boolean isFundi = sellerCat.contains("fundi") || sellerCat.contains("service");
                String typeStr = isFundi ? "FUNDI" : "SHOP";

                if (isFundi && !includeFundi) continue;
                if (!isFundi && !includeShops) continue;

                double lat = s.getLatitude();
                double lng = s.getLongitude();
                if (lat == 0.0 || lng == 0.0) {
                    long idSeed = s.getId() != null ? s.getId() : 1L;
                    lat = -6.7924 + ((idSeed % 100) * 0.001);
                    lng = 39.2083 + ((idSeed % 100) * 0.001);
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
                if (boostedOnly && !"PRO_SHOP".equalsIgnoreCase(s.getSellerPlan())) continue;
                if (area != null && !area.isBlank() && !"All Areas".equalsIgnoreCase(area)) {
                    String addr = s.getAddress() != null ? s.getAddress().toLowerCase() : "";
                    String name = s.getName() != null ? s.getName().toLowerCase() : "";
                    String aLow = area.trim().toLowerCase();
                    if (!addr.contains(aLow) && !name.contains(aLow)) continue;
                }

                if (!matchesMarketCategory(s.getSellerCategory(), category, s.getName(), s.getDescription(), true)) {
                    continue;
                }

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("shop_" + s.getId());
                m.setType(typeStr);
                m.setName(s.getName() != null ? s.getName() : "Shop");
                m.setCategory(s.getSellerCategory() != null ? s.getSellerCategory() : (isFundi ? "Fundi & Huduma" : "Maduka"));
                m.setArea(s.getAddress() != null && !s.getAddress().isBlank() ? s.getAddress() : "Dar es Salaam");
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
                if (f.getStatus() != null && !"AVAILABLE".equalsIgnoreCase(f.getStatus())) continue;

                Shop linkedShop = f.getShopId() != null ? shopById.get(f.getShopId()) : null;

                double lat = f.getLatitude();
                double lng = f.getLongitude();
                if ((lat == 0.0 || lng == 0.0) && linkedShop != null) {
                    lat = linkedShop.getLatitude();
                    lng = linkedShop.getLongitude();
                }
                if (lat == 0.0 || lng == 0.0) {
                    long idSeed = f.getId() != null ? f.getId() : 1L;
                    lat = -6.7924 + ((idSeed % 100) * 0.001);
                    lng = 39.2083 + ((idSeed % 100) * 0.001);
                }

                if (minLat != null && lat < minLat) continue;
                if (maxLat != null && lat > maxLat) continue;
                if (minLng != null && lng < minLng) continue;
                if (maxLng != null && lng > maxLng) continue;

                if (latitude != null && longitude != null && radiusKm != null && radiusKm > 0) {
                    if (haversineKm(latitude, longitude, lat, lng) > radiusKm) continue;
                }

                if (minBudget != null && minBudget > 0 && f.getPrice() < minBudget) continue;
                if (maxBudget != null && maxBudget > 0 && f.getPrice() > maxBudget) continue;

                boolean itemVerified = linkedShop != null && linkedShop.isVerified();
                if (verifiedOnly && !itemVerified) continue;

                String itemArea = (f.getAddress() != null && !f.getAddress().isBlank())
                        ? f.getAddress()
                        : (linkedShop != null && linkedShop.getAddress() != null && !linkedShop.getAddress().isBlank() ? linkedShop.getAddress() : "Dar es Salaam");

                if (area != null && !area.isBlank() && !"All Areas".equalsIgnoreCase(area)) {
                    String aLow = area.trim().toLowerCase();
                    String titleLow = f.getTitle() != null ? f.getTitle().toLowerCase() : "";
                    if (!itemArea.toLowerCase().contains(aLow) && !titleLow.contains(aLow)) continue;
                }

                if (!matchesMarketCategory(f.getCategory(), category, f.getTitle(), f.getDescription(), false)) {
                    continue;
                }

                if (boostedOnly && !f.isBoosted()) continue;

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("item_" + f.getId());
                m.setType("ITEM");
                m.setName(f.getTitle() != null ? f.getTitle() : "Bidhaa");
                m.setCategory(f.getCategory() != null ? f.getCategory() : "Samani");
                m.setArea(itemArea);
                m.setLatitude(lat);
                m.setLongitude(lng);
                m.setPrice(f.getPrice());
                m.setVerified(itemVerified);
                m.setBoosted(f.isBoosted());
                m.setImageUrl(!f.getImages().isEmpty() ? f.getImages().get(0) : null);
                m.setShopId(f.getShopId());
                m.setSellerName(f.getOwnerName() != null ? f.getOwnerName() : (linkedShop != null ? linkedShop.getName() : null));
                m.setContactPhone(f.getContactPhone() != null ? f.getContactPhone() : (linkedShop != null ? linkedShop.getContactPhone() : null));
                m.setWhatsappPhone(linkedShop != null && linkedShop.getWhatsappPhone() != null ? linkedShop.getWhatsappPhone() : m.getContactPhone());

                markers.add(m);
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
