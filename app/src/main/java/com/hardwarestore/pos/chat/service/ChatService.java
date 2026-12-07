package com.hardwarestore.pos.chat.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.entity.AppUser;
import com.hardwarestore.pos.repository.AppUserRepository;
import com.hardwarestore.pos.chat.bot.BotReply;
import com.hardwarestore.pos.chat.bot.BotService;
import com.hardwarestore.pos.chat.dto.ChatMessageDto;
import com.hardwarestore.pos.chat.dto.InboxItem;
import com.hardwarestore.pos.chat.entity.ChatMessage;
import com.hardwarestore.pos.chat.entity.Conversation;
import com.hardwarestore.pos.chat.entity.Customer;
import com.hardwarestore.pos.chat.repository.ChatMessageRepository;
import com.hardwarestore.pos.chat.repository.ConversationRepository;
import com.hardwarestore.pos.chat.repository.CustomerRepository;

@Service
public class ChatService {

    private static final int MAX_LENGTH = 2000;

    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final CustomerRepository customers;
    private final AppUserRepository users;
    private final BotService bot;

    public ChatService(ConversationRepository conversations, ChatMessageRepository messages,
                       CustomerRepository customers, AppUserRepository users, BotService bot) {
        this.conversations = conversations;
        this.messages = messages;
        this.customers = customers;
        this.users = users;
        this.bot = bot;
    }

    /** El cliente abre el chat: reutiliza su conversación vigente o crea una nueva. */
    @Transactional
    public Long openConversationForCustomer(String email) {
        AppUser user = user(email);
        Customer customer = customers.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tu usuario no tiene un cliente asociado."));

        return conversations
                .findFirstByCustomerIdAndStatusInOrderByIdDesc(customer.getId(),
                        List.of(Conversation.OPEN, Conversation.TRANSFERRED))
                .orElseGet(() -> {
                    Conversation c = new Conversation();
                    c.setCustomerId(customer.getId());
                    c.setStatus(Conversation.OPEN);
                    return conversations.save(c);
                }).getId();
    }

    /** Mensaje del cliente. Devuelve lo que hay que difundir: su mensaje y, si aplica, la respuesta del bot. */
    @Transactional
    public List<ChatMessageDto> sendFromCustomer(String email, Long conversationId, String content) {
        String text = validate(content);
        AppUser user = user(email);
        Conversation conv = conversation(conversationId);
        requireCustomerOwner(user, conv);
        requireNotClosed(conv);

        List<ChatMessageDto> out = new ArrayList<>();
        out.add(ChatMessageDto.from(save(conv.getId(), ChatMessage.CUSTOMER, user.getId(), text, Map.of())));

        // Si ya lo atiende un vendedor, el bot no interviene
        if (Conversation.OPEN.equals(conv.getStatus())) {
            BotReply reply = bot.reply(conv.getId(), text);
            out.add(ChatMessageDto.from(save(conv.getId(), ChatMessage.BOT, null, reply.text(), reply.metadata())));
            if (reply.handoff()) {
                conv.setStatus(Conversation.TRANSFERRED);
                conversations.save(conv);
            }
        }
        return out;
    }

    /** Mensaje de un vendedor (o admin). Si la conversación no tiene dueño, la toma. */
    @Transactional
    public ChatMessageDto sendFromSeller(String email, Long conversationId, String content) {
        String text = validate(content);
        AppUser user = user(email);
        requireStaff(user);
        Conversation conv = conversation(conversationId);
        requireNotClosed(conv);

        // El vendedor puede entrar en cualquier momento: al escribir toma la conversación y el bot se calla
        if (conv.getAssignedUserId() == null) {
            conv.setAssignedUserId(user.getId());
            conv.setStatus(Conversation.TRANSFERRED);
            conversations.save(conv);
        } else if (!conv.getAssignedUserId().equals(user.getId())) {
            throw new IllegalArgumentException("Esta conversación ya la atiende otro vendedor.");
        }
        return ChatMessageDto.from(save(conv.getId(), ChatMessage.SELLER, user.getId(), text, Map.of()));
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> history(String email, Long conversationId) {
        requireAccess(email, conversationId);
        return messages.findByConversationIdOrderByIdAsc(conversationId).stream()
                .map(ChatMessageDto::from).toList();
    }

    /** El vendedor devuelve la conversación al bot. Devuelve el aviso que se muestra al cliente. */
    @Transactional
    public ChatMessageDto releaseToBot(String email, Long conversationId) {
        AppUser user = user(email);
        requireStaff(user);
        Conversation conv = conversation(conversationId);
        requireNotClosed(conv);
        if (conv.getAssignedUserId() != null && !conv.getAssignedUserId().equals(user.getId())
                && !"admin".equals(user.getRole())) {
            throw new IllegalArgumentException("Esta conversación la atiende otro vendedor.");
        }
        conv.setAssignedUserId(null);
        conv.setStatus(Conversation.OPEN);
        conversations.save(conv);
        return ChatMessageDto.from(save(conv.getId(), ChatMessage.BOT, null,
                "El vendedor terminó su atención. Vuelvo a ayudarte yo; si lo necesitas, escribe \"vendedor\".",
                Map.of("action", "released_to_bot")));
    }

    /** Conversaciones abiertas con el bot, esperando vendedor o ya mías. */
    @Transactional(readOnly = true)
    public List<InboxItem> inbox(String email) {
        AppUser user = user(email);
        requireStaff(user);
        return conversations.findByStatusInOrderByIdAsc(List.of(Conversation.OPEN, Conversation.TRANSFERRED)).stream()
                .filter(c -> c.getAssignedUserId() == null || c.getAssignedUserId().equals(user.getId()))
                .map(c -> new InboxItem(c.getId(),
                        c.getCustomerId() == null ? "Visitante"
                                : customers.findById(c.getCustomerId()).map(Customer::getName).orElse("Cliente"),
                        c.getStatus(), c.getAssignedUserId() != null))
                .toList();
    }

    /** Usado también para autorizar la suscripción al canal WebSocket. */
    @Transactional(readOnly = true)
    public void requireAccess(String email, Long conversationId) {
        AppUser user = user(email);
        Conversation conv = conversation(conversationId);
        if (isStaff(user)) {
            return;
        }
        requireCustomerOwner(user, conv);
    }

    // ---------- ayudas internas ----------

    private ChatMessage save(Long conversationId, String role, Long senderUserId, String content, Map<String, Object> metadata) {
        ChatMessage m = new ChatMessage();
        m.setConversationId(conversationId);
        m.setRole(role);
        m.setSenderUserId(senderUserId);
        m.setContent(content);
        m.setMetadata(new java.util.HashMap<>(metadata));
        return messages.save(m);
    }

    private String validate(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío.");
        }
        String text = content.trim();
        if (text.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("El mensaje supera los " + MAX_LENGTH + " caracteres.");
        }
        return text;
    }

    private AppUser user(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    private Conversation conversation(Long id) {
        return conversations.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("La conversación no existe."));
    }

    private boolean isStaff(AppUser u) {
        return "admin".equals(u.getRole()) || "seller".equals(u.getRole());
    }

    private void requireStaff(AppUser u) {
        if (!isStaff(u)) {
            throw new IllegalArgumentException("No tienes permiso para esta acción.");
        }
    }

    private void requireCustomerOwner(AppUser u, Conversation conv) {
        Long customerId = customers.findByUserId(u.getId()).map(Customer::getId).orElse(null);
        if (customerId == null || !customerId.equals(conv.getCustomerId())) {
            throw new IllegalArgumentException("Esta conversación no te pertenece.");
        }
    }

    private void requireNotClosed(Conversation conv) {
        if (Conversation.CLOSED.equals(conv.getStatus())) {
            throw new IllegalArgumentException("La conversación está cerrada.");
        }
    }
}
