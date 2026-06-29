package com.bakery.bot.handler;

import com.bakery.bot.dto.UserSession;
import com.bakery.bot.dto.UserSession.State;
import com.bakery.bot.entity.Bread;
import com.bakery.bot.entity.Order;
import com.bakery.bot.entity.OrderStatus;
import com.bakery.bot.entity.User;
import com.bakery.bot.service.*;
import com.bakery.bot.util.Keyboards;
import com.bakery.bot.util.Messages;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminHandler {

    private final BreadService   breadService;
    private final OrderService   orderService;
    private final SessionService sessions;
    private final MessageSender  sender;

    public void onStart(Long chatId) {
        sessions.reset(chatId);
        showAdminMenu(chatId);
    }

    public void handle(Message msg, User admin) {
        Long chatId = msg.getChatId();
        UserSession session = sessions.get(chatId);

        if (msg.hasPhoto()) {
            if (session.getState() == State.ADMIN_ADD_PHOTO) {
                onBreadPhoto(chatId, msg, session);
                return;
            }
            if (session.getState() == State.ADMIN_EDIT_PHOTO) {
                onEditPhoto(chatId, msg, session);
                return;
            }
        }

        if (!msg.hasText()) return;
        String text = msg.getText().trim();

        switch (session.getState()) {
            case ADMIN_ADD_NAME      -> onAddName(chatId, text, session);
            case ADMIN_ADD_DESC      -> onAddDesc(chatId, text, session);
            case ADMIN_ADD_PRICE     -> onAddPrice(chatId, text, session);
            case ADMIN_ADD_PHOTO     -> onAddPhotoText(chatId, text, session);

            case ADMIN_UPDATE_SELECT     -> onUpdateSelect(chatId, text, session);
            case ADMIN_EDIT_CHOOSE_FIELD -> onEditChooseField(chatId, text, session);
            case ADMIN_EDIT_NAME         -> onEditName(chatId, text, session);
            case ADMIN_EDIT_PRICE        -> onEditPrice(chatId, text, session);
            case ADMIN_EDIT_DESCRIPTION  -> onEditDescription(chatId, text, session);
            case ADMIN_EDIT_PHOTO        -> onEditPhoto(chatId, msg, session);

            case ADMIN_DELETE_SELECT -> onDeleteSelect(chatId, text, session);

            default -> onAdminMenu(chatId, text, session);
        }
    }

    public void onCallback(CallbackQuery cb) {
        String data   = cb.getData();
        Long adminId  = cb.getFrom().getId();

        if (data.startsWith("ACCEPT:")) {
            processDecision(adminId, Integer.parseInt(data.split(":")[1]), OrderStatus.ACCEPTED);
        } else if (data.startsWith("CANCEL:")) {
            processDecision(adminId, Integer.parseInt(data.split(":")[1]), OrderStatus.CANCELLED);
        }
    }

    private void processDecision(Long adminId, int orderNum, OrderStatus status) {
        Optional<Order> opt = orderService.updateStatus(orderNum, status);
        if (opt.isEmpty()) {
            sender.send(adminId, "Buyurtma topilmadi: #" + orderNum);
            return;
        }
        Order order = opt.get();

        String adminMsg = status == OrderStatus.ACCEPTED
                ? "✅ Buyurtma *#" + orderNum + "* tasdiqlandi."
                : "❌ Buyurtma *#" + orderNum + "* bekor qilindi.";
        sender.send(adminId, adminMsg);

        Long clientId = order.getUser().getTelegramId();
        if (!clientId.equals(adminId)) {
            sender.send(clientId, Messages.orderStatusChanged(orderNum, status.name()));
        }
    }

    private void onAdminMenu(Long chatId, String text, UserSession session) {
        switch (text) {
            case "/start"                  -> showAdminMenu(chatId);
            case "📋 Yangi buyurtmalar"    -> showPending(chatId);
            case "📊 Statistika"           -> showStats(chatId);
            case "🍞 Nonlarni boshqarish"  -> showBreadMenu(chatId, session);
            case "➕ Non qo'shish"         -> startAddBread(chatId, session);
            case "🍞 Non ma'lumotlarini o'zgartirish" -> startUpdateBread(chatId, session);
            case "🗑 O'chirish"            -> startDeleteBread(chatId, session);
            case "⬅ Orqaga", "⬅️ Orqaga"   -> showAdminMenu(chatId);
            default                        -> showAdminMenu(chatId);
        }
    }

    private void showAdminMenu(Long chatId) {
        sessions.setState(chatId, State.ADMIN_MENU);
        sender.send(chatId, "🔑 *Admin Panel*\nNima qilmoqchisiz?", Keyboards.adminMain());
    }

    private void showPending(Long chatId) {
        List<Order> pending = orderService.findPending();
        if (pending.isEmpty()) {
            sender.send(chatId, "📋 Hozircha yangi buyurtma yo'q.");
            return;
        }
        for (Order order : pending) {
            sender.sendToAdmin(
                    Messages.adminOrderNotification(order),
                    Keyboards.orderActions(order.getOrderNumber()));
            if (order.getLatitude() != null) {
                sender.sendLocationToAdmin(order.getLatitude(), order.getLongitude());
            }
        }
    }

    private void showStats(Long chatId) {
        sender.send(chatId, Messages.statistics(orderService.todayStats()));
    }

    private void showBreadMenu(Long chatId, UserSession session) {
        sessions.setState(chatId, State.ADMIN_MENU);
        sender.send(chatId, "🍞 *Nonlarni boshqarish:*", Keyboards.breadManage());
    }

    private void startAddBread(Long chatId, UserSession session) {
        session.setState(State.ADMIN_ADD_NAME);
        sender.send(chatId, "📝 Non *nomini* kiriting:", Keyboards.back());
    }

    private void onAddName(Long chatId, String text, UserSession session) {
        if (back(chatId, text, session)) return;
        session.setPendingName(text);
        session.setState(State.ADMIN_ADD_DESC);
        sender.send(chatId, "📄 *Tavsif* kiriting:", Keyboards.back());
    }

    private void onAddDesc(Long chatId, String text, UserSession session) {
        if (back(chatId, text, session)) return;
        session.setPendingDescription(text);
        session.setState(State.ADMIN_ADD_PRICE);
        sender.send(chatId, "💰 *Narx* kiriting (masalan: 1500):", Keyboards.back());
    }

    private void onAddPrice(Long chatId, String text, UserSession session) {
        if (back(chatId, text, session)) return;
        try {
            new BigDecimal(text.trim());
            session.setPendingPrice(text.trim());
            session.setState(State.ADMIN_ADD_PHOTO);
            sender.send(chatId, "🖼 *Rasm* yuboring yoki /skip yozing (rasmsiz qo'shish):", Keyboards.back());
        } catch (NumberFormatException e) {
            sender.send(chatId, "⚠ Noto'g'ri narx. Masalan: *1500*");
        }
    }

    private void onBreadPhoto(Long chatId, Message msg, UserSession session) {
        String fileId = msg.getPhoto().stream()
                .max(Comparator.comparingInt(PhotoSize::getFileSize))
                .map(PhotoSize::getFileId)
                .orElse(null);
        saveBread(chatId, session, fileId);
    }

    private void onAddPhotoText(Long chatId, String text, UserSession session) {
        if (backToState(chatId, text, session, State.ADMIN_ADD_PRICE, "💰 *Narx* kiriting:")) return;

        if ("/skip".equals(text)) {
            saveBread(chatId, session, null);
        } else {
            sender.send(chatId, "Rasm yuboring yoki /skip yozing.");
        }
    }

    private void saveBread(Long chatId, UserSession session, String photoFileId) {
        try {
            Bread b = breadService.add(
                    session.getPendingName(),
                    session.getPendingDescription(),
                    new BigDecimal(session.getPendingPrice()),
                    photoFileId);
            sender.send(chatId,
                    "✅ *" + b.getName() + "* qo'shildi!\n"
                            + "💰 Narx: " + b.getPrice() + " so'm\n"
                            + (photoFileId != null ? "📷 Rasm saqlandi." : "📷 Rasmsiz."),
                    Keyboards.breadManage());
            session.setState(State.ADMIN_MENU);
        } catch (Exception e) {
            sender.send(chatId, "⚠ Xato: " + e.getMessage());
        }
    }

    private void startUpdateBread(Long chatId, UserSession session) {
        List<Bread> breads = breadService.findAll();
        if (breads.isEmpty()) { sender.send(chatId, "Non yo'q."); return; }
        session.setState(State.ADMIN_UPDATE_SELECT);
        sender.send(chatId, "Tahrirlamoqchi bo'lgan noningizni tanlang:", Keyboards.breadListAdmin(breads));
    }

    private void onUpdateSelect(Long chatId, String text, UserSession session) {
        if (back(chatId, text, session)) return;

        String name = text.contains("—") ? text.split("—")[0].trim() : text.trim();

        breadService.findByName(name).ifPresentOrElse(bread -> {
            session.setUpdatingBreadId(bread.getId());
            session.setUpdatingBreadName(bread.getName());
            session.setState(State.ADMIN_EDIT_CHOOSE_FIELD);

            String caption = String.format(
                    "🔍 *Tahrirlash uchun tanlandi:*\n\n" +
                            "🏷 *Nomi:* %s\n" +
                            "💰 *Narxi:* %s so'm\n" +
                            "📝 *Tavsifi:* %s",
                    bread.getName(),
                    bread.getPrice(),
                    bread.getDescription()
            );

            if (bread.getPhotoFileId() != null && !bread.getPhotoFileId().isEmpty()) {
                sender.sendPhoto(chatId, bread.getPhotoFileId(), caption, Keyboards.editBreadOptions());
            } else {
                sender.send(chatId, caption + "\n\n🖼 _Rasm biriktirilmagan._", Keyboards.editBreadOptions());
            }
        }, () -> sender.send(chatId, "❌ Non topilmadi."));
    }

    public void onEditChooseField(Long chatId, String text, UserSession session) {
        if ("⬅️ Orqaga".equals(text) || "⬅ Orqaga".equals(text)) {
            startUpdateBread(chatId, session);
            return;
        }

        switch (text) {
            case "🏷 Ismini o'zgartirish" -> {
                session.setState(State.ADMIN_EDIT_NAME);
                sender.send(chatId, "Yangi *ism* kiriting:", Keyboards.back());
            }
            case "💰 Narxini o'zgartirish" -> {
                session.setState(State.ADMIN_EDIT_PRICE);
                sender.send(chatId, "Yangi *narx* kiriting:", Keyboards.back());
            }
            case "🖼 Rasmini o'zgartirish" -> {
                session.setState(State.ADMIN_EDIT_PHOTO);
                sender.send(chatId, "Yangi *rasm* yuboring:", Keyboards.back());
            }
            case "📝 Tavsifini o'zgartirish" -> {
                session.setState(State.ADMIN_EDIT_DESCRIPTION);
                sender.send(chatId, "Yangi *tavsif* yozing:", Keyboards.back());
            }
            default -> sender.send(chatId, "Iltimos, tugmalardan foydalaning.");
        }
    }

    private void onEditName(Long chatId, String text, UserSession session) {
        if (backToEditMenu(chatId, text, session)) return;
        breadService.updateName(session.getUpdatingBreadId(), text.trim());
        finishEdit(chatId, "Nomi", session);
    }

    private void onEditPrice(Long chatId, String text, UserSession session) {
        if (backToEditMenu(chatId, text, session)) return;
        try {
            BigDecimal price = new BigDecimal(text.trim());
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                sender.send(chatId, "⚠️ Narx musbat son bo'lishi kerak!");
                return;
            }
            breadService.updatePrice(session.getUpdatingBreadId(), price);
            finishEdit(chatId, "Narxi", session);
        } catch (NumberFormatException e) {
            sender.send(chatId, "⚠️ Narxni sonda kiriting!");
        }
    }

    private void onEditDescription(Long chatId, String text, UserSession session) {
        if (backToEditMenu(chatId, text, session)) return;
        breadService.updateDescription(session.getUpdatingBreadId(), text.trim());
        finishEdit(chatId, "Tavsifi", session);
    }

    private void onEditPhoto(Long chatId, Message msg, UserSession session) {
        if (msg.hasText() && backToEditMenu(chatId, msg.getText(), session)) return;

        if (msg.hasPhoto()) {
            String fileId = msg.getPhoto().stream()
                    .max(Comparator.comparingInt(PhotoSize::getFileSize))
                    .map(PhotoSize::getFileId)
                    .orElse(null);

            breadService.updatePhoto(session.getUpdatingBreadId(), fileId);
            finishEdit(chatId, "Rasmi", session);
        } else {
            sender.send(chatId, "⚠️ Iltimos, rasm yuboring yoki '⬅️ Orqaga' tugmasini bosing.");
        }
    }

    private void finishEdit(Long chatId, String fieldName, UserSession session) {
        sender.send(chatId, "✅ " + fieldName + " muvaffaqiyatli o'zgartirildi!", Keyboards.breadManage());
        session.setState(State.ADMIN_MENU);
    }

    private boolean backToEditMenu(Long chatId, String text, UserSession session) {
        if ("⬅️ Orqaga".equals(text) || "⬅ Orqaga".equals(text)) {
            sender.send(chatId, "Amal bekor qilindi. Nimani o'zgartiramiz?", Keyboards.editBreadOptions());
            session.setState(State.ADMIN_EDIT_CHOOSE_FIELD);
            return true;
        }
        return false;
    }

    private void startDeleteBread(Long chatId, UserSession session) {
        List<Bread> breads = breadService.findAll();
        if (breads.isEmpty()) { sender.send(chatId, "Non yo'q."); return; }
        session.setState(State.ADMIN_DELETE_SELECT);
        sender.send(chatId, "O'chirmoqchi bo'lgan noni tanlang:", Keyboards.breadListAdmin(breads));
    }

    private void onDeleteSelect(Long chatId, String text, UserSession session) {
        if (back(chatId, text, session)) return;
        String name = text.split("—")[0].trim();
        breadService.findByName(name).ifPresentOrElse(bread -> {
            breadService.delete(bread.getId());
            sender.send(chatId, "🗑 *" + name + "* o'chirildi.", Keyboards.breadManage());
            session.setState(State.ADMIN_MENU);
        }, () -> sender.send(chatId, "Non topilmadi."));
    }

    private boolean back(Long chatId, String text, UserSession session) {
        if ("⬅ Orqaga".equals(text) || "⬅️ Orqaga".equals(text)) {
            showBreadMenu(chatId, session);
            return true;
        }
        return false;
    }

    private boolean backToState(Long chatId, String text, UserSession session, State targetState, String msg) {
        if ("⬅ Orqaga".equals(text) || "⬅️ Orqaga".equals(text)) {
            session.setState(targetState);
            sender.send(chatId, msg, Keyboards.back());
            return true;
        }
        return false;
    }
}