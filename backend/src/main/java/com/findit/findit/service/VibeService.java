package com.findit.findit.service;

import com.findit.findit.dto.PagedResponse;
import com.findit.findit.dto.VibeDtos;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.DuplicateResourceException;
import com.findit.findit.exception.ForbiddenOperationException;
import com.findit.findit.exception.InvalidStateTransitionException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.VibeMatchRepository;
import com.findit.findit.repository.VibeProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class VibeService {

    private final VibeProfileRepository vibeProfileRepository;
    private final VibeMatchRepository vibeMatchRepository;
    private final UserService userService;
    private final StorageService storageService;

    public VibeService(
            VibeProfileRepository vibeProfileRepository,
            VibeMatchRepository vibeMatchRepository,
            UserService userService,
            StorageService storageService) {
        this.vibeProfileRepository = vibeProfileRepository;
        this.vibeMatchRepository = vibeMatchRepository;
        this.userService = userService;
        this.storageService = storageService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<VibeDtos.VibeProfileResponse> browseProfiles(
            VibeIntent intent, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 30));
        Page<VibeProfile> result = vibeProfileRepository.searchActiveProfiles(
                intent, StringUtils.hasText(q) ? q.trim() : null, pageable);
        return PagedResponse.from(result.map(VibeDtos.VibeProfileResponse::from));
    }

    @Transactional(readOnly = true)
    public VibeDtos.VibeProfileResponse getMyProfile(Long userId) {
        return vibeProfileRepository.findByUserId(userId)
                .map(VibeDtos.VibeProfileResponse::from)
                .orElse(null);
    }

    @Transactional
    public VibeDtos.VibeProfileResponse upsertMyProfile(
            Long userId, VibeDtos.UpsertVibeProfileRequest request) {
        User user = userService.getUserEntity(userId);
        VibeProfile profile = vibeProfileRepository.findByUserId(userId).orElseGet(() -> {
            VibeProfile vp = new VibeProfile();
            vp.setUser(user);
            return vp;
        });

        profile.setDisplayAlias(StringUtils.hasText(request.displayAlias()) ? request.displayAlias().trim() : null);
        profile.setDepartment(request.department().trim());
        profile.setCampusYear(request.campusYear().trim());
        profile.setIntent(request.intent());
        profile.setBio(request.bio().trim());
        profile.setInterests(request.interests().trim());
        profile.setFavoriteFood(StringUtils.hasText(request.favoriteFood()) ? request.favoriteFood().trim() : null);
        profile.setVibePrompt(StringUtils.hasText(request.vibePrompt()) ? request.vibePrompt().trim() : null);
        profile.setActive(request.active());

        return VibeDtos.VibeProfileResponse.from(vibeProfileRepository.save(profile));
    }

    @Transactional
    public VibeDtos.VibeProfileResponse uploadVibePhoto(Long userId, MultipartFile file) {
        VibeProfile profile = vibeProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Please create your Campus Vibe profile first before uploading a photo."));
        String oldUrl = profile.getImageUrl();
        String newUrl = storageService.storeImage(file, "vibes");
        profile.setImageUrl(newUrl);
        VibeProfile saved = vibeProfileRepository.save(profile);
        storageService.deleteIfLocal(oldUrl);
        return VibeDtos.VibeProfileResponse.from(saved);
    }

    @Transactional
    public VibeDtos.VibeMatchResponse sendMatch(Long senderId, VibeDtos.CreateVibeMatchRequest request) {
        if (senderId.equals(request.receiverUserId())) {
            throw new BadRequestException("You cannot send a vibe match request to yourself.");
        }
        User sender = userService.getUserEntity(senderId);
        User receiver = userService.getUserEntity(request.receiverUserId());
        if (receiver.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("This user account is not active.");
        }

        // Check if the other user already sent a match to us -> instant mutual MATCHED
        Optional<VibeMatch> reverseOpt = vibeMatchRepository.findBySenderIdAndReceiverId(
                receiver.getId(), senderId);
        if (reverseOpt.isPresent()) {
            VibeMatch reverse = reverseOpt.get();
            if (reverse.getStatus() == VibeMatchStatus.PENDING) {
                reverse.setStatus(VibeMatchStatus.MATCHED);
                return VibeDtos.VibeMatchResponse.from(vibeMatchRepository.save(reverse));
            }
            if (reverse.getStatus() == VibeMatchStatus.MATCHED) {
                return VibeDtos.VibeMatchResponse.from(reverse);
            }
        }

        if (vibeMatchRepository.findBySenderIdAndReceiverId(senderId, receiver.getId()).isPresent()) {
            throw new DuplicateResourceException("You have already sent a vibe request to this campus member.");
        }

        VibeMatch match = new VibeMatch();
        match.setSender(sender);
        match.setReceiver(receiver);
        match.setStatus(VibeMatchStatus.PENDING);
        match.setIntroNote(StringUtils.hasText(request.introNote()) ? request.introNote().trim() : null);

        return VibeDtos.VibeMatchResponse.from(vibeMatchRepository.save(match));
    }

    @Transactional(readOnly = true)
    public List<VibeDtos.VibeMatchResponse> getMyMatches(Long userId) {
        return vibeMatchRepository.findAllForUser(userId)
                .stream()
                .map(VibeDtos.VibeMatchResponse::from)
                .toList();
    }

    @Transactional
    public VibeDtos.VibeMatchResponse respondToMatch(Long matchId, Long currentUserId, boolean accept) {
        VibeMatch match = vibeMatchRepository.findWithUsersById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Vibe match request not found."));
        if (!match.getReceiver().getId().equals(currentUserId)) {
            throw new ForbiddenOperationException("Only the recipient can respond to this vibe match request.");
        }
        if (match.getStatus() != VibeMatchStatus.PENDING) {
            throw new InvalidStateTransitionException("This vibe match request has already been " + match.getStatus() + ".");
        }
        match.setStatus(accept ? VibeMatchStatus.MATCHED : VibeMatchStatus.DECLINED);
        return VibeDtos.VibeMatchResponse.from(vibeMatchRepository.save(match));
    }
}
