package com.hardwarestore.pos.web;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import com.hardwarestore.pos.chat.entity.Conversation;
import com.hardwarestore.pos.chat.repository.ConversationRepository;
import com.hardwarestore.pos.entity.AppUser;
import com.hardwarestore.pos.repository.AppUserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Agrega a TODAS las pantallas (HTML) los datos que necesita el layout:
 * nombre y rol de quien inició sesión, si es personal/administrador y cuántos chats esperan atención.
 * No se ejecuta en respuestas JSON ni en redirecciones.
 */
@Component
public class UiModelInterceptor implements HandlerInterceptor {

    private static final Map<String, String> UNIT_SHORT =
            Map.of("piece", "pza", "meter", "m", "kg", "kg", "liter", "L");

    private final AppUserRepository users;
    private final ConversationRepository conversations;

    public UiModelInterceptor(AppUserRepository users, ConversationRepository conversations) {
        this.users = users;
        this.conversations = conversations;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView mav) {
        if (mav == null || !mav.hasView()) {
            return;
        }
        String view = mav.getViewName();
        if (view == null || view.startsWith("redirect:") || view.startsWith("forward:")) {
            return;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
            return;
        }

        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean admin = roles.contains("ROLE_ADMIN");
        boolean seller = roles.contains("ROLE_SELLER");
        boolean staff = admin || seller;

        AppUser user = users.findByEmailIgnoreCase(auth.getName()).orElse(null);

        mav.addObject("currentName", user == null ? auth.getName() : user.getName());
        mav.addObject("currentRole", admin ? "Administrador" : seller ? "Vendedor" : "Cliente");
        mav.addObject("isAdmin", admin);
        mav.addObject("isStaff", staff);
        mav.addObject("unitShort", UNIT_SHORT);
        if (staff && user != null) {
            mav.addObject("pendingChats", conversations.countVisible(
                    user.getId(), List.of(Conversation.OPEN, Conversation.TRANSFERRED)));
        }
    }
}
