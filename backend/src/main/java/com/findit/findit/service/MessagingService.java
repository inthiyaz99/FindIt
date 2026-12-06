package com.findit.findit.service;

import com.findit.findit.dto.*;
import com.findit.findit.entity.*;
import com.findit.findit.exception.BadRequestException;
import com.findit.findit.exception.ForbiddenOperationException;
import com.findit.findit.exception.ResourceNotFoundException;
import com.findit.findit.repository.ConversationRepository;
import com.findit.findit.repository.MessageRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class MessagingService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ItemService itemService;
    private final UserService userService;
    private final SimpMessagingTemplate messagingTemplate;

    public MessagingService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            ItemService itemService,
            UserService userService,
            SimpMessagingTemplate messagingTemplate) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.itemService = itemService;
        this.userService = userService;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public ConversationDetailResponse startOrGetConversation(Long currentUserId, StartConversationRequest request) {
        Item item = itemService.getItemEntity(request.itemId());
        if (item.getReporter().getId().equals(currentUserId)) {
            throw new BadRequestException("You cannot start a conversation with yourself on your own listing.");
        }

        Optional<Conversation> existingOpt = conversationRepository.findByItemIdAndStarterId(item.getId(), currentUserId);
        Conversation conversation;
        if (existingOpt.isPresent()) {
            conversation = existingOpt.get();
        } else {
            if (item.getStatus() != ItemStatus.ACTIVE) {
                throw new BadRequestException("Conversations can only be started on active item listings.");
            }
            User starter = userService.getUserEntity(currentUserId);
            conversation = new Conversation();
            conversation.setItem(item);
            conversation.setStarter(starter);
            conversation.setOwner(item.getReporter());
            conversation = conversationRepository.save(conversation);
        }

        if (StringUtils.hasText(request.initialMessage())) {
            persistAndBroadcastMessage(conversation, currentUserId, request.initialMessage());
        }

        return getConversationDetail(conversation.getId(), currentUserId);
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> getMyConversations(Long currentUserId) {
        return conversationRepository.findAllForUser(currentUserId)
                .stream()
                .map(c -> toSummary(c, currentUserId))
                .toList();
    }

    @Transactional
    public ConversationDetailResponse getConversationDetail(Long conversationId, Long currentUserId) {
        Conversation conversation = loadAndVerifyParticipant(conversationId, currentUserId);
        int updated = messageRepository.markConversationAsRead(conversationId, currentUserId, Instant.now());
        if (updated > 0) {
            Long otherId = getOtherParticipant(conversation, currentUserId).getId();
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(otherId),
                    "/queue/read-receipts",
                    new ReadReceiptEvent(conversationId, currentUserId)
            );
        }

        List<MessageResponse> messages = messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(MessageResponse::from)
                .toList();

        return new ConversationDetailResponse(toSummary(conversation, currentUserId), messages);
    }

    @Transactional
    public MessageResponse sendMessage(Long conversationId, Long currentUserId, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BadRequestException("Message content cannot be empty.");
        }
        Conversation conversation = loadAndVerifyParticipant(conversationId, currentUserId);
        return persistAndBroadcastMessage(conversation, currentUserId, content);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long currentUserId) {
        return messageRepository.countTotalUnreadForUser(currentUserId);
    }

    private MessageResponse persistAndBroadcastMessage(Conversation conversation, Long senderId, String content) {
        ItemStatus itemStatus = conversation.getItem().getStatus();
        if (itemStatus != ItemStatus.ACTIVE && itemStatus != ItemStatus.RETURNED) {
            throw new BadRequestException("Messaging is disabled because this item listing is " + itemStatus + ".");
        }

        User sender = conversation.getStarter().getId().equals(senderId)
                ? conversation.getStarter()
                : conversation.getOwner();

        Message message = new Message();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setContent(content.trim());
        message.setRead(false);

        Message saved = messageRepository.save(message);
        conversation.setLastMessageAt(saved.getCreatedAt() != null ? saved.getCreatedAt() : Instant.now());
        conversationRepository.save(conversation);

        MessageResponse dto = MessageResponse.from(saved);
        Long recipientId = getOtherParticipant(conversation, senderId).getId();

        messagingTemplate.convertAndSendToUser(String.valueOf(recipientId), "/queue/messages", dto);
        messagingTemplate.convertAndSendToUser(String.valueOf(senderId), "/queue/messages", dto);

        return dto;
    }

    private Conversation loadAndVerifyParticipant(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findWithParticipantsById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found."));
        boolean isStarter = conversation.getStarter().getId().equals(userId);
        boolean isOwner = conversation.getOwner().getId().equals(userId);
        if (!isStarter && !isOwner) {
            throw new ForbiddenOperationException("You are not a participant in this conversation.");
        }
        return conversation;
    }

    private User getOtherParticipant(Conversation conversation, Long currentUserId) {
        return conversation.getStarter().getId().equals(currentUserId)
                ? conversation.getOwner()
                : conversation.getStarter();
    }

    private ConversationSummaryResponse toSummary(Conversation conversation, Long currentUserId) {
        User other = getOtherParticipant(conversation, currentUserId);
        Item item = conversation.getItem();
        Optional<Message> lastMsg = messageRepository.findTopByConversationIdOrderByCreatedAtDesc(conversation.getId());
        long unread = messageRepository.countByConversationIdAndSenderIdNotAndReadFalse(
                conversation.getId(), currentUserId);
        boolean canSend = item.getStatus() == ItemStatus.ACTIVE || item.getStatus() == ItemStatus.RETURNED;

        String preview = lastMsg.map(m -> {
            String text = m.getContent();
            return text.length() > 80 ? text.substring(0, 77) + "..." : text;
        }).orElse(null);

        return new ConversationSummaryResponse(
                conversation.getId(),
                item.getId(),
                item.getPublicCode(),
                item.getTitle(),
                item.getType(),
                item.getStatus(),
                item.getImageUrl(),
                other.getId(),
                other.getFullName(),
                other.getProfileImageUrl(),
                preview,
                conversation.getLastMessageAt(),
                unread,
                canSend,
                conversation.getCreatedAt()
        );
    }

    public record ReadReceiptEvent(Long conversationId, Long readerId) {}
}
