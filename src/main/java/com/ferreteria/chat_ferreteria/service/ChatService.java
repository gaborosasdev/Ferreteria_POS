
package com.ferreteria.chat.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ferreteria.chat.model.Conversacion;
import com.ferreteria.chat.model.Mensaje;
import com.ferreteria.chat.model.RolMensaje;
import com.ferreteria.chat.repository.ConversacionRepository;
import com.ferreteria.chat.repository.MensajeRepository;

@Service
public class ChatService {

    private final MensajeRepository mensajeRepository;
    private final ConversacionRepository conversacionRepository;

    public ChatService(
            MensajeRepository mensajeRepository,
            ConversacionRepository conversacionRepository) {

        this.mensajeRepository = mensajeRepository;
        this.conversacionRepository = conversacionRepository;
    }

    // Enviar y guardar un mensaje
    @Transactional
    public Mensaje enviarMensaje(
            Long conversacionId,
            Long remitenteId,
            String contenido,
            RolMensaje rol) {

        if (conversacionId == null) {
            throw new IllegalArgumentException(
                    "La conversacion es obligatoria.");
        }

        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException(
                    "El mensaje no puede estar vacio.");
        }

        if (contenido.length() > 2000) {
            throw new IllegalArgumentException(
                    "El mensaje supera los 2000 caracteres.");
        }

        if (rol == null || rol == RolMensaje.bot) {
            throw new IllegalArgumentException(
                    "El rol del remitente no es valido.");
        }

        Conversacion conversacion = conversacionRepository
                .findById(conversacionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La conversacion no existe."));

        boolean esCliente = rol == RolMensaje.customer
                && conversacion.getClienteId() != null
                && conversacion.getClienteId().equals(remitenteId);

        boolean esVendedor = rol == RolMensaje.seller
                && conversacion.getUsuarioAsignadoId() != null
                && conversacion.getUsuarioAsignadoId().equals(remitenteId);

        if (!esCliente && !esVendedor) {
            throw new IllegalArgumentException(
                    "El usuario no pertenece a esta conversacion.");
        }

        Mensaje mensaje = new Mensaje();

        mensaje.setConversacionId(conversacionId);
        mensaje.setRol(rol);
        mensaje.setRemitenteId(remitenteId);
        mensaje.setContenido(contenido.trim());

        return mensajeRepository.save(mensaje);
    }

    // Consultar mensajes de una conversacion
    @Transactional(readOnly = true)
    public List<Mensaje> obtenerMensajes(Long conversacionId) {

        if (conversacionId == null
                || !conversacionRepository.existsById(conversacionId)) {
            throw new IllegalArgumentException(
                    "La conversacion no existe.");
        }

        return mensajeRepository
                .findByConversacionIdOrderByFechaEnvioAsc(conversacionId);
    }
}

