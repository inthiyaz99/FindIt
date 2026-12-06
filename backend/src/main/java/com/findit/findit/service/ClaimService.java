package com.findit.findit.service;

import com.findit.findit.dto.ClaimMoreInfoRequest;
import com.findit.findit.dto.ClaimResponse;
import com.findit.findit.dto.CreateClaimRequest;
import com.findit.findit.dto.ReviewClaimRequest;
import com.findit.findit.entity.*;
import com.findit.findit.exception.*;
import com.findit.findit.repository.ClaimRepository;
import com.findit.findit.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;

@Service
public class ClaimService {

    private static final List<ClaimStatus> ACTIVE_CLAIM_STATUSES = List.of(
            ClaimStatus.PENDING,
            ClaimStatus.MORE_INFORMATION_REQUIRED,
            ClaimStatus.APPROVED
    );

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final ItemService itemService;
    private final UserService userService;
    private final AuditService auditService;

    public ClaimService(
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            ItemService itemService,
            UserService userService,
            AuditService auditService) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.itemService = itemService;
        this.userService = userService;
        this.auditService = auditService;
    }

    @Transactional
    public ClaimResponse submitClaim(Long claimantId, CreateClaimRequest request) {
        Item item = itemService.getItemEntity(request.itemId());
        if (item.getType() != ItemType.FOUND) {
            throw new BadRequestException("Ownership claims can only be submitted for FOUND item listings.");
        }
        if (item.getStatus() != ItemStatus.ACTIVE) {
            throw new InvalidStateTransitionException(
                    "Claims cannot be submitted for listings with status " + item.getStatus() + ".");
        }
        if (item.getReporter().getId().equals(claimantId)) {
            throw new BadRequestException("You cannot submit an ownership claim on your own item listing.");
        }
        if (claimRepository.existsByItemIdAndClaimantIdAndStatusIn(item.getId(), claimantId, ACTIVE_CLAIM_STATUSES)) {
            throw new DuplicateResourceException("You already have an active ownership claim on this item.");
        }

        User claimant = userService.getUserEntity(claimantId);
        Claim claim = new Claim();
        claim.setItem(item);
        claim.setClaimant(claimant);
        claim.setOwnershipDetails(request.ownershipDetails().trim());
        claim.setStatus(ClaimStatus.PENDING);

        Claim saved = claimRepository.save(claim);
        auditService.record(AuditEntityType.CLAIM, saved.getId(), "CLAIM_SUBMITTED",
                null, ClaimStatus.PENDING.name(), claimantId, "Claim submitted for item " + item.getPublicCode());
        return ClaimResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> getMySubmittedClaims(Long claimantId) {
        return claimRepository.findByClaimantIdOrderByCreatedAtDesc(claimantId)
                .stream()
                .map(ClaimResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> getReceivedClaims(Long ownerId) {
        return claimRepository.findReceivedByItemOwner(ownerId)
                .stream()
                .map(ClaimResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClaimResponse getClaimById(Long claimId, Long userId, boolean isAdmin) {
        Claim claim = getClaimEntity(claimId);
        boolean isClaimant = claim.getClaimant().getId().equals(userId);
        boolean isItemOwner = claim.getItem().getReporter().getId().equals(userId);
        if (!isClaimant && !isItemOwner && !isAdmin) {
            throw new ForbiddenOperationException("You do not have permission to view this claim.");
        }
        return ClaimResponse.from(claim);
    }

    @Transactional
    public ClaimResponse respondToMoreInfo(Long claimId, Long claimantId, ClaimMoreInfoRequest request) {
        Claim claim = getClaimEntity(claimId);
        if (!claim.getClaimant().getId().equals(claimantId)) {
            throw new ForbiddenOperationException("Only the claimant can respond to an information request.");
        }
        if (claim.getStatus() != ClaimStatus.MORE_INFORMATION_REQUIRED) {
            throw new InvalidStateTransitionException(
                    "Additional information can only be submitted when status is MORE_INFORMATION_REQUIRED.");
        }
        claim.setAdditionalInfoResponse(request.additionalInfoResponse().trim());
        claim.setStatus(ClaimStatus.PENDING);
        Claim saved = claimRepository.save(claim);

        auditService.record(AuditEntityType.CLAIM, saved.getId(), "CLAIM_INFO_PROVIDED",
                ClaimStatus.MORE_INFORMATION_REQUIRED.name(), ClaimStatus.PENDING.name(),
                claimantId, "Claimant provided additional verification details");
        return ClaimResponse.from(saved);
    }

    @Transactional
    public ClaimResponse reviewClaim(Long claimId, Long reviewerId, boolean isAdmin, ReviewClaimRequest request) {
        Claim claim = getClaimEntity(claimId);
        boolean isItemOwner = claim.getItem().getReporter().getId().equals(reviewerId);
        if (!isItemOwner && !isAdmin) {
            throw new ForbiddenOperationException("Only the item finder or an administrator can review this claim.");
        }

        ClaimStatus current = claim.getStatus();
        ClaimStatus target = request.status();

        if (current != ClaimStatus.PENDING && current != ClaimStatus.MORE_INFORMATION_REQUIRED) {
            throw new InvalidStateTransitionException(
                    "Cannot transition claim from " + current + " to " + target + ".");
        }

        if (target != ClaimStatus.MORE_INFORMATION_REQUIRED
                && target != ClaimStatus.APPROVED
                && target != ClaimStatus.REJECTED) {
            throw new InvalidStateTransitionException(
                    "Review decision must be MORE_INFORMATION_REQUIRED, APPROVED, or REJECTED.");
        }

        if (target == ClaimStatus.MORE_INFORMATION_REQUIRED) {
            if (!StringUtils.hasText(request.reasonOrNote())) {
                throw new BadRequestException("Please specify what additional information is needed.");
            }
            claim.setAdditionalInfoRequest(request.reasonOrNote().trim());
        } else if (target == ClaimStatus.REJECTED) {
            if (!StringUtils.hasText(request.reasonOrNote())) {
                throw new BadRequestException("Please provide a rejection reason.");
            }
            claim.setRejectionReason(request.reasonOrNote().trim());
        } else {
            // APPROVED
            Item item = claim.getItem();
            if (item.getStatus() != ItemStatus.ACTIVE) {
                throw new InvalidStateTransitionException(
                        "Cannot approve claim because item status is " + item.getStatus() + ".");
            }
            boolean alreadyApprovedOrCompleted = !claimRepository.findByItemIdAndStatusIn(
                    item.getId(), List.of(ClaimStatus.APPROVED, ClaimStatus.COMPLETED)).isEmpty();
            if (alreadyApprovedOrCompleted) {
                throw new InvalidStateTransitionException(
                        "Another claim on this item is already approved or completed.");
            }
        }

        User reviewer = userService.getUserEntity(reviewerId);
        claim.setStatus(target);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(Instant.now());

        Claim saved = claimRepository.save(claim);
        auditService.record(AuditEntityType.CLAIM, saved.getId(), "CLAIM_REVIEWED",
                current.name(), target.name(), reviewerId, request.reasonOrNote());
        return ClaimResponse.from(saved);
    }

    @Transactional
    public ClaimResponse completeHandover(Long claimId, Long actorId, boolean isAdmin) {
        Claim claim = getClaimEntity(claimId);
        boolean isItemOwner = claim.getItem().getReporter().getId().equals(actorId);
        if (!isItemOwner && !isAdmin) {
            throw new ForbiddenOperationException("Only the item finder or an administrator can complete handover.");
        }
        if (claim.getStatus() != ClaimStatus.APPROVED) {
            throw new InvalidStateTransitionException("A claim must be APPROVED before handover can be completed.");
        }

        Item item = claim.getItem();
        if (item.getStatus() == ItemStatus.RETURNED) {
            throw new InvalidStateTransitionException("This item has already been marked as returned.");
        }

        Instant now = Instant.now();
        claim.setStatus(ClaimStatus.COMPLETED);
        claim.setCompletedAt(now);
        Claim savedClaim = claimRepository.save(claim);

        ItemStatus previousItemStatus = item.getStatus();
        item.setStatus(ItemStatus.RETURNED);
        itemRepository.save(item);

        // Auto-reject any competing open claims on the same item
        List<Claim> otherOpenClaims = claimRepository.findByItemIdAndStatusIn(
                item.getId(), List.of(ClaimStatus.PENDING, ClaimStatus.MORE_INFORMATION_REQUIRED));
        User actor = userService.getUserEntity(actorId);
        for (Claim other : otherOpenClaims) {
            if (!other.getId().equals(savedClaim.getId())) {
                ClaimStatus prev = other.getStatus();
                other.setStatus(ClaimStatus.REJECTED);
                other.setRejectionReason("Item has been returned to the verified owner.");
                other.setReviewedBy(actor);
                other.setReviewedAt(now);
                claimRepository.save(other);
                auditService.record(AuditEntityType.CLAIM, other.getId(), "CLAIM_AUTO_REJECTED",
                        prev.name(), ClaimStatus.REJECTED.name(), actorId, "Competing claim closed upon item return");
            }
        }

        auditService.record(AuditEntityType.CLAIM, savedClaim.getId(), "CLAIM_HANDOVER_COMPLETED",
                ClaimStatus.APPROVED.name(), ClaimStatus.COMPLETED.name(), actorId, "Handover completed");
        auditService.record(AuditEntityType.ITEM, item.getId(), "ITEM_RETURNED",
                previousItemStatus.name(), ItemStatus.RETURNED.name(), actorId,
                "Returned via completed claim #" + savedClaim.getId());

        return ClaimResponse.from(savedClaim);
    }

    @Transactional(readOnly = true)
    public Claim getClaimEntity(Long claimId) {
        return claimRepository.findWithDetailsById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Ownership claim not found."));
    }
}
