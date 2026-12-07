package com.hardwarestore.pos.chat.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hardwarestore.pos.chat.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findFirstByCustomerIdAndStatusInOrderByIdDesc(Long customerId, List<String> statuses);

    List<Conversation> findByStatusInOrderByIdAsc(List<String> statuses);

    /** Conversaciones activas que este usuario puede ver (sin asignar o asignadas a él). */
    @Query("select count(c) from Conversation c where c.status in :statuses "
         + "and (c.assignedUserId is null or c.assignedUserId = :userId)")
    long countVisible(@Param("userId") Long userId, @Param("statuses") List<String> statuses);
}
