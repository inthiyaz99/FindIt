package com.findit.findit.service;

import com.findit.findit.dto.ItemRequest;
import com.findit.findit.dto.ItemResponse;
import com.findit.findit.dto.PagedResponse;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.ForbiddenOperationException;
import com.findit.findit.exception.InvalidStateTransitionException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.ClaimRepository;
import com.findit.findit.repository.ConversationRepository;
import com.findit.findit.repository.ItemRepository;
import com.findit.findit.repository.ItemSpecifications;
import com.findit.findit.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.Year;
import java.util.List;

@Service
public class ItemService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ItemRepository itemRepository;
    private final ClaimRepository claimRepository;
    private final ConversationRepository conversationRepository;
    private final UserService userService;
    private final StorageService storageService;
    private final AuditService auditService;
    private final boolean requireModerationApproval;

    public ItemService(
            ItemRepository itemRepository,
            ClaimRepository claimRepository,
            ConversationRepository conversationRepository,
            UserService userService,
            StorageService storageService,
            AuditService auditService,
            @Value("${findit.moderation.require-approval:false}") boolean requireModerationApproval) {
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
        this.conversationRepository = conversationRepository;
        this.userService = userService;
        this.storageService = storageService;
        this.auditService = auditService;
        this.requireModerationApproval = requireModerationApproval;
    }

    @Transactional
    public ItemResponse createItem(Long reporterId, ItemRequest request, MultipartFile image) {
        User reporter = userService.getUserEntity(reporterId);

        Item item = new Item();
        item.setPublicCode(generateUniquePublicCode());
        item.setType(request.type());
        item.setTitle(request.title().trim());
        item.setCategory(request.category());
        item.setDescription(request.description().trim());
        item.setPrivateVerificationNote(
                StringUtils.hasText(request.privateVerificationNote())
                        ? request.privateVerificationNote().trim()
                        : null
        );
        item.setLocation(request.location().trim());
        item.setIncidentDate(request.incidentDate());
        item.setReporter(reporter);
        item.setStatus(requireModerationApproval ? ItemStatus.PENDING_REVIEW : ItemStatus.ACTIVE);

        if (image != null && !image.isEmpty()) {
            item.setImageUrl(storageService.storeImage(image, "items"));
        }

        Item saved = itemRepository.save(item);
        auditService.record(AuditEntityType.ITEM, saved.getId(), "ITEM_CREATED",
                null, saved.getStatus().name(), reporterId,
                saved.getType().name() + " item reported: " + saved.getPublicCode());

        return ItemResponse.from(saved, true);
    }

    @Transactional(readOnly = true)
    public ItemResponse getItemDetails(Long itemId, UserPrincipal viewer) {
        Item item = getItemEntity(itemId);
        boolean isOwner = viewer != null && viewer.getId().equals(item.getReporter().getId());
        boolean isAdmin = viewer != null && viewer.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin
                && item.getStatus() != ItemStatus.ACTIVE
                && item.getStatus() != ItemStatus.RETURNED) {
            throw new ResourceNotFoundException("Item listing not found.");
        }
        return ItemResponse.from(item, isOwner || isAdmin);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ItemResponse> searchPublicItems(
            String q,
            ItemType type,
            ItemCategory category,
            String location,
            ItemStatus status,
            String sortParam,
            int page,
            int size) {

        List<ItemStatus> allowedStatuses;
        if (status == null) {
            allowedStatuses = List.of(ItemStatus.ACTIVE);
        } else if (status == ItemStatus.ACTIVE || status == ItemStatus.RETURNED) {
            allowedStatuses = List.of(status);
        } else {
            throw new BadRequestException("Public search only supports ACTIVE or RETURNED listings.");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Sort sort = resolveSort(sortParam);
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Page<Item> result = itemRepository.findAll(
                ItemSpecifications.filterItems(q, type, category, location, allowedStatuses),
                pageable
        );
        return PagedResponse.from(result.map(item -> ItemResponse.from(item, false)));
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> getRecentItems() {
        return itemRepository.findTop6ByStatusOrderByCreatedAtDesc(ItemStatus.ACTIVE)
                .stream()
                .map(item -> ItemResponse.from(item, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<ItemResponse> getMyItems(Long userId, ItemType type, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Item> items = type != null
                ? itemRepository.findByReporterIdAndTypeOrderByCreatedAtDesc(userId, type, pageable)
                : itemRepository.findByReporterIdOrderByCreatedAtDesc(userId, pageable);
        return PagedResponse.from(items.map(item -> ItemResponse.from(item, true)));
    }

    @Transactional
    public ItemResponse updateItem(Long itemId, Long userId, ItemRequest request) {
        Item item = getItemEntity(itemId);
        ensureOwner(item, userId);

        if (item.getStatus() == ItemStatus.RETURNED || item.getStatus() == ItemStatus.REJECTED) {
            throw new InvalidStateTransitionException("Items with status " + item.getStatus() + " cannot be edited.");
        }

        item.setType(request.type());
        item.setTitle(request.title().trim());
        item.setCategory(request.category());
        item.setDescription(request.description().trim());
        item.setPrivateVerificationNote(
                StringUtils.hasText(request.privateVerificationNote())
                        ? request.privateVerificationNote().trim()
                        : null
        );
        item.setLocation(request.location().trim());
        item.setIncidentDate(request.incidentDate());

        Item saved = itemRepository.save(item);
        return ItemResponse.from(saved, true);
    }

    @Transactional
    public ItemResponse uploadItemImage(Long itemId, Long userId, MultipartFile image) {
        Item item = getItemEntity(itemId);
        ensureOwner(item, userId);
        if (item.getStatus() == ItemStatus.RETURNED) {
            throw new InvalidStateTransitionException("Cannot change image on a returned item.");
        }
        String oldUrl = item.getImageUrl();
        String newUrl = storageService.storeImage(image, "items");
        item.setImageUrl(newUrl);
        Item saved = itemRepository.save(item);
        storageService.deleteIfLocal(oldUrl);
        return ItemResponse.from(saved, true);
    }

    @Transactional
    public ItemResponse updateOwnStatus(Long itemId, Long userId, ItemStatus targetStatus) {
        Item item = getItemEntity(itemId);
        ensureOwner(item, userId);

        ItemStatus current = item.getStatus();
        if (current == targetStatus) {
            return ItemResponse.from(item, true);
        }

        boolean valid = switch (current) {
            case ACTIVE -> targetStatus == ItemStatus.CLOSED
                    || (targetStatus == ItemStatus.RETURNED && item.getType() == ItemType.LOST);
            case CLOSED -> targetStatus == ItemStatus.ACTIVE;
            case PENDING_REVIEW -> targetStatus == ItemStatus.CLOSED;
            default -> false;
        };

        if (!valid) {
            if (current == ItemStatus.ACTIVE && targetStatus == ItemStatus.RETURNED && item.getType() == ItemType.FOUND) {
                throw new InvalidStateTransitionException(
                        "Found items are marked RETURNED after an approved ownership claim handover is completed.");
            }
            throw new InvalidStateTransitionException(
                    "Invalid item status transition from " + current + " to " + targetStatus + ".");
        }

        item.setStatus(targetStatus);
        Item saved = itemRepository.save(item);
        auditService.record(AuditEntityType.ITEM, saved.getId(), "ITEM_STATUS_UPDATED",
                current.name(), targetStatus.name(), userId, "Updated by owner");
        return ItemResponse.from(saved, true);
    }

    @Transactional
    public void deleteItem(Long itemId, Long userId, boolean isAdmin) {
        Item item = getItemEntity(itemId);
        if (!isAdmin) {
            ensureOwner(item, userId);
        }
        boolean hasClaims = !claimRepository.findByItemIdAndStatusIn(
                itemId, List.of(ClaimStatus.values())).isEmpty();
        boolean hasConversations = conversationRepository.findAllForUser(item.getReporter().getId())
                .stream().anyMatch(c -> c.getItem().getId().equals(itemId));

        if (hasClaims || hasConversations) {
            throw new BadRequestException(
                    "This listing has linked claims or conversations and cannot be deleted. Close the listing instead.");
        }

        String imageUrl = item.getImageUrl();
        itemRepository.delete(item);
        storageService.deleteIfLocal(imageUrl);
        auditService.record(AuditEntityType.ITEM, itemId, "ITEM_DELETED",
                item.getStatus().name(), null, userId, "Item deleted");
    }

    @Transactional(readOnly = true)
    public Item getItemEntity(Long itemId) {
        return itemRepository.findWithReporterById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item listing not found."));
    }

    private void ensureOwner(Item item, Long userId) {
        if (!item.getReporter().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to modify this item listing.");
        }
    }

    private Sort resolveSort(String sortParam) {
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sortParam) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "incidentDateDesc" -> Sort.by(Sort.Direction.DESC, "incidentDate", "createdAt");
            case "incidentDateAsc" -> Sort.by(Sort.Direction.ASC, "incidentDate", "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private String generateUniquePublicCode() {
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 15; attempt++) {
            StringBuilder sb = new StringBuilder("FI-").append(year).append('-');
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!itemRepository.existsByPublicCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique item public code.");
    }
}
