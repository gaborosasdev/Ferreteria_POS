package com.hardwarestore.pos.chat.dto;

import java.time.OffsetDateTime;

import com.hardwarestore.pos.chat.entity.ChatMessage;

public record ChatMessageDto(Long id, Long conversationId, String role, Long senderUserId,
                             String content, OffsetDateTime createdAt) {

    public static ChatMessageDto from(ChatMessage m) {
        return new ChatMessageDto(m.getId(), m.getConversationId(), m.getRole(),
                m.getSenderUserId(), m.getContent(), m.getCreatedAt());
    }
}
