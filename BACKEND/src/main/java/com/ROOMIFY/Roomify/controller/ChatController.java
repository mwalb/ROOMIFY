package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.ChatMessage;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.ChatMessageRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatMessageRepository chatRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired(required = false)
    private NotificationService notificationService;

    private <T> ResponseEntity<ApiResponse<T>> denied(User user) {
        HttpStatus status = user == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN;
        return ResponseEntity.status(status)
                .body(new ApiResponse<>(false, null, user == null ? "Authentication required" : "Access denied"));
    }

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<ChatMessage>> sendMessage(@RequestBody ChatMessage message) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return denied(null);
        }
        try {
            // The sender is always the authenticated user; prevents impersonation.
            message.setId(null);
            message.setSenderId(currentUser.getId());
            if (message.getReceiverId() == null || message.getReceiverId().equals(currentUser.getId())) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "A valid receiver is required"));
            }
            message.setTimestamp(LocalDateTime.now());
            message.setRead(false);

            // Normalize direct non-room chats (roomId <= 0 -> 0L) for consistent history/grouping
            if (message.getRoomId() != null && message.getRoomId() > 0) {
                roomRepository.findById(message.getRoomId()).ifPresent(room -> {
                    message.setRoomTitle(room.getTitle());
                });
            } else {
                message.setRoomId(0L);
            }

            ChatMessage saved = chatRepository.save(message);

            if (notificationService != null) {
                try {
                    String preview = saved.getContent() != null && saved.getContent().length() > 140
                            ? saved.getContent().substring(0, 140) + "..."
                            : saved.getContent();
                    String senderName = currentUser.getName() != null && !currentUser.getName().isBlank()
                            ? currentUser.getName()
                            : "Roomify User";
                    java.util.Map<String, String> chatMeta = new java.util.HashMap<>();
                    chatMeta.put("senderId", String.valueOf(currentUser.getId()));
                    chatMeta.put("senderName", senderName);
                    chatMeta.put("roomId", String.valueOf(saved.getRoomId() != null ? saved.getRoomId() : 0L));
                    if (saved.getRoomTitle() != null && !saved.getRoomTitle().isBlank()) {
                        chatMeta.put("roomTitle", saved.getRoomTitle());
                    }
                    if (saved.getTimestamp() != null) {
                        chatMeta.put("timestamp", saved.getTimestamp().toString());
                    }
                    notificationService.sendInAppAndPush(
                            saved.getReceiverId(),
                            senderName,
                            preview != null ? preview : "You have a new message",
                            "CHAT",
                            saved.getId(),
                            chatMeta
                    );
                } catch (Exception ignored) {
                }
            }

            return ResponseEntity.ok(new ApiResponse<>(true, saved, "Message sent"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<ChatMessage>>> getHistory(
            @RequestParam Long user1,
            @RequestParam Long user2,
            @RequestParam(required = false) Long roomId) {

        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, user1) && !currentUserService.isSelfOrAdmin(currentUser, user2)) {
            return denied(currentUser);
        }

        List<ChatMessage> history;
        if (roomId != null && roomId > 0) {
            history = chatRepository.findConversationForRoom(user1, user2, roomId);
        } else if (roomId != null && roomId == 0L) {
            history = chatRepository.findDirectConversation(user1, user2);
        } else {
            history = chatRepository.findConversation(user1, user2);
        }

        // Dynamically resolve room title in real time (3NF compliant)
        if (roomId != null && roomId > 0) {
            roomRepository.findById(roomId).ifPresent(room -> {
                for (ChatMessage m : history) {
                    m.setRoomTitle(room.getTitle());
                }
            });
        }

        return ResponseEntity.ok(new ApiResponse<>(true, history, "History retrieved"));
    }

    @GetMapping("/conversations/{userId}")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getConversations(@PathVariable Long userId) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, userId)) {
            return denied(currentUser);
        }
        List<ChatMessage> allMessages = chatRepository.findAllForUserOrderByNewest(userId);
        java.util.Map<String, ChatMessage> latestByThread = new java.util.LinkedHashMap<>();
        for (ChatMessage msg : allMessages) {
            Long otherId = msg.getSenderId().equals(userId) ? msg.getReceiverId() : msg.getSenderId();
            Long normRoomId = (msg.getRoomId() != null && msg.getRoomId() > 0) ? msg.getRoomId() : 0L;
            String threadKey = otherId + ":" + normRoomId;
            latestByThread.putIfAbsent(threadKey, msg);
        }
        List<ChatMessage> latest = new java.util.ArrayList<>(latestByThread.values());

        List<Map<String, Object>> result = latest.stream().map(msg -> {
            Long otherId = msg.getSenderId().equals(userId) ? msg.getReceiverId() : msg.getSenderId();
            User otherUser = userRepository.findById(otherId).orElse(null);

            // Dynamically resolve room title from Room table, or preserve service/product context
            String roomTitle;
            if (msg.getRoomId() != null && msg.getRoomId() > 0) {
                Room r = roomRepository.findById(msg.getRoomId()).orElse(null);
                if (r != null && r.getTitle() != null && !r.getTitle().isBlank()) {
                    roomTitle = r.getTitle();
                } else if (msg.getRoomTitle() != null && !msg.getRoomTitle().isBlank()) {
                    roomTitle = msg.getRoomTitle();
                } else {
                    roomTitle = "Property Inquiry";
                }
            } else if (msg.getRoomTitle() != null && !msg.getRoomTitle().isBlank()) {
                roomTitle = msg.getRoomTitle();
            } else if (otherUser != null && (UserRole.FUNDI.equals(otherUser.getRole()) || UserRole.FURNITURE_SELLER.equals(otherUser.getRole()))) {
                roomTitle = "Service & Marketplace Inquiry";
            } else {
                roomTitle = "Direct Inquiry";
            }

            java.util.Map<String, Object> convMap = new java.util.HashMap<>();
            convMap.put("conversationId", msg.getId());
            convMap.put("otherPartyId", otherId);
            convMap.put("otherPartyName", otherUser != null ? otherUser.getName() : "Unknown User");
            convMap.put("otherPartyRole", otherUser != null && otherUser.getRole() != null ? otherUser.getRole().toString() : "UNKNOWN");
            convMap.put("lastMessage", msg.getContent());
            convMap.put("lastMessageTime", msg.getTimestamp().toString());
            convMap.put("roomId", msg.getRoomId() != null ? msg.getRoomId() : 0L);
            convMap.put("roomTitle", roomTitle);

            return convMap;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(new ApiResponse<>(true, result, "Conversations retrieved"));
    }
}
