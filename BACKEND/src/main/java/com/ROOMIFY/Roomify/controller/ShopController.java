package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.MarketMapMarkerDTO;
import com.ROOMIFY.Roomify.dto.ShopResponseDTO;
import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.service.AuditService;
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

@RestController
@RequestMapping("/api/shops")
public class ShopController {

    private static final Logger log = LoggerFactory.getLogger(ShopController.class);

    @Autowired
    private ShopRepository repository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private MediaStorageService mediaStorageService;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private AuditService auditService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShopResponseDTO>>> getAll() {
        List<Shop> all = repository.findAll();
        Map<String, ShopResponseDTO> unique = new LinkedHashMap<>();
        for (Shop s : all) {
            if (s != null && s.getId() != null) {
                String normName = s.getName() != null ? s.getName().trim().toLowerCase() : "";
                String normPhone = s.getContactPhone() != null ? s.getContactPhone().trim().replaceAll("[^0-9]", "") : "";
                String key = normName.isEmpty() ? ("id_" + s.getId()) : (normName + "_" + normPhone + "_" + s.getId());
                unique.putIfAbsent(key, ShopResponseDTO.fromEntity(s));
            }
        }
        return ResponseEntity.ok(new ApiResponse<>(true, new ArrayList<>(unique.values()), "Shops retrieved"));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<ShopResponseDTO>>> getMyShops() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (!currentUserService.canPostMarketplace(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Official Furniture Seller or Fundi account required"));
        }
        List<ShopResponseDTO> dtos = new ArrayList<>();
        for (Shop s : repository.findByOwnerId(currentUser.getId())) {
            ShopResponseDTO dto = ShopResponseDTO.fromEntity(s);
            if (dto != null) dtos.add(dto);
        }
        return ResponseEntity.ok(new ApiResponse<>(true, dtos, "Seller shops retrieved"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponseDTO>> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(s -> ResponseEntity.ok(new ApiResponse<>(true, ShopResponseDTO.fromEntity(s), "Shop found")))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<ApiResponse<ShopResponseDTO>> getByOwnerId(@PathVariable Long ownerId) {
        List<Shop> shops = repository.findByOwnerId(ownerId);
        if (!shops.isEmpty()) {
            return ResponseEntity.ok(new ApiResponse<>(true, ShopResponseDTO.fromEntity(shops.get(0)), "Seller profile found"));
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
    private static String resolveSupplyType(Furniture f) {
        if (f.getSupplyType() != null && !f.getSupplyType().isBlank()) {
            return f.getSupplyType().trim().toUpperCase();
        }
        String cond = f.getConditionStatus() != null ? f.getConditionStatus().trim().toUpperCase() : "";
        if (cond.contains("USED") || cond.contains("ZILIZOTUMIKA") || cond.contains("KUHAMA")) {
            return "USED_MOVING_OUT";
        }
        if (cond.contains("CUSTOM") || cond.contains("SERVICE") || cond.contains("ODA")) {
            return "CUSTOM_FUNDI";
        }
        return "READY_MADE";
    }

    @GetMapping("/map-markers")
    public ResponseEntity<ApiResponse<List<MarketMapMarkerDTO>>> getMarketMapMarkers(
            @RequestParam(required = false) Double minLat,
            @RequestParam(required = false) Double maxLat,
            @RequestParam(required = false) Double minLng,
            @RequestParam(required = false) Double maxLng,
            @RequestParam(required = false) String listingType, // ALL, SHOPS, FUNDI, ITEMS, READY_MADE, CUSTOM_FUNDI, USED_MOVING_OUT
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String supplyType,
            @RequestParam(required = false) Double minBudget,
            @RequestParam(required = false) Double maxBudget,
            @RequestParam(required = false, defaultValue = "false") Boolean verifiedOnly,
            @RequestParam(required = false, defaultValue = "false") Boolean boostedOnly,
            @RequestParam(required = false, defaultValue = "false") Boolean freeDelivery,
            @RequestParam(required = false, defaultValue = "false") Boolean payOnDelivery,
            @RequestParam(required = false, defaultValue = "false") Boolean installments,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm
    ) {
        List<MarketMapMarkerDTO> markers = new ArrayList<>();

        String ltUpper = listingType != null ? listingType.trim().toUpperCase() : "ALL";
        boolean ltIsSupplyType = "READY_MADE".equals(ltUpper) || "CUSTOM_FUNDI".equals(ltUpper) || "USED_MOVING_OUT".equals(ltUpper);
        String effectiveSupplyFilter = (supplyType != null && !supplyType.isBlank() && !"ALL".equalsIgnoreCase(supplyType))
                ? supplyType.trim().toUpperCase()
                : (ltIsSupplyType ? ltUpper : null);

        boolean includeShops = !ltIsSupplyType && (effectiveSupplyFilter == null) && (ltUpper.isBlank() ||
                "ALL".equals(ltUpper) ||
                "SHOPS".equals(ltUpper) ||
                "SHOP".equals(ltUpper) ||
                "MARKET".equals(ltUpper));
        boolean includeFundi = !ltIsSupplyType && (effectiveSupplyFilter == null) && (ltUpper.isBlank() ||
                "ALL".equals(ltUpper) ||
                "FUNDI".equals(ltUpper) ||
                "MAFUNDI".equals(ltUpper) ||
                "MARKET".equals(ltUpper));
        boolean includeItems = ltIsSupplyType || effectiveSupplyFilter != null || ltUpper.isBlank() ||
                "ALL".equals(ltUpper) ||
                "ITEMS".equals(ltUpper) ||
                "BIDHAA".equals(ltUpper) ||
                "FURNITURE".equals(ltUpper) ||
                "SAMANI".equals(ltUpper) ||
                "MARKET".equals(ltUpper);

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

                boolean hasRealGps = s.getLatitude() != 0.0 && s.getLongitude() != 0.0;
                double lat = s.getLatitude();
                double lng = s.getLongitude();
                if (!hasRealGps) {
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
                if (Boolean.TRUE.equals(verifiedOnly) && !s.isVerified()) continue;
                if (Boolean.TRUE.equals(boostedOnly) && !"PRO_SHOP".equalsIgnoreCase(s.getSellerPlan())) continue;
                if (Boolean.TRUE.equals(freeDelivery) && !s.isFreeDelivery()) continue;
                if (Boolean.TRUE.equals(payOnDelivery) && !s.isPayOnDelivery()) continue;
                if (Boolean.TRUE.equals(installments) && !s.isInstallmentsAccepted()) continue;
                if (area != null && !area.isBlank() && !"All Areas".equalsIgnoreCase(area)) {
                    String addr = s.getAddress() != null ? s.getAddress().toLowerCase() : "";
                    String mtaaStr = s.getMtaa() != null ? s.getMtaa().toLowerCase() : "";
                    String name = s.getName() != null ? s.getName().toLowerCase() : "";
                    String aLow = area.trim().toLowerCase();
                    if (!addr.contains(aLow) && !mtaaStr.contains(aLow) && !name.contains(aLow)) continue;
                }

                if (!matchesMarketCategory(s.getSellerCategory(), category, s.getName(), s.getDescription(), true)) {
                    continue;
                }

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("shop_" + s.getId());
                m.setType(typeStr);
                m.setName(s.getName() != null ? s.getName() : "Shop");
                m.setCategory(s.getSellerCategory() != null ? s.getSellerCategory() : (isFundi ? "Fundi & Huduma" : "Maduka"));
                String displayArea = s.getMtaa() != null && !s.getMtaa().isBlank() ? s.getMtaa()
                        : (s.getAddress() != null && !s.getAddress().isBlank() ? s.getAddress() : "Dar es Salaam");
                m.setArea(displayArea);
                m.setMtaa(s.getMtaa());
                m.setLatitude(lat);
                m.setLongitude(lng);
                m.setVerified(s.isVerified());
                m.setPhysicalLocationVerified(s.isVerified() && hasRealGps);
                m.setFreeDelivery(s.isFreeDelivery());
                m.setPayOnDelivery(s.isPayOnDelivery());
                m.setInstallmentsAccepted(s.isInstallmentsAccepted());
                m.setBoosted("PRO_SHOP".equalsIgnoreCase(s.getSellerPlan()));
                m.setImageUrl(s.getImages() != null && !s.getImages().isEmpty() ? s.getImages().get(0) : s.getLogoUrl());
                m.setShopId(s.getId());
                m.setSellerUserId(s.getOwnerId());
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

                String itemSupplyType = resolveSupplyType(f);
                if (effectiveSupplyFilter != null && !effectiveSupplyFilter.equalsIgnoreCase(itemSupplyType)) {
                    continue;
                }

                Shop linkedShop = f.getShopId() != null ? shopById.get(f.getShopId()) : null;

                boolean hasRealGps = (f.getLatitude() != 0.0 && f.getLongitude() != 0.0)
                        || (linkedShop != null && linkedShop.getLatitude() != 0.0 && linkedShop.getLongitude() != 0.0);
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
                boolean itemPhysicalVerified = itemVerified && hasRealGps;
                boolean itemFreeDelivery = "FREE_DELIVERY".equalsIgnoreCase(f.getDeliveryMode())
                        || (linkedShop != null && linkedShop.isFreeDelivery());
                boolean itemPayOnDelivery = f.isPayOnDelivery() || (linkedShop != null && linkedShop.isPayOnDelivery());
                boolean itemInstallments = f.isInstallmentsAccepted() || (linkedShop != null && linkedShop.isInstallmentsAccepted());

                if (Boolean.TRUE.equals(verifiedOnly) && !itemVerified) continue;
                if (Boolean.TRUE.equals(freeDelivery) && !itemFreeDelivery) continue;
                if (Boolean.TRUE.equals(payOnDelivery) && !itemPayOnDelivery) continue;
                if (Boolean.TRUE.equals(installments) && !itemInstallments) continue;

                String itemMtaa = (f.getMtaa() != null && !f.getMtaa().isBlank())
                        ? f.getMtaa()
                        : (linkedShop != null ? linkedShop.getMtaa() : null);
                String itemArea = (itemMtaa != null && !itemMtaa.isBlank())
                        ? itemMtaa
                        : ((f.getAddress() != null && !f.getAddress().isBlank())
                            ? f.getAddress()
                            : (linkedShop != null && linkedShop.getAddress() != null && !linkedShop.getAddress().isBlank() ? linkedShop.getAddress() : "Dar es Salaam"));

                if (area != null && !area.isBlank() && !"All Areas".equalsIgnoreCase(area)) {
                    String aLow = area.trim().toLowerCase();
                    String titleLow = f.getTitle() != null ? f.getTitle().toLowerCase() : "";
                    String addrLow = f.getAddress() != null ? f.getAddress().toLowerCase() : "";
                    if (!itemArea.toLowerCase().contains(aLow) && !addrLow.contains(aLow) && !titleLow.contains(aLow)) continue;
                }

                if (!matchesMarketCategory(f.getCategory(), category, f.getTitle(), f.getDescription(), false)) {
                    continue;
                }

                if (Boolean.TRUE.equals(boostedOnly) && !f.isBoosted()) continue;

                MarketMapMarkerDTO m = new MarketMapMarkerDTO();
                m.setId("item_" + f.getId());
                m.setType("ITEM");
                m.setName(f.getTitle() != null ? f.getTitle() : "Bidhaa");
                m.setCategory(f.getCategory() != null ? f.getCategory() : "Samani");
                m.setArea(itemArea);
                m.setMtaa(itemMtaa);
                m.setLatitude(lat);
                m.setLongitude(lng);
                m.setPrice(f.getPrice());
                m.setPriceMode(f.getPriceMode() != null && !f.getPriceMode().isBlank() ? f.getPriceMode() : "FIXED");
                m.setSupplyType(itemSupplyType);
                m.setVerified(itemVerified);
                m.setPhysicalLocationVerified(itemPhysicalVerified);
                m.setFreeDelivery(itemFreeDelivery);
                m.setPayOnDelivery(itemPayOnDelivery);
                m.setInstallmentsAccepted(itemInstallments);
                m.setBoosted(f.isBoosted());
                m.setImageUrl(f.getImages() != null && !f.getImages().isEmpty() ? f.getImages().get(0) : null);
                m.setShopId(f.getShopId());
                m.setSellerUserId(f.getPostedBy() != null ? f.getPostedBy() : (linkedShop != null ? linkedShop.getOwnerId() : null));
                m.setSellerName(f.getOwnerName() != null ? f.getOwnerName() : (linkedShop != null ? linkedShop.getName() : null));
                m.setContactPhone(f.getContactPhone() != null ? f.getContactPhone() : (linkedShop != null ? linkedShop.getContactPhone() : null));
                m.setWhatsappPhone(f.getWhatsappPhone() != null && !f.getWhatsappPhone().isBlank()
                        ? f.getWhatsappPhone()
                        : (linkedShop != null && linkedShop.getWhatsappPhone() != null ? linkedShop.getWhatsappPhone() : m.getContactPhone()));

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
    public ResponseEntity<ApiResponse<ShopResponseDTO>> create(@RequestBody Shop shop) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (!currentUserService.canPostMarketplace(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Only registered Furniture Sellers or Fundis can create profiles"));
        }
        if (shop.getName() == null || shop.getName().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "Shop name is required"));
        }

        shop.setId(null);
        shop.setOwnerId(currentUserService.isAdmin(currentUser) && shop.getOwnerId() != null
                ? shop.getOwnerId() : currentUser.getId());
        if (!currentUserService.isAdmin(currentUser)) {
            shop.setVerified(false);
            shop.setSellerPlan("FREE_TIER");
            shop.setListingQuota(5);
        }
        if (shop.getContactEmail() == null || shop.getContactEmail().isBlank()) {
            shop.setContactEmail(currentUser.getEmail());
        }
        if (shop.getContactPhone() == null || shop.getContactPhone().isBlank()) {
            shop.setContactPhone(currentUser.getPhone());
        }
        if (shop.getWhatsappPhone() == null || shop.getWhatsappPhone().isBlank()) {
            shop.setWhatsappPhone(shop.getContactPhone());
        }
        if (shop.getImages() == null) {
            shop.setImages(new ArrayList<>());
        }
        if (shop.getPortfolioImages() == null) {
            shop.setPortfolioImages(new ArrayList<>());
        }
        shop.setCreatedAt(LocalDateTime.now());
        shop.setUpdatedAt(LocalDateTime.now());

        Shop saved = repository.save(shop);
        return ResponseEntity.ok(new ApiResponse<>(true, ShopResponseDTO.fromEntity(saved), "Shop created"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponseDTO>> update(@PathVariable Long id, @RequestBody Shop updated) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Shop> existingOpt = repository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        Shop existing = existingOpt.get();
        if (!currentUserService.canManageShop(currentUser, existing)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to update this shop"));
        }

        if (updated.getName() != null && !updated.getName().isBlank()) existing.setName(updated.getName().trim());
        if (updated.getDescription() != null) existing.setDescription(updated.getDescription());
        if (updated.getAddress() != null) existing.setAddress(updated.getAddress());
        if (updated.getContactPhone() != null) existing.setContactPhone(updated.getContactPhone());
        if (updated.getWhatsappPhone() != null) existing.setWhatsappPhone(updated.getWhatsappPhone());
        if (updated.getContactEmail() != null) existing.setContactEmail(updated.getContactEmail());
        if (updated.getWebsiteUrl() != null) existing.setWebsiteUrl(updated.getWebsiteUrl());
        if (updated.getSellerCategory() != null) existing.setSellerCategory(updated.getSellerCategory());
        if (updated.getLatitude() != 0.0) existing.setLatitude(updated.getLatitude());
        if (updated.getLongitude() != 0.0) existing.setLongitude(updated.getLongitude());
        if (updated.getLogoUrl() != null) existing.setLogoUrl(updated.getLogoUrl());
        if (updated.getImages() != null) existing.setImages(new ArrayList<>(updated.getImages()));
        if (updated.getMtaa() != null) existing.setMtaa(updated.getMtaa());
        if (updated.getPortfolioImages() != null) existing.setPortfolioImages(new ArrayList<>(updated.getPortfolioImages()));
        if (updated.getDeliveryTerms() != null) existing.setDeliveryTerms(updated.getDeliveryTerms());
        if (updated.getOpeningHours() != null) existing.setOpeningHours(updated.getOpeningHours());
        if (updated.getPayoutProvider() != null) existing.setPayoutProvider(updated.getPayoutProvider());
        if (updated.getPayoutPhone() != null) existing.setPayoutPhone(updated.getPayoutPhone());
        if (updated.getPayoutName() != null) existing.setPayoutName(updated.getPayoutName());
        if (updated.getTinNumber() != null) existing.setTinNumber(updated.getTinNumber());
        existing.setDeliveryAvailable(updated.isDeliveryAvailable());
        existing.setStorePickup(updated.isStorePickup());
        existing.setFreeDelivery(updated.isFreeDelivery());
        existing.setAssemblyIncluded(updated.isAssemblyIncluded());
        existing.setPayOnDelivery(updated.isPayOnDelivery());
        existing.setInstallmentsAccepted(updated.isInstallmentsAccepted());
        existing.setUpdatedAt(LocalDateTime.now());

        Shop saved = repository.save(existing);
        return ResponseEntity.ok(new ApiResponse<>(true, ShopResponseDTO.fromEntity(saved), "Shop updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Shop> existingOpt = repository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        Shop existing = existingOpt.get();
        if (!currentUserService.canManageShop(currentUser, existing)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to delete this shop"));
        }

        List<Furniture> linkedFurniture = furnitureRepository.findByShopId(id);
        for (Furniture item : linkedFurniture) {
            item.setShopId(null);
            item.setUpdatedAt(LocalDateTime.now());
        }
        if (!linkedFurniture.isEmpty()) {
            furnitureRepository.saveAll(linkedFurniture);
        }

        repository.deleteById(id);
        return ResponseEntity.ok(new ApiResponse<>(true, null, "Shop deleted"));
    }

    @PutMapping("/{id}/verify")
    public ResponseEntity<ApiResponse<ShopResponseDTO>> verifyShop(
            @PathVariable Long id,
            @RequestParam(required = false) Boolean verified,
            @RequestBody(required = false) Map<String, Object> body) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Only administrators can verify shops"));
        }

        Optional<Shop> existingOpt = repository.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        boolean targetVerified = verified != null ? verified
                : (body != null && body.get("verified") instanceof Boolean b ? b : true);

        Shop existing = existingOpt.get();
        existing.setVerified(targetVerified);
        existing.setUpdatedAt(LocalDateTime.now());
        Shop saved = repository.save(existing);

        auditService.log(targetVerified ? "VERIFY_SHOP" : "UNVERIFY_SHOP",
                "Shop", id.toString(), "Shop " + existing.getName() + " verified=" + targetVerified);

        return ResponseEntity.ok(new ApiResponse<>(true, ShopResponseDTO.fromEntity(saved),
                targetVerified ? "Shop verified successfully" : "Shop verification revoked"));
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

        Optional<Shop> shopOpt = repository.findById(id);
        if (shopOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        Shop shop = shopOpt.get();
        if (!currentUserService.canManageShop(currentUser, shop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to upload images for this shop"));
        }

        try {
            List<String> imageUrls = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                String fileName = UUID.randomUUID() + ".jpg";
                String fileUrl = "/uploads/shops/" + id + "/" + fileName;
                mediaStorageService.storeMedia(fileUrl, file.getContentType(), file.getBytes());
                imageUrls.add(fileUrl);
            }

            if (shop.getImages() == null) {
                shop.setImages(new ArrayList<>());
            }
            shop.getImages().addAll(imageUrls);
            shop.setUpdatedAt(LocalDateTime.now());
            repository.save(shop);

            return ResponseEntity.ok(new ApiResponse<>(true, imageUrls, "Images uploaded"));
        } catch (Exception e) {
            log.error("Failed uploading images for shopId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @PostMapping("/{id}/portfolio")
    public ResponseEntity<ApiResponse<List<String>>> uploadPortfolioImages(
            @PathVariable Long id,
            @RequestParam("images") MultipartFile[] files) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }

        Optional<Shop> shopOpt = repository.findById(id);
        if (shopOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        Shop shop = shopOpt.get();
        if (!currentUserService.canManageShop(currentUser, shop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to upload portfolio images for this profile"));
        }

        try {
            List<String> imageUrls = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                String fileName = UUID.randomUUID() + ".jpg";
                String fileUrl = "/uploads/shops/" + id + "/portfolio/" + fileName;
                mediaStorageService.storeMedia(fileUrl, file.getContentType(), file.getBytes());
                imageUrls.add(fileUrl);
            }

            if (shop.getPortfolioImages() == null) {
                shop.setPortfolioImages(new ArrayList<>());
            }
            shop.getPortfolioImages().addAll(imageUrls);
            shop.setUpdatedAt(LocalDateTime.now());
            repository.save(shop);

            return ResponseEntity.ok(new ApiResponse<>(true, imageUrls, "Portfolio images uploaded"));
        } catch (Exception e) {
            log.error("Failed uploading portfolio images for shopId={}: {}", id, e.getMessage(), e);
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

        Optional<Shop> shopOpt = repository.findById(id);
        if (shopOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Shop not found"));
        }

        Shop shop = shopOpt.get();
        if (!currentUserService.canManageShop(currentUser, shop)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "You do not have permission to upload video for this shop"));
        }

        try {
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Video file is empty"));
            }
            String fileName = UUID.randomUUID() + ".mp4";
            String fileUrl = "/uploads/shops/" + id + "/" + fileName;
            String contentType = file.getContentType() != null ? file.getContentType() : "video/mp4";
            mediaStorageService.storeMedia(fileUrl, contentType, file.getBytes());

            shop.setVideoUrl(fileUrl);
            shop.setHasVideo(true);
            shop.setUpdatedAt(LocalDateTime.now());
            repository.save(shop);

            return ResponseEntity.ok(new ApiResponse<>(true, fileUrl, "Video uploaded"));
        } catch (Exception e) {
            log.error("Failed uploading video for shopId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }
}
