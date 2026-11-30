package com.example.CONVERSATION_SERVICE.controller;

import com.example.CONVERSATION_SERVICE.dto.*;
import com.example.CONVERSATION_SERVICE.entity.MessageReceipt;
import com.example.CONVERSATION_SERVICE.payload.PagedResponse;
import com.example.CONVERSATION_SERVICE.service.*;

import com.example.CONVERSATION_SERVICE.utils.TraceIdUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
public class MessageController {

    private final UserPresenceService presenceService;
    private final MessageService messageService;
    private final ConversationService conversationService;
    private final MessageReceiptService messageReceiptService;
    private final MessageDeliveryService messageDeliveryService;

    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<ApiResponse<PagedResponse<MessageResponse>>> getMessages(
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            HttpServletRequest request,
            Principal principal
    ) {
        Long currentUserId = extractUserId(principal);
        int adjustedPage = Math.max(page - 1, 0);
        PagedResponse<MessageResponse> messages = messageService.getMessages(
                conversationId,
                currentUserId,
                adjustedPage, size, sortBy, sortDirection
        );

        PagedResponse<MessageResponse> response =
                PagedResponse.<MessageResponse>builder()
                        .content(messages.getContent())
                        .size(messages.getSize())
                        .page(messages.getPage())
                        .first(messages.isFirst())
                        .last(messages.isLast())
                        .totalElements(messages.getTotalElements())
                        .totalPages(messages.getTotalPages())
                        .build();

        return ResponseEntity.ok(
                ApiResponse.<PagedResponse<MessageResponse>>builder()
                        .success(true)
                        .message("Messages fetched successfully")
                        .status(HttpStatus.OK.value())
                        .data(response)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(LocalDateTime.now())
                        .build()
        );
    }

    @GetMapping("/{conversationId}/unread-count")
    public ResponseEntity<ApiResponse<Long>> getConversationUnreadCount(
            @PathVariable Long conversationId,
            HttpServletRequest request,
            Principal principal
    ) {
        Long userId = Long.parseLong(principal.getName());
        conversationService.verifyParticipant(
                conversationId,
                userId
        );

        long unread = messageReceiptService.getUnreadCount(
                conversationId,
                userId
        );

        return ResponseEntity.ok(
                ApiResponse.<Long>builder()
                        .success(true)
                        .message("Unread Count Fetched successfully")
                        .status(HttpStatus.OK.value())
                        .data(unread)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(java.time.LocalDateTime.now())
                        .build()
        );
    }

    @PatchMapping("/{conversationId}/messages/{messageId}/delivered")
    public ResponseEntity<ApiResponse<MessageStatusUpdate>> markDelivered(
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            HttpServletRequest request,
            Principal principal
    ) {
        Long userId = Long.parseLong(principal.getName());

        MessageReceipt receipt = messageReceiptService.markDelivered(
                conversationId,
                messageId,
                userId
        );

        MessageStatusUpdate update = new MessageStatusUpdate(
                messageId,
                conversationId,
                userId,
                receipt.getDeliveredAt(),
                receipt.getReadAt()
        );

        messageDeliveryService.notifySenderOfStatus(receipt);

        return ResponseEntity.ok(
                ApiResponse.<MessageStatusUpdate>builder()
                        .success(true)
                        .message("Message marked as delivered")
                        .status(HttpStatus.OK.value())
                        .data(update)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(java.time.LocalDateTime.now())
                        .build()
        );
    }

    @PatchMapping("/{conversationId}/messages/{messageId}/read")
    public ResponseEntity<ApiResponse<MessageStatusUpdate>> markRead(
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            HttpServletRequest request,
            Principal principal
    ) {
        Long userId = Long.parseLong(principal.getName());

        MessageReceipt receipt = messageReceiptService.markRead(
                conversationId,
                messageId,
                userId
        );

        MessageStatusUpdate update = new MessageStatusUpdate(
                messageId,
                conversationId,
                userId,
                receipt.getDeliveredAt(),
                receipt.getReadAt()
        );

        messageDeliveryService.notifySenderOfStatus(receipt);

        return ResponseEntity.ok(
                ApiResponse.<MessageStatusUpdate>builder()
                        .success(true)
                        .message("Message marked as read")
                        .status(HttpStatus.OK.value())
                        .data(update)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(java.time.LocalDateTime.now())
                        .build()
        );
    }

    @PatchMapping("/{conversationId}/read")
    public ResponseEntity<ApiResponse<ConversationReadResult>> markConversationRead(
            @PathVariable Long conversationId,
            HttpServletRequest request,
            Principal principal
    ) {
        Long userId = Long.parseLong(principal.getName());

        conversationService.verifyParticipant(
                conversationId,
                userId
        );

        ConversationReadResult result = messageReceiptService.markConversationRead(
                conversationId,
                userId
        );

        Long otherUserId = conversationService.getOtherParticipant(
                conversationId,
                userId
        );

        messageDeliveryService.notifySenderConversationRead(
                result,
                otherUserId
        );

        return ResponseEntity.ok(
                ApiResponse.<ConversationReadResult>builder()
                        .success(true)
                        .message("Conversation marked as read")
                        .status(HttpStatus.OK.value())
                        .data(result)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(java.time.LocalDateTime.now())
                        .build()
        );
    }

    @GetMapping("/{conversationId}/presence")
    public ResponseEntity<ApiResponse<ConversationPresenceResponse>> getPresence(
            @PathVariable Long conversationId,
            HttpServletRequest request,
            Principal principal
    ) {
        Long currentUserId = Long.parseLong(principal.getName());

        ConversationResponse conversation = conversationService.getConversationForUser(
                conversationId,
                currentUserId
        );

        UserPresenceResponse first = new UserPresenceResponse(
                conversation.participantOneId(),
                presenceService.isOnline(conversation.participantOneId()),
                presenceService.getActiveSessionCount(conversation.participantOneId())
        );

        UserPresenceResponse second = new UserPresenceResponse(
                conversation.participantTwoId(),
                presenceService.isOnline(conversation.participantTwoId()),
                presenceService.getActiveSessionCount(conversation.participantTwoId())
        );

        ConversationPresenceResponse response = new ConversationPresenceResponse(
                conversationId, java.util.List.of(first, second)
        );

        return ResponseEntity.ok(
                ApiResponse.<ConversationPresenceResponse>builder()
                        .success(true)
                        .message("Conversation presence information")
                        .status(HttpStatus.OK.value())
                        .data(response)
                        .errors(null)
                        .path(request.getRequestURI())
                        .traceId(TraceIdUtil.generate())
                        .timestamp(java.time.LocalDateTime.now())
                        .build()
        );
    }

    private Long extractUserId(
            Principal principal
    ) {
        if (principal == null) {

            throw new IllegalStateException(
                    "Authenticated principal is required"
            );
        }

        return Long.parseLong(principal.getName());
    }
}

//CHATBOTS, MEDIA UPLOAD AND DOWNLOAD