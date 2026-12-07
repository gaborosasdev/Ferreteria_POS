package com.hardwarestore.pos.chat.web;

import java.security.Principal;
import java.util.List;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import com.hardwarestore.pos.chat.dto.ChatMessageDto;
import com.hardwarestore.pos.chat.dto.IncomingMessage;
import com.hardwarestore.pos.chat.service.ChatService;

@Controller
public class ChatSocketController {

    private final ChatService chatService;
    private final SimpMessagingTemplate template;

    public ChatSocketController(ChatService chatService, SimpMessagingTemplate template) {
        this.chatService = chatService;
        this.template = template;
    }

    @MessageMapping("/conversations/{id}/send")
    public void send(@DestinationVariable Long id, IncomingMessage body, Principal principal) {
        String email = principal.getName();
        boolean staff = principal instanceof Authentication auth
                && auth.getAuthorities().stream()
                       .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SELLER"));

        List<ChatMessageDto> out = staff
                ? List.of(chatService.sendFromSeller(email, id, body.content()))
                : chatService.sendFromCustomer(email, id, body.content());

        out.forEach(m -> template.convertAndSend("/topic/conversations/" + id, m));
    }

    @MessageExceptionHandler(IllegalArgumentException.class)
    @SendToUser("/queue/errors")
    public String handleError(IllegalArgumentException ex) {
        return ex.getMessage();
    }
}
