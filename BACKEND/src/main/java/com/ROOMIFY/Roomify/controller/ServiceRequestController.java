package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.FundiListingDTO;
import com.ROOMIFY.Roomify.dto.ServiceRequestCreateRequest;
import com.ROOMIFY.Roomify.dto.ServiceRequestDTO;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.MediaStorageService;
import com.ROOMIFY.Roomify.service.ServiceRequestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/service-requests")
public class ServiceRequestController {

    @Autowired
    private ServiceRequestService serviceRequestService;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private MediaStorageService mediaStorageService;

    @GetMapping("/fundis")
    public ResponseEntity<ApiResponse<List<FundiListingDTO>>> findFundis(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false, defaultValue = "false") boolean verifiedOnly
    ) {
        List<FundiListingDTO> fundis = serviceRequestService.findFundis(category, lat, lng, verifiedOnly);
        return ResponseEntity.ok(new ApiResponse<>(true, fundis, "Fundis retrieved"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> create(@RequestBody ServiceRequestCreateRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            ServiceRequestDTO created = serviceRequestService.createDirectRequest(currentUser, request);
            return ResponseEntity.ok(new ApiResponse<>(true, created, "Service request sent"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/quick")
    public ResponseEntity<ApiResponse<List<ServiceRequestDTO>>> createQuick(@RequestBody ServiceRequestCreateRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            List<ServiceRequestDTO> created = serviceRequestService.createQuickRequest(currentUser, request);
            return ResponseEntity.ok(new ApiResponse<>(true, created, "Quick request sent to nearest verified Fundis"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @GetMapping("/mine")
    public ResponseEntity<ApiResponse<List<ServiceRequestDTO>>> getMine() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        return ResponseEntity.ok(new ApiResponse<>(true, serviceRequestService.getMyRequests(currentUser), "Client service requests retrieved"));
    }

    @GetMapping("/incoming")
    public ResponseEntity<ApiResponse<List<ServiceRequestDTO>>> getIncoming() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        return ResponseEntity.ok(new ApiResponse<>(true, serviceRequestService.getIncomingRequests(currentUser), "Incoming Fundi service requests retrieved"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> getById(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            return ResponseEntity.ok(new ApiResponse<>(true, serviceRequestService.getById(id, currentUser), "Service request retrieved"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> accept(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            Double agreedPrice = parseDouble(body != null ? body.get("agreedPrice") : null);
            ServiceRequestDTO updated = serviceRequestService.acceptRequest(id, currentUser, agreedPrice);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service request accepted"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> decline(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            String reason = body != null && body.get("reason") != null ? body.get("reason").toString() : null;
            ServiceRequestDTO updated = serviceRequestService.declineRequest(id, currentUser, reason);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service request declined"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/counter-offer")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> counterOffer(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            Double counterPrice = parseDouble(body.get("price") != null ? body.get("price") : body.get("quotedPrice"));
            String note = body.get("note") != null ? body.get("note").toString() : null;
            ServiceRequestDTO updated = serviceRequestService.counterOffer(id, currentUser, counterPrice, note);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Counter-offer sent"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> start(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            ServiceRequestDTO updated = serviceRequestService.startRequest(id, currentUser);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service job started"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> complete(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            Double finalAgreedPrice = parseDouble(body != null ? body.get("agreedPrice") : null);
            ServiceRequestDTO updated = serviceRequestService.completeRequest(id, currentUser, finalAgreedPrice);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service job completed"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            String reason = body != null && body.get("reason") != null ? body.get("reason").toString() : null;
            ServiceRequestDTO updated = serviceRequestService.cancelRequest(id, currentUser, reason);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service request cancelled"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> confirm(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            ServiceRequestDTO updated = serviceRequestService.confirmCompletion(id, currentUser);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Service completion confirmed"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/{id}/rate")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> rate(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            Integer rating = parseInteger(body.get("rating"));
            String comment = body.get("comment") != null ? body.get("comment").toString() : null;
            ServiceRequestDTO updated = serviceRequestService.rateRequest(id, currentUser, rating, comment);
            return ResponseEntity.ok(new ApiResponse<>(true, updated, "Thank you for rating this Fundi"));
        } catch (ResponseStatusException ex) {
            return errorResponse(ex);
        }
    }

    @PostMapping("/upload-photo")
    public ResponseEntity<ApiResponse<String>> uploadPhoto(@RequestParam("image") MultipartFile file) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) return unauthorized();
        try {
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Image file is empty"));
            }
            String fileUrl = "/uploads/service-requests/" + currentUser.getId() + "/" + UUID.randomUUID() + ".jpg";
            mediaStorageService.storeMedia(fileUrl, file.getContentType(), file.getBytes());
            return ResponseEntity.ok(new ApiResponse<>(true, fileUrl, "Photo uploaded"));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, ex.getMessage()));
        }
    }

    private <T> ResponseEntity<ApiResponse<T>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse<>(false, null, "Authentication required"));
    }

    private <T> ResponseEntity<ApiResponse<T>> errorResponse(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(new ApiResponse<>(false, null, ex.getReason() != null ? ex.getReason() : "Request failed"));
    }

    private static Double parseDouble(Object val) {
        if (val == null) return null;
        if (val instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(val.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer parseInteger(Object val) {
        if (val == null) return null;
        if (val instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(val.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }
}
