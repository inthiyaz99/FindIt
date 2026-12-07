package com.findit.findit.config;

import com.findit.findit.security.CustomUserDetailsService;
import com.findit.findit.security.JwtService;
import com.findit.findit.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.security.Principal;
import java.util.Arrays;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final String[] allowedOrigins;

    public WebSocketConfig(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            @Value("${findit.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String allowedOriginsRaw) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.allowedOrigins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .map(s -> s.replaceAll("^[\"']+|[\"']+$", ""))
                .map(s -> s.replaceAll("/+$", ""))
                .filter(s -> !s.isEmpty() && !"*".equals(s))
                .toList()
                .toArray(String[]::new);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(allowedOrigins);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String authHeader = accessor.getFirstNativeHeader("Authorization");
                    if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                        throw new AccessDeniedException("Missing Bearer token for WebSocket connection.");
                    }
                    String token = authHeader.substring(7).trim();
                    if (!jwtService.isTokenValid(token)) {
                        throw new AccessDeniedException("Invalid JWT token for WebSocket connection.");
                    }
                    Long userId = jwtService.extractUserId(token);
                    UserPrincipal principal = userDetailsService.loadUserById(userId);
                    if (!principal.isEnabled()) {
                        throw new AccessDeniedException("User account is suspended.");
                    }
                    final String principalName = String.valueOf(principal.getId());
                    accessor.setUser((Principal) () -> principalName);
                }
                return message;
            }
        });
    }
}
