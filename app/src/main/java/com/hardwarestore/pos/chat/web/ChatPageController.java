package com.hardwarestore.pos.chat.web;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.hardwarestore.pos.chat.dto.ChatMessageDto;
import com.hardwarestore.pos.chat.service.ChatService;

@Controller
public class ChatPageController {

    private final ChatService chatService;
    private final SimpMessagingTemplate template;

    public ChatPageController(ChatService chatService, SimpMessagingTemplate template) {
        this.chatService = chatService;
        this.template = template;
    }

    /** Pantalla del cliente. */
    @GetMapping("/chat")
    public String customerChat(Principal principal, Model model) {
        model.addAttribute("conversationId", chatService.openConversationForCustomer(principal.getName()));
        model.addAttribute("title", "Chat con la ferretería");
        return "chat";
    }

    /** Bandeja del vendedor. */
    @GetMapping("/pos/chat")
    public String inbox(Principal principal, Model model) {
        model.addAttribute("items", chatService.inbox(principal.getName()));
        return "chat-inbox";
    }

    /** Pantalla del vendedor para una conversación. */
    @GetMapping("/pos/chat/{id}")
    public String sellerChat(@PathVariable Long id, Principal principal, Model model) {
        chatService.requireAccess(principal.getName(), id);
        model.addAttribute("conversationId", id);
        model.addAttribute("title", "Conversación #" + id);
        model.addAttribute("staff", true);
        return "chat";
    }

    /** El vendedor devuelve la conversación al bot. */
    @PostMapping("/pos/chat/{id}/release")
    public String release(@PathVariable Long id, Principal principal) {
        ChatMessageDto notice = chatService.releaseToBot(principal.getName(), id);
        template.convertAndSend("/topic/conversations/" + id, notice);
        return "redirect:/pos/chat";
    }

    /** Historial (lo usa el JavaScript al abrir la pantalla). */
    @GetMapping("/api/chat/conversations/{id}/messages")
    @ResponseBody
    public List<ChatMessageDto> history(@PathVariable Long id, Principal principal) {
        return chatService.history(principal.getName(), id);
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalArgumentException.class)
    @ResponseBody
    public ResponseEntity<String> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ex.getMessage());
    }
}
