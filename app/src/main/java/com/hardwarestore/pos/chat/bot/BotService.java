package com.hardwarestore.pos.chat.bot;

/**
 * Contrato del chatbot. Hoy lo implementa CatalogBotService (búsqueda simple en el catálogo).
 * Después se agrega una implementación con un LLM sin tocar el resto del chat.
 */
public interface BotService {

    BotReply reply(Long conversationId, String customerText);
}
