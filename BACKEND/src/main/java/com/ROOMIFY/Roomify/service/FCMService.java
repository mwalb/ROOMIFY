package com.ROOMIFY.Roomify.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FCMService {

    private static final Logger log = LoggerFactory.getLogger(FCMService.class);
    private static final String CHANNEL_MESSAGES = "roomify_messages_high";
    private static final String CHANNEL_ALERTS = "roomify_alerts_high";

    private boolean isFirebaseAvailable() {
        return !FirebaseApp.getApps().isEmpty();
    }

    private String resolveChannelId(Map<String, String> data) {
        String type = data != null ? data.getOrDefault("type", "") : "";
        return "CHAT".equalsIgnoreCase(type) ? CHANNEL_MESSAGES : CHANNEL_ALERTS;
    }

    private String resolveTag(Map<String, String> data) {
        if (data == null) return "roomify_general";
        String type = data.getOrDefault("type", "GENERAL");
        if ("CHAT".equalsIgnoreCase(type)) {
            String senderId = data.getOrDefault("senderId", data.getOrDefault("referenceId", "chat"));
            return "roomify_chat_" + senderId;
        }
        String refId = data.getOrDefault("referenceId", "");
        return "roomify_alert_" + type.toLowerCase() + "_" + refId;
    }

    private AndroidConfig buildHighPriorityAndroidConfig(String title, String body, Map<String, String> data) {
        String channelId = resolveChannelId(data);
        AndroidNotification androidNotification = AndroidNotification.builder()
                .setTitle(title)
                .setBody(body)
                .setChannelId(channelId)
                .setSound("default")
                .setColor("#1A237E")
                .setTag(resolveTag(data))
                .setPriority(AndroidNotification.Priority.MAX)
                .setVisibility(AndroidNotification.Visibility.PUBLIC)
                .setDefaultVibrateTimings(true)
                .build();

        return AndroidConfig.builder()
                .setPriority(AndroidConfig.Priority.HIGH)
                .setTtl(3600L * 1000L)
                .setNotification(androidNotification)
                .build();
    }

    private ApnsConfig buildApnsConfig() {
        return ApnsConfig.builder()
                .setAps(Aps.builder().setSound("default").build())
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
        merged.putIfAbsent("title", title != null ? title : "Roomify");
        merged.putIfAbsent("body", body != null ? body : "");
        merged.putIfAbsent("channelId", resolveChannelId(data));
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
            Notification notification = Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build();

            Message.Builder messageBuilder = Message.builder()
                    .setToken(fcmToken)
                    .setNotification(notification)
                    .setAndroidConfig(buildHighPriorityAndroidConfig(title, body, data))
                    .setApnsConfig(buildApnsConfig())
                    .putAllData(buildMergedData(title, body, data));

            String response = FirebaseMessaging.getInstance().send(messageBuilder.build());
            log.debug("FCM high-priority notification dispatched (messageId={})", response);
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
            Notification notification = Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build();

            MulticastMessage.Builder messageBuilder = MulticastMessage.builder()
                    .addAllTokens(fcmTokens)
                    .setNotification(notification)
                    .setAndroidConfig(buildHighPriorityAndroidConfig(title, body, data))
                    .setApnsConfig(buildApnsConfig())
                    .putAllData(buildMergedData(title, body, data));

            BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(messageBuilder.build());
            log.info("FCM multicast complete: success={}, failure={}",
                    response.getSuccessCount(), response.getFailureCount());
        } catch (Exception e) {
            log.warn("Failed to send FCM multicast notification: {}", e.getMessage());
        }
    }
}
