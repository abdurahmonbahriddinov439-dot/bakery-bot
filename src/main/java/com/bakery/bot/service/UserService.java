package com.bakery.bot.service;

import com.bakery.bot.entity.Role;
import com.bakery.bot.entity.User;
import com.bakery.bot.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.objects.Message;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repo;

    @Value("${telegram.admin.chat-id}")
    private Long adminChatId;

    @Transactional
    public User getOrCreate(Message msg) {
        long tgId = msg.getChatId();
        return repo.findByTelegramId(tgId).orElseGet(() -> {
            org.telegram.telegrambots.meta.api.objects.User from = msg.getFrom();
            String firstName = from.getFirstName() != null ? from.getFirstName() : "";
            String lastName  = from.getLastName()  != null ? " " + from.getLastName() : "";
            User user = User.builder()
                    .telegramId(tgId)
                    .fullName((firstName + lastName).trim())
                    .username(from.getUserName())
                    .role(tgId == adminChatId ? Role.ADMIN : Role.CLIENT)
                    .build();
            return repo.save(user);
        });
    }

    @Transactional
    public User saveContact(Long tgId, String phone, Double lat, Double lon) {
        User user = repo.findByTelegramId(tgId)
                .orElseThrow(() -> new IllegalStateException("User not found: " + tgId));
        user.setPhone(phone);
        user.setLatitude(lat);
        user.setLongitude(lon);
        return repo.save(user);
    }

    public Optional<User> findByTelegramId(Long tgId) {
        return repo.findByTelegramId(tgId);
    }

    public boolean isAdmin(Long tgId) {
        return tgId.equals(adminChatId);
    }
}
