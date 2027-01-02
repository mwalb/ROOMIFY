package com.ROOMIFY.Roomify.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.ApsAlert;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MulticastMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FCMService {

    private static final Logger log = LoggerFactory.getLogger(FCMService.class);

    public static final String CHANNEL_MESSAGES = "roomify_messages_high";
    public static final String CHANNEL_BOOKINGS = "roomify_bookings_high";
    public static final String CHANNEL_NEARBY_ROOMS = "roomify_nearby_rooms_high";
    public static final String CHANNEL_PAYMENTS = "roomify_payments_high";
    public static final String CHANNEL_ACCOUNT = "roomify_account_high";

    private boolean isFirebaseAvailable() {
        return !FirebaseApp.getApps().isEmpty();
    }

    public String resolveChannelId(Map<String, String> data) {
        String type = data != null ? data.getOrDefault("type", "").toUpperCase(Locale.ROOT) : "";
        return switch (type) {
            case "CHAT" -> CHANNEL_MESSAGES;
            case "BOOKING", "SERVICE_REQUEST" -> CHANNEL_BOOKINGS;
            case "NEARBY_ROOM", "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" -> CHANNEL_NEARBY_ROOMS;
            case "PAYMENT", "ORDER" -> CHANNEL_PAYMENTS;
            default -> CHANNEL_ACCOUNT;
        };
    }

    private AndroidConfig buildHighPriorityDataAndroidConfig() {
        // Data-only HIGH priority Android push guarantees Firebase ALWAYS invokes
        // RoomifyFirebaseMessagingService.onMessageReceived() even when the app is
        // in the background or completely closed/swiped away — enabling WhatsApp-style
        // MessagingStyle, organized category channels, inline Quick Reply, and live
        // app-icon badge updates.
        return AndroidConfig.builder()
                .setPriority(AndroidConfig.Priority.HIGH)
                .setTtl(24L * 3600L * 1000L)
                .build();
    }

    private ApnsConfig buildApnsConfig(String title, String body, Map<String, String> data) {
        Aps.Builder apsBuilder = Aps.builder()
                .setAlert(ApsAlert.builder()
                        .setTitle(title != null ? title : "Roomify")
                        .setBody(body != null ? body : "")
                        .build())
                .setSound("default");

        if (data != null && data.containsKey("badgeCount")) {
            try {
                int badge = Integer.parseInt(data.get("badgeCount"));
                if (badge >= 0) {
                    apsBuilder.setBadge(badge);
                }
            } catch (NumberFormatException ignored) {}
        }

        return ApnsConfig.builder()
                .setAps(apsBuilder.build())
                .build();
    }

    private Map<String, String> buildMergedData(String title, String body, Map<String, String> data) {
        Map<String, String> merged = new HashMap<>();
        if (data != null) {
            for (Map.Entry<String, String> entry : data.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    merged.put(entry.getKey(), entry.getValue());
                }
            }
        }
        merged.put("title", title != null && !title.isBlank() ? title : "Roomify");
        merged.put("body", body != null ? body : "");
        merged.put("channelId", resolveChannelId(merged));
        merged.putIfAbsent("timestamp", String.valueOf(System.currentTimeMillis()));
        return merged;
    }

    public void sendNotificationToUser(String fcmToken, String title, String body, Map<String, String> data) {
        sendNotificationToUserWithResult(fcmToken, title, body, data);
    }

    public boolean sendNotificationToUserWithResult(String fcmToken, String title, String body, Map<String, String> data) {
        if (!isFirebaseAvailable()) {
            log.debug("Firebase not initialized; skipping push notification");
            return false;
        }
        if (fcmToken == null || fcmToken.isBlank()) {
            return false;
        }

        try {
            Map<String, String> mergedData = buildMergedData(title, body, data);

            Message message = Message.builder()
                    .setToken(fcmToken)
                    .setAndroidConfig(buildHighPriorityDataAndroidConfig())
                    .setApnsConfig(buildApnsConfig(title, body, mergedData))
                    .putAllData(mergedData)
                    .build();

            String response = FirebaseMessaging.getInstance().send(message);
            log.debug("FCM high-priority background data push dispatched (messageId={})", response);
            return response != null && !response.isBlank();
        } catch (Exception e) {
            log.warn("Failed to send FCM notification: {}", e.getMessage());
            return false;
        }
    }

    public void sendMulticastNotification(List<String> fcmTokens, String title, String body, Map<String, String> data) {
        if (!isFirebaseAvailable() || fcmTokens == null || fcmTokens.isEmpty()) {
            return;
        }

        try {
            Map<String, String> mergedData = buildMergedData(title, body, data);

            MulticastMessage message = MulticastMessage.builder()
                    .addAllTokens(fcmTokens)
                    .setAndroidConfig(buildHighPriorityDataAndroidConfig())
                    .setApnsConfig(buildApnsConfig(title, body, mergedData))
                    .putAllData(mergedData)
                    .build();

            BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(message);
            log.info("FCM multicast complete: success={}, failure={}",
                    response.getSuccessCount(), response.getFailureCount());
        } catch (Exception e) {
            log.warn("Failed to send FCM multicast notification: {}", e.getMessage());
        }
    }
}
