package com.bakery.bot.service;

import com.bakery.bot.dto.UserSession;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionService {

    private final ConcurrentHashMap<Long, UserSession> sessions = new ConcurrentHashMap<>();

    public UserSession get(Long chatId) {
        return sessions.computeIfAbsent(chatId, id -> new UserSession());
    }

    public void reset(Long chatId) {
        sessions.put(chatId, new UserSession());
    }

    public void setState(Long chatId, UserSession.State state) {
        get(chatId).setState(state);
    }
}
