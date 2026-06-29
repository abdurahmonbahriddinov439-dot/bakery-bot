package com.bakery.bot.handler;

import com.bakery.bot.entity.User;
import com.bakery.bot.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;

@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateRouter {

    private final UserService   userService;
    private final ClientHandler clientHandler;
    private final AdminHandler  adminHandler;

    public void route(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                routeCallback(update.getCallbackQuery());
                return;
            }
            if (update.hasMessage()) {
                routeMessage(update.getMessage());
            }
        } catch (Exception e) {
        }
    }

    private void routeMessage(Message msg) {
        if (msg == null || msg.getFrom() == null) return;

        Long chatId = msg.getChatId();
        boolean isAdmin = userService.isAdmin(chatId);

        if (msg.hasText() && "/start".equals(msg.getText().trim())) {
            if (isAdmin) adminHandler.onStart(chatId);
            else         clientHandler.onStart(msg);
            return;
        }

        User user = userService.getOrCreate(msg);

        if (isAdmin) {
            adminHandler.handle(msg, user);
        } else {
            clientHandler.handle(msg, user);
        }
    }


    private void routeCallback(CallbackQuery cb) {
        if (cb == null) return;
        Long chatId = cb.getFrom().getId();
        if (userService.isAdmin(chatId)) {
            adminHandler.onCallback(cb);
        }
    }
}
