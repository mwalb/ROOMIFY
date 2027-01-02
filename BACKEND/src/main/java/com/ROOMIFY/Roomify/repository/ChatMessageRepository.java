package com.ROOMIFY.Roomify.repository;

import com.ROOMIFY.Roomify.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("SELECT m FROM ChatMessage m WHERE (m.senderId = :u1 AND m.receiverId = :u2) OR (m.senderId = :u2 AND m.receiverId = :u1) ORDER BY m.timestamp ASC")
    List<ChatMessage> findConversation(@Param("u1") Long userId1, @Param("u2") Long userId2);

    @Query("SELECT m FROM ChatMessage m WHERE (m.senderId = :u1 AND m.receiverId = :u2 AND m.roomId = :roomId) OR (m.senderId = :u2 AND m.receiverId = :u1 AND m.roomId = :roomId) ORDER BY m.timestamp ASC")
    List<ChatMessage> findConversationForRoom(@Param("u1") Long userId1, @Param("u2") Long userId2, @Param("roomId") Long roomId);

    @Query("SELECT m FROM ChatMessage m WHERE ((m.senderId = :u1 AND m.receiverId = :u2) OR (m.senderId = :u2 AND m.receiverId = :u1)) AND (m.roomId IS NULL OR m.roomId = 0) ORDER BY m.timestamp ASC")
    List<ChatMessage> findDirectConversation(@Param("u1") Long userId1, @Param("u2") Long userId2);

    List<ChatMessage> findByReceiverIdAndIsReadFalse(Long receiverId);

    long countByReceiverIdAndIsReadFalse(Long receiverId);

    @Query("SELECT m FROM ChatMessage m WHERE m.senderId = :userId OR m.receiverId = :userId ORDER BY m.timestamp DESC, m.id DESC")
    List<ChatMessage> findAllForUserOrderByNewest(@Param("userId") Long userId);
}
