package com.bakery.bot.util;

import com.bakery.bot.dto.CartItemDto;
import com.bakery.bot.entity.Order;
import com.bakery.bot.entity.OrderItem;

import java.util.List;

public class Messages {

    private Messages() {}

    public static String welcome(String name) {
        return "👋 Xush kelibsiz, *" + name + "*!\n\nNima qilmoqchisiz?";
    }

    public static String cartSummary(List<CartItemDto> cart) {
        StringBuilder sb = new StringBuilder("🛒 *Savatingiz:*\n\n");
        for (CartItemDto item : cart) {
            sb.append(String.format("• %s — %d ta%n", item.getBreadName(), item.getQuantity()));
        }
        return sb.toString();
    }

    public static String orderConfirmed(int num) {
        return String.format(
                "✅ *Buyurtma #%d qabul qilindi!*\n\n" +
                "Nonvoyxonaga yuborildi. Admin tasdiqlashini kuting.",
                num);
    }

    public static String orderStatusChanged(int num, String status) {
        if ("ACCEPTED".equals(status)) {
            return "✅ *Buyurtma #" + num + " tasdiqlandi!*\nTez orada yetkazib beriladi.";
        } else {
            return "❌ *Buyurtma #" + num + " bekor qilindi.*\nQo'shimcha ma'lumot uchun aloqaga chiqing.";
        }
    }

    public static String adminOrderNotification(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("🔔 *Yangi buyurtma #%d*%n%n", order.getOrderNumber()));
        sb.append(String.format("👤 Mijoz: %s%n", order.getUser().getFullName()));
        String username = order.getUser().getUsername();
        if (username != null) {
            username = username.replace("_", "\\_");
        }
        sb.append(String.format("🔗 @%s%n", username));
        sb.append(String.format("📱 Tel: %s%n", order.getPhone()));
        sb.append("\n🍞 *Buyurtma:*\n");
        for (OrderItem item : order.getItems()) {
            sb.append(String.format("  • %s — %d ta%n",
                    item.getBread().getName(), item.getQuantity()));
        }
        return sb.toString();
    }

    public static String statistics(List<Object[]> rows) {
        if (rows.isEmpty()) return "📊 Bugun hali buyurtma yo'q.";
        StringBuilder sb = new StringBuilder("📊 *Bugungi sotuvlar:*\n\n");
        for (Object[] row : rows) {
            sb.append(String.format("• %s — %s ta%n", row[0], row[1]));
        }
        return sb.toString();
    }

    public static String myOrders(List<com.bakery.bot.entity.Order> orders) {
        if (orders.isEmpty()) return "📦 Siz hali buyurtma bermagansiz.";
        StringBuilder sb = new StringBuilder("📦 *Buyurtmalaringiz:*\n\n");
        for (Order o : orders) {
            String icon = switch (o.getStatus()) {
                case PENDING   -> "🕐";
                case ACCEPTED  -> "✅";
                case CANCELLED -> "❌";
            };
            sb.append(String.format("%s *#%d* — %s%n",
                    icon, o.getOrderNumber(), o.getCreatedAt().toLocalDate()));
        }
        return sb.toString();
    }
}
