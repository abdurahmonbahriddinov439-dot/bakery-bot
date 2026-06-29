package com.bakery.bot.service;

import com.bakery.bot.dto.CartItemDto;
import com.bakery.bot.entity.*;
import com.bakery.bot.repository.BreadRepository;
import com.bakery.bot.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepo;
    private final BreadRepository breadRepo;

    @Transactional
    public Order create(User user, String phone, Double lat, Double lon,
                        List<CartItemDto> cart) {
        int nextNum = orderRepo.findMaxOrderNumber().map(n -> n + 1).orElse(1);

        Order order = Order.builder()
                .orderNumber(nextNum)
                .user(user)
                .phone(phone)
                .latitude(lat)
                .longitude(lon)
                .status(OrderStatus.PENDING)
                .build();

        for (CartItemDto item : cart) {
            Bread bread = breadRepo.findById(item.getBreadId())
                    .orElseThrow(() -> new IllegalStateException("Non topilmadi: " + item.getBreadId()));
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .bread(bread)
                    .quantity(item.getQuantity())
                    .build());
        }
        return orderRepo.save(order);
    }

    @Transactional
    public Optional<Order> updateStatus(Integer orderNumber, OrderStatus status) {
        return orderRepo.findByOrderNumber(orderNumber).map(o -> {
            o.setStatus(status);
            return orderRepo.save(o);
        });
    }

    public List<Order> findByUser(User user) {
        return orderRepo.findByUserOrderByCreatedAtDesc(user);
    }

    public List<Order> findPending() {
        return orderRepo.findByStatusOrderByCreatedAtAsc(OrderStatus.PENDING);
    }

    public List<Object[]> todayStats() {
        return orderRepo.findSalesSince(LocalDate.now().atStartOfDay());
    }
}
