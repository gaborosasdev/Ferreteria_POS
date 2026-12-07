package com.hardwarestore.pos.chat.dto;

/** status: "open" = atiende el bot; "transferred" = el cliente pidió vendedor o un vendedor ya entró. */
public record InboxItem(Long conversationId, String customerName, String status, boolean assigned) {
}
