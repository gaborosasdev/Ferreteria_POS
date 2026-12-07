package com.hardwarestore.pos.chat.config;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.hardwarestore.pos.chat.service.ChatService;

/** Evita que un usuario se suscriba a la conversación de otro. */
@Component
public class SubscriptionGuard implements ChannelInterceptor {

    private static final Pattern TOPIC = Pattern.compile("^/topic/conversations/(\\d+)$");

    private final ChatService chatService;

    public SubscriptionGuard(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            return message;
        }
        Principal user = accessor.getUser();
        if (user == null) {
            throw new org.springframework.messaging.MessageDeliveryException("No autenticado");
        }
        String destination = accessor.getDestination();
        if (destination != null && destination.startsWith("/topic/")) {
            Matcher m = TOPIC.matcher(destination);
            if (!m.matches()) {
                throw new org.springframework.messaging.MessageDeliveryException("Destino no permitido");
            }
            chatService.requireAccess(user.getName(), Long.valueOf(m.group(1)));
        }
        return message;
    }
}
