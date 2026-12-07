package com.hardwarestore.pos.chat.bot;

import java.util.Map;

public record BotReply(String text, boolean handoff, Map<String, Object> metadata) {
}
