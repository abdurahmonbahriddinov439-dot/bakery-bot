package com.bakery.bot.bot;

import com.bakery.bot.config.BotConfig;
import com.bakery.bot.handler.UpdateRouter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.objects.Update;

@Slf4j
@Component
public class BakeryBot extends TelegramLongPollingBot {

    private final BotConfig    config;
    private final UpdateRouter router;

    public BakeryBot(BotConfig config, @Lazy UpdateRouter router) {
        this.config = config;
        this.router = router;
    }

    @Override
    public String getBotUsername() {
        return config.getUsername();
    }

    @Override
    public String getBotToken() {
        return config.getToken();
    }

    @Override
    public void onUpdateReceived(Update update) {
        router.route(update);
    }
}
