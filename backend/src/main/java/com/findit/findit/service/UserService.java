package com.findit.findit.service;

import com.findit.findit.dto.ChangePasswordRequest;
import com.findit.findit.dto.UpdateProfileRequest;
import com.findit.findit.dto.UserDashboardSummary;
import com.findit.findit.dto.UserProfileResponse;
import com.findit.findit.entity.AuditEntityType;
import com.findit.findit.entity.ItemStatus;
import com.findit.findit.entity.ItemType;
import com.findit.findit.entity.User;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ClaimRepository claimRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;
    private final AuditService auditService;

    public UserService(
            UserRepository userRepository,
            ItemRepository itemRepository,
            ClaimRepository claimRepository,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            PasswordEncoder passwordEncoder,
            StorageService storageService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.passwordEncoder = passwordEncoder;
        this.storageService = storageService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentProfile(Long userId) {
        return UserProfileResponse.from(getUserEntity(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getUserEntity(userId);
        user.setFullName(request.fullName().trim());
        user.setPhoneNumber(StringUtils.hasText(request.phoneNumber()) ? request.phoneNumber().trim() : null);
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public UserProfileResponse updateProfilePicture(Long userId, MultipartFile file) {
        User user = getUserEntity(userId);
        String oldUrl = user.getProfileImageUrl();
        String newUrl = storageService.storeImage(file, "avatars");
        user.setProfileImageUrl(newUrl);
        User saved = userRepository.save(user);
        storageService.deleteIfLocal(oldUrl);
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new BadRequestException("New password and confirmation do not match.");
        }
        User user = getUserEntity(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.record(AuditEntityType.USER, user.getId(), "PASSWORD_CHANGED",
                null, null, user.getId(), "User changed password");
    }

    @Transactional(readOnly = true)
    public UserDashboardSummary getDashboardSummary(Long userId) {
        return new UserDashboardSummary(
                itemRepository.countByReporterIdAndType(userId, ItemType.LOST),
                itemRepository.countByReporterIdAndType(userId, ItemType.FOUND),
                itemRepository.countByReporterIdAndStatus(userId, ItemStatus.ACTIVE),
                itemRepository.countByReporterIdAndStatus(userId, ItemStatus.RETURNED),
                claimRepository.countByClaimantId(userId),
                claimRepository.countReceivedByOwner(userId),
                conversationRepository.countByStarterIdOrOwnerId(userId, userId),
                messageRepository.countTotalUnreadForUser(userId)
        );
    }
}
