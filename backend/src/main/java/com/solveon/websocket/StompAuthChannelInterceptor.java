package com.solveon.websocket;

import com.solveon.repository.ProblemRepository;
import com.solveon.security.CustomUserDetailsService;
import com.solveon.security.JwtService;
import com.solveon.security.UserPrincipal;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern PROBLEM_TOPIC_PATTERN = Pattern.compile("^/topic/problems/(\\d+).*$");

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final ProblemRepository problemRepository;

    public StompAuthChannelInterceptor(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            ProblemRepository problemRepository) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.problemRepository = problemRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                throw new MessagingException("Missing or invalid WebSocket Authorization header");
            }
            String token = authHeader.substring(7).trim();
            if (!jwtService.isTokenValid(token)) {
                throw new MessagingException("Invalid or expired JWT token");
            }
            String username = jwtService.extractUsername(token);
            UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(username);
            if (!principal.isEnabled() || !principal.isAccountNonLocked()) {
                throw new MessagingException("Account is suspended or inactive");
            }
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            accessor.setUser(auth);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand()) || StompCommand.SEND.equals(accessor.getCommand())) {
            if (accessor.getUser() == null) {
                throw new MessagingException("Authenticated WebSocket session required");
            }
            String destination = accessor.getDestination();
            if (destination != null) {
                Matcher matcher = PROBLEM_TOPIC_PATTERN.matcher(destination);
                if (matcher.matches()) {
                    Long problemId = Long.parseLong(matcher.group(1));
                    if (!problemRepository.existsById(problemId)) {
                        throw new MessagingException("Discussion room not found for problem " + problemId);
                    }
                }
            }
        }

        return message;
    }
}
