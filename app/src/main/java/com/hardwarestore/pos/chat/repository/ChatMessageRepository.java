package com.hardwarestore.pos.chat.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hardwarestore.pos.chat.entity.ChatMessage;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversationIdOrderByIdAsc(Long conversationId);

    // Últimos N mensajes (para dar contexto al modelo más adelante)
    List<ChatMessage> findByConversationIdOrderByIdDesc(Long conversationId, Pageable pageable);
}
