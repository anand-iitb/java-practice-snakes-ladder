package com.example.demo.api;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

 
@Component
public class GameSessionManager {
    private final Map<String, GameSession> sessions = new ConcurrentHashMap<>();

    public GameSession createSession(GameSession session) {
        sessions.put(session.getId(), session);
        return session;
    }

    public GameSession getSession(String id) {
        return sessions.get(id);
    }

    public void removeSession(String id) {
        sessions.remove(id);
    }

    public int getActiveSessionCount() {
        return sessions.size();
    }
}
