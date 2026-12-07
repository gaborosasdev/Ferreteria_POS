package com.hardwarestore.pos.chat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hardwarestore.pos.chat.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findFirstByCustomerIdAndStatusInOrderByIdDesc(Long customerId, List<String> statuses);

    List<Conversation> findByStatusInOrderByIdAsc(List<String> statuses);
}
