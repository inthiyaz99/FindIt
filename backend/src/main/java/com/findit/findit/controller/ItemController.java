package com.findit.findit.controller;

import com.findit.findit.dto.ItemRequest;
import com.findit.findit.dto.ItemResponse;
import com.findit.findit.dto.ItemStatusUpdateRequest;
import com.findit.findit.dto.PagedResponse;
import com.findit.findit.entity.ItemCategory;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;
import com.findit.findit.security.SecurityUtils;
import com.findit.findit.security.UserPrincipal;
import com.findit.findit.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final SecurityUtils securityUtils;

    public ItemController(ItemService itemService, SecurityUtils securityUtils) {
        this.itemService = itemService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ItemResponse>> searchItems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) ItemCategory category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(
                itemService.searchPublicItems(q, type, category, location, status, sort, page, size));
    }

    @GetMapping("/recent")
    public ResponseEntity<List<ItemResponse>> getRecentItems() {
        return ResponseEntity.ok(itemService.getRecentItems());
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        return ResponseEntity.ok(Arrays.stream(ItemCategory.values()).map(Enum::name).toList());
    }

    @GetMapping("/my")
    public ResponseEntity<PagedResponse<ItemResponse>> getMyItems(
            @RequestParam(required = false) ItemType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(itemService.getMyItems(userId, type, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getItemById(
            @PathVariable Long id,
            Authentication authentication) {
        UserPrincipal principal = (authentication != null && authentication.getPrincipal() instanceof UserPrincipal up)
                ? up : null;
        return ResponseEntity.ok(itemService.getItemDetails(id, principal));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ItemResponse> createItemJson(@Valid @RequestBody ItemRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemService.createItem(userId, request, null));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ItemResponse> createItemMultipart(
            @RequestParam ItemType type,
            @RequestParam String title,
            @RequestParam ItemCategory category,
            @RequestParam String description,
            @RequestParam(required = false) String privateVerificationNote,
            @RequestParam String location,
            @RequestParam LocalDate incidentDate,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        Long userId = securityUtils.requireCurrentUser().getId();
        ItemRequest request = new ItemRequest(
                type, title, category, description, privateVerificationNote, location, incidentDate);
        validateManualItemRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemService.createItem(userId, request, image));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemResponse> updateItem(
            @PathVariable Long id,
            @Valid @RequestBody ItemRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(itemService.updateItem(id, userId, request));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ItemResponse> uploadItemImage(
            @PathVariable Long id,
            @RequestParam("image") MultipartFile image) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(itemService.uploadItemImage(id, userId, image));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ItemResponse> updateOwnStatus(
            @PathVariable Long id,
            @Valid @RequestBody ItemStatusUpdateRequest request) {
        Long userId = securityUtils.requireCurrentUser().getId();
        return ResponseEntity.ok(itemService.updateOwnStatus(id, userId, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteItem(@PathVariable Long id) {
        UserPrincipal current = securityUtils.requireCurrentUser();
        boolean isAdmin = current.getRole().name().equals("ADMIN");
        itemService.deleteItem(id, current.getId(), isAdmin);
        return ResponseEntity.ok(Map.of("message", "Item listing deleted."));
    }

    private void validateManualItemRequest(ItemRequest req) {
        // Bean validation handles JSON; enforce equivalent checks on multipart form params
        if (req.title() == null || req.title().trim().length() < 2 || req.title().trim().length() > 150) {
            throw new com.findit.findit.exception.BadRequestException("Item name must be between 2 and 150 characters.");
        }
        if (req.description() == null || req.description().trim().length() < 10 || req.description().trim().length() > 3000) {
            throw new com.findit.findit.exception.BadRequestException("Description must be between 10 and 3000 characters.");
        }
        if (req.location() == null || req.location().trim().length() < 2 || req.location().trim().length() > 200) {
            throw new com.findit.findit.exception.BadRequestException("Location must be between 2 and 200 characters.");
        }
        if (req.incidentDate() == null || req.incidentDate().isAfter(LocalDate.now())) {
            throw new com.findit.findit.exception.BadRequestException("Date lost or found cannot be in the future.");
        }
    }
}
