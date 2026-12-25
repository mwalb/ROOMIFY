package com.ROOMIFY.Roomify.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class FCMService {

    private static final Logger log = LoggerFactory.getLogger(FCMService.class);

    private boolean isFirebaseAvailable() {
        return !FirebaseApp.getApps().isEmpty();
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
                    .setNotification(notification);

            if (data != null && !data.isEmpty()) {
                for (Map.Entry<String, String> entry : data.entrySet()) {
                    messageBuilder.putData(entry.getKey(), entry.getValue());
                }
            }

            String response = FirebaseMessaging.getInstance().send(messageBuilder.build());
            log.debug("FCM notification dispatched (messageId={})", response);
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
                    .setNotification(notification);

            if (data != null && !data.isEmpty()) {
                for (Map.Entry<String, String> entry : data.entrySet()) {
                    messageBuilder.putData(entry.getKey(), entry.getValue());
                }
            }

            BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(messageBuilder.build());
            log.info("FCM multicast complete: success={}, failure={}",
                    response.getSuccessCount(), response.getFailureCount());
        } catch (Exception e) {
            log.warn("Failed to send FCM multicast notification: {}", e.getMessage());
        }
    }
}
