package com.bakery.bot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendLocation;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;


@Slf4j
@Service
@RequiredArgsConstructor
public class MessageSender {

    private final AbsSender bot;

    @Value("${telegram.admin.chat-id}")
    private Long adminChatId;

    public void send(Long chatId, String text) {
        sendText(chatId, text, null, null);
    }

    public void send(Long chatId, String text, ReplyKeyboard keyboard) {
        sendText(chatId, text, keyboard, null);
    }

    public void send(Long chatId, String text, InlineKeyboardMarkup inline) {
        sendText(chatId, text, null, inline);
    }

    public void sendToAdmin(String text, InlineKeyboardMarkup inline) {
        sendText(adminChatId, text, null, inline);
    }

    public void sendToAdmin(String text) {
        sendText(adminChatId, text, null, null);
    }

    public void sendLocationToAdmin(Double lat, Double lon) {
        try {
            bot.execute(SendLocation.builder()
                    .chatId(adminChatId.toString())
                    .latitude(lat)
                    .longitude(lon)
                    .build());
        } catch (TelegramApiException e) {
        }
    }

    public void sendPhoto(Long chatId, String fileId, String caption, ReplyKeyboard keyboard) {
        try {
            SendPhoto.SendPhotoBuilder b = SendPhoto.builder()
                    .chatId(chatId.toString())
                    .photo(new InputFile(fileId))
                    .caption(caption)
                    .parseMode("Markdown");
            if (keyboard != null) b.replyMarkup(keyboard);
            bot.execute(b.build());
        } catch (TelegramApiException e) {
        }
    }



    private void sendText(Long chatId, String text,
                          ReplyKeyboard reply, InlineKeyboardMarkup inline) {
        try {
            SendMessage.SendMessageBuilder b = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(text)
                    .parseMode("HTML");

            if (reply != null) {
                b.replyMarkup(reply);
            } else if (inline != null) {
                b.replyMarkup(inline);
            }

            bot.execute(b.build());
        } catch (TelegramApiException e) {

        }
    }
}
