package org.chdtu.listener;

import org.chdtu.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class WebSocketEventListener {

    @Autowired
    private GameService gameService;

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());

        // Дістаємо дані, які ми поклали в сесію при підключенні
        String username = (String) headerAccessor.getSessionAttributes().get("username");
        String gameId = (String) headerAccessor.getSessionAttributes().get("gameId");

        if (username != null && gameId != null) {
            // Викликаємо метод обробки технічної поразки
            gameService.processTechnicalLoss(gameId, username);
        }
    }
}