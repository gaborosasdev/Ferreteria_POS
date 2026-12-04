
package com.ferreteria.chat.controller;

import java.util.List;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.ferreteria.chat.model.Mensaje;
import com.ferreteria.chat.model.RolMensaje;
import com.ferreteria.chat.service.ChatService;

@Controller
public class ChatController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatController(
            ChatService chatService,
            SimpMessagingTemplate messagingTemplate) {

        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    // Recibir mensajes enviados por el cliente o vendedor
    @MessageMapping("/conversaciones/{conversacionId}/enviar")
    public void recibirMensaje(
            @DestinationVariable Long conversacionId,
            Mensaje mensaje) {

        Mensaje mensajeGuardado = chatService.enviarMensaje(
                conversacionId,
                mensaje.getRemitenteId(),
                mensaje.getContenido(),
                mensaje.getRol()
        );

        // Distribuir mensaje a los participantes
        messagingTemplate.convertAndSend(
                "/topic/conversaciones/" + conversacionId,
                mensajeGuardado
        );
    }

    // Consultar mensajes anteriores de una conversacion
    @MessageMapping("/conversaciones/{conversacionId}/historial")
    public void obtenerHistorial(
            @DestinationVariable Long conversacionId) {

        List<Mensaje> mensajes =
                chatService.obtenerMensajes(conversacionId);

        messagingTemplate.convertAndSend(
                "/topic/conversaciones/" + conversacionId + "/historial",
                mensajes
        );
    }
}

