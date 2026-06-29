package com.bakery.bot.util;

import com.bakery.bot.entity.Bread;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.util.ArrayList;
import java.util.List;

public class Keyboards {

    private Keyboards() {}

    public static ReplyKeyboardMarkup clientMain() {
        return reply(
                row("🍞 Buyurtma berish", "📦 Buyurtmalarim"),
                row("⭐ Tez buyurtma",    "📞 Aloqa")
        );
    }

    public static ReplyKeyboardMarkup breadList(List<Bread> breads) {
        List<KeyboardRow> rows = new ArrayList<>();
        for (Bread b : breads) {
            rows.add(row(b.getName()));
        }
        rows.add(row("⬅ Orqaga"));
        return reply(rows);
    }

    public static ReplyKeyboardMarkup editBreadOptions() {
        return reply(List.of(
                row("🏷 Ismini o'zgartirish", "💰 Narxini o'zgartirish"),
                row("🖼 Rasmini o'zgartirish", "📝 Tavsifini o'zgartirish"),
                row("⬅️ Orqaga")
        ));
    }

    public static ReplyKeyboardMarkup cart() {
        return reply(
                row("➕ Qo'shish", "✏ Tahrirlash"),
                row("✅ Tasdiqlash", "❌ Bekor qilish")
        );
    }

    public static ReplyKeyboardMarkup sharePhone() {
        KeyboardButton btn = KeyboardButton.builder()
                .text("📱 Raqamni ulashish")
                .requestContact(true)
                .build();
        KeyboardRow row = new KeyboardRow();
        row.add(btn);
        return ReplyKeyboardMarkup.builder()
                .keyboard(List.of(row))
                .resizeKeyboard(true)
                .oneTimeKeyboard(true)
                .build();
    }

    public static ReplyKeyboardMarkup shareLocation() {
        KeyboardButton btn = KeyboardButton.builder()
                .text("📍 Joylashuvni ulashish")
                .requestLocation(true)
                .build();
        KeyboardRow row = new KeyboardRow();
        row.add(btn);
        return ReplyKeyboardMarkup.builder()
                .keyboard(List.of(row))
                .resizeKeyboard(true)
                .oneTimeKeyboard(true)
                .build();
    }

    public static ReplyKeyboardMarkup adminMain() {
        return reply(
                row("📋 Yangi buyurtmalar", "📊 Statistika"),
                row("🍞 Nonlarni boshqarish")
        );
    }

    public static ReplyKeyboardMarkup breadManage() {
        return reply(
                row("➕ Non qo'shish", "🍞 Non ma'lumotlarini o'zgartirish"),
                row("🗑 O'chirish",    "⬅ Orqaga")
        );
    }

    public static ReplyKeyboardMarkup breadListAdmin(List<Bread> breads) {
        List<KeyboardRow> rows = new ArrayList<>();
        for (Bread b : breads) {
            rows.add(row(b.getName() + " — " + b.getPrice() + " so'm"));
        }
        rows.add(row("⬅ Orqaga"));
        return reply(rows);
    }

    public static InlineKeyboardMarkup orderActions(Integer orderNum) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(List.of(
                        InlineKeyboardButton.builder()
                                .text("✅ Qabul qilish")
                                .callbackData("ACCEPT:" + orderNum)
                                .build(),
                        InlineKeyboardButton.builder()
                                .text("❌ Bekor qilish")
                                .callbackData("CANCEL:" + orderNum)
                                .build()
                ))
                .build();
    }

    public static ReplyKeyboardMarkup back() {
        return reply(row("⬅ Orqaga"));
    }

    private static ReplyKeyboardMarkup reply(KeyboardRow... rows) {
        return ReplyKeyboardMarkup.builder()
                .keyboard(List.of(rows))
                .resizeKeyboard(true)
                .build();
    }

    private static ReplyKeyboardMarkup reply(List<KeyboardRow> rows) {
        return ReplyKeyboardMarkup.builder()
                .keyboard(rows)
                .resizeKeyboard(true)
                .build();
    }

    private static KeyboardRow row(String... labels) {
        KeyboardRow r = new KeyboardRow();
        for (String l : labels) r.add(new KeyboardButton(l));
        return r;
    }
}
