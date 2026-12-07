package com.hardwarestore.pos.chat.dto;

/** Lo único que el navegador manda: el texto. Quién es y en qué rol sale de la sesión. */
public record IncomingMessage(String content) {
}
