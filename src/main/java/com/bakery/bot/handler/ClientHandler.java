package com.bakery.bot.handler;

import com.bakery.bot.dto.CartItemDto;
import com.bakery.bot.dto.UserSession;
import com.bakery.bot.dto.UserSession.State;
import com.bakery.bot.entity.Bread;
import com.bakery.bot.entity.Order;
import com.bakery.bot.entity.User;
import com.bakery.bot.service.*;
import com.bakery.bot.util.Keyboards;
import com.bakery.bot.util.Messages;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Contact;
import org.telegram.telegrambots.meta.api.objects.Location;
import org.telegram.telegrambots.meta.api.objects.Message;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClientHandler {

    private final UserService    userService;
    private final BreadService   breadService;
    private final OrderService   orderService;
    private final SessionService sessions;
    private final MessageSender  sender;

    public void onStart(Message msg) {
        User user = userService.getOrCreate(msg);
        sessions.reset(msg.getChatId());
        sender.send(msg.getChatId(), Messages.welcome(user.getFullName()),
                Keyboards.clientMain());
    }

    public void handle(Message msg, User user) {
        Long chatId = msg.getChatId();
        UserSession session = sessions.get(chatId);

        if (msg.hasContact()) {
            onContact(chatId, msg.getContact(), session, user);
            return;
        }
        if (msg.hasLocation()) {
            onLocation(chatId, msg.getLocation(), session, user);
            return;
        }
        if (!msg.hasText()) return;

        String text = msg.getText().trim();

        switch (session.getState()) {
            case MAIN_MENU        -> onMainMenu(chatId, text, session, user);
            case SELECTING_BREAD  -> onBreadSelect(chatId, text, session);
            case ENTERING_QUANTITY-> onQuantity(chatId, text, session);
            case VIEWING_CART     -> onCartAction(chatId, text, session, user);
            case EDITING_QUANTITY -> onEditQty(chatId, text, session);
            case WAITING_PHONE    -> onManualPhone(chatId, text, session, user);
            default               -> goMain(chatId, session);
        }
    }

    private void onMainMenu(Long chatId, String text,
                            UserSession session, User user) {
        switch (text) {
            case "🍞 Buyurtma berish" -> startOrder(chatId, session);
            case "📦 Buyurtmalarim"   -> showOrders(chatId, user);
            case "⭐ Tez buyurtma"    -> quickOrder(chatId, session, user);
            case "📞 Aloqa"           -> showContact(chatId);
            default -> sender.send(chatId,
                    "Iltimos tugmalardan foydalaning 👇",
                    Keyboards.clientMain());
        }
    }

    private void startOrder(Long chatId, UserSession session) {
        List<Bread> breads = breadService.findAll();
        if (breads.isEmpty()) {
            sender.send(chatId, "😔 Hozircha non mavjud emas.");
            return;
        }
        session.setState(State.SELECTING_BREAD);
        sender.send(chatId, "🍞 *Non turini tanlang:*", Keyboards.breadList(breads));
    }

    private void onBreadSelect(Long chatId, String text, UserSession session) {
        if ("⬅ Orqaga".equals(text)) {
            goMain(chatId, session);
            return;
        }
        Optional<Bread> opt = breadService.findByName(text);
        if (opt.isEmpty()) {
            sender.send(chatId, "Iltimos ro'yxatdan non tanlang 👇");
            return;
        }
        Bread bread = opt.get();
        session.setSelectedBreadId(bread.getId());
        session.setSelectedBreadName(bread.getName());
        session.setState(State.ENTERING_QUANTITY);

        String info = String.format("*%s*\n💰 Narx: %.0f so'm\n\n%s\n\n✏ Nechtadan kerak?",
                bread.getName(),
                bread.getPrice(),
                bread.getDescription() != null ? bread.getDescription() : "");

        if (bread.getPhotoFileId() != null) {
            sender.sendPhoto(chatId, bread.getPhotoFileId(), info, Keyboards.back());
        } else {
            sender.send(chatId, info, Keyboards.back());
        }
    }

    private void onQuantity(Long chatId, String text, UserSession session) {
        if ("⬅ Orqaga".equals(text)) {
            startOrder(chatId, session);
            return;
        }
        int qty = toInt(text);
        if (qty <= 0) {
            sender.send(chatId, "⚠ Musbat son kiriting. Masalan: *20*");
            return;
        }
        Bread bread = breadService.findById(session.getSelectedBreadId()).orElseThrow();
        List<CartItemDto> cart = session.getCart();

        cart.stream()
                .filter(i -> i.getBreadId().equals(bread.getId()))
                .findFirst()
                .ifPresentOrElse(
                        i -> i.setQuantity(i.getQuantity() + qty),
                        () -> cart.add(new CartItemDto(
                                bread.getId(), bread.getName(), bread.getPrice(), qty)));

        session.setState(State.VIEWING_CART);
        showCart(chatId, session);
    }

    private void showCart(Long chatId, UserSession session) {
        sender.send(chatId, Messages.cartSummary(session.getCart()), Keyboards.cart());
    }

    private void onCartAction(Long chatId, String text,
                              UserSession session, User user) {
        switch (text) {
            case "➕ Qo'shish"    -> startOrder(chatId, session);
            case "✏ Tahrirlash"   -> startEdit(chatId, session);
            case "✅ Tasdiqlash"  -> startCheckout(chatId, session, user);
            case "❌ Bekor qilish" -> {
                session.resetCart();
                goMain(chatId, session);
                sender.send(chatId, "Buyurtma bekor qilindi ❌", Keyboards.clientMain());
            }
            default -> showCart(chatId, session);
        }
    }

    private void startEdit(Long chatId, UserSession session) {
        List<CartItemDto> cart = session.getCart();
        StringBuilder sb = new StringBuilder("✏ *Tahrirlash*\n\n");
        sb.append("Raqam va yangi miqdor yozing. Masalan: `2 15`\n\n");
        for (int i = 0; i < cart.size(); i++) {
            sb.append(String.format("%d. %s — %d ta%n",
                    i + 1, cart.get(i).getBreadName(), cart.get(i).getQuantity()));
        }
        session.setState(State.EDITING_QUANTITY);
        sender.send(chatId, sb.toString(), Keyboards.back());
    }

    private void onEditQty(Long chatId, String text, UserSession session) {
        if ("⬅ Orqaga".equals(text)) {
            session.setState(State.VIEWING_CART);
            showCart(chatId, session);
            return;
        }
        String[] parts = text.trim().split("\\s+");
        if (parts.length != 2) {
            sender.send(chatId, "⚠ Format: `<raqam> <miqdor>` — masalan `2 15`");
            return;
        }
        int idx = toInt(parts[0]) - 1;
        int qty = toInt(parts[1]);
        List<CartItemDto> cart = session.getCart();
        if (idx < 0 || idx >= cart.size() || qty <= 0) {
            sender.send(chatId, "⚠ Noto'g'ri kiritish. Qaytadan urinib ko'ring.");
            return;
        }
        cart.get(idx).setQuantity(qty);
        session.setState(State.VIEWING_CART);
        showCart(chatId, session);
    }

    private void startCheckout(Long chatId, UserSession session, User user) {
        if (user.hasContactInfo()) {
            placeOrder(chatId, session, user, user.getPhone(),
                    user.getLatitude(), user.getLongitude());
        } else {
            session.setState(State.WAITING_PHONE);
            sender.send(chatId,
                    "📱 Telefon raqamingizni ulashing yoki qo'lda kiriting:",
                    Keyboards.sharePhone());
        }
    }

    private void onManualPhone(Long chatId, String text,
                               UserSession session, User user) {
        if (text.matches("\\+?[0-9]{9,15}")) {
            session.setPendingPrice(text);
            session.setState(State.WAITING_LOCATION);
            sender.send(chatId, "📍 Joylashuvingizni ulashing:",
                    Keyboards.shareLocation());
        } else {
            sender.send(chatId,
                    "⚠ Noto'g'ri format. Masalan: *+998901234567*");
        }
    }

    private void onContact(Long chatId, Contact contact,
                           UserSession session, User user) {
        if (session.getState() != State.WAITING_PHONE) return;
        session.setPendingPrice(contact.getPhoneNumber());
        session.setState(State.WAITING_LOCATION);
        sender.send(chatId, "📍 Joylashuvingizni ulashing:",
                Keyboards.shareLocation());
    }

    private void onLocation(Long chatId, Location loc,
                            UserSession session, User user) {
        if (session.getState() != State.WAITING_LOCATION) return;
        String phone = session.getPendingPrice();

        User updated = userService.saveContact(chatId, phone, loc.getLatitude(), loc.getLongitude());
        placeOrder(chatId, session, updated, phone, loc.getLatitude(), loc.getLongitude());
    }

    private void placeOrder(Long chatId, UserSession session, User user,
                            String phone, Double lat, Double lon) {
        Order order = orderService.create(user, phone, lat, lon, session.getCart());

        sender.send(chatId, Messages.orderConfirmed(order.getOrderNumber()),
                Keyboards.clientMain());

        sender.sendToAdmin(Messages.adminOrderNotification(order),
                Keyboards.orderActions(order.getOrderNumber()));
        sender.sendLocationToAdmin(lat, lon);

        session.resetCart();
        session.setState(State.MAIN_MENU);
    }

    private void showOrders(Long chatId, User user) {
        List<Order> orders = orderService.findByUser(user);
        sender.send(chatId, Messages.myOrders(orders), Keyboards.clientMain());
    }

    private void quickOrder(Long chatId, UserSession session, User user) {
        List<Order> orders = orderService.findByUser(user);
        if (orders.isEmpty()) {
            sender.send(chatId,
                    "⭐ Oldingi buyurtma topilmadi.\n🍞 Buyurtma berish tugmasini bosing.",
                    Keyboards.clientMain());
            return;
        }
        Order last = orders.get(0);
        last.getItems().forEach(item -> session.getCart().add(new CartItemDto(
                item.getBread().getId(),
                item.getBread().getName(),
                item.getBread().getPrice(),
                item.getQuantity())));
        session.setState(State.VIEWING_CART);
        sender.send(chatId,
                "⭐ *Oxirgi buyurtmangiz qayta yuklandi:*\n\n"
                        + Messages.cartSummary(session.getCart()),
                Keyboards.cart());
    }

    private void showContact(Long chatId) {
        sender.send(chatId,
                "📞 *Bog'lanish:*\n\n" +
                "📍 Manzil: Toshkent shahar, Jarariq ko'chasi 6\n" +
                "📱 Tel: +998 91 350 20 22",
                Keyboards.clientMain());
    }

    private void goMain(Long chatId, UserSession session) {
        session.setState(State.MAIN_MENU);
        sender.send(chatId, "🏠 Asosiy menyu:", Keyboards.clientMain());
    }

    private int toInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return -1; }
    }
}
