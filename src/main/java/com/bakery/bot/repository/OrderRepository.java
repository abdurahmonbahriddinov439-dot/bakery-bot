package com.bakery.bot.repository;

import com.bakery.bot.entity.Order;
import com.bakery.bot.entity.OrderStatus;
import com.bakery.bot.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserOrderByCreatedAtDesc(User user);

    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

    Optional<Order> findByOrderNumber(Integer orderNumber);

    @Query("SELECT MAX(o.orderNumber) FROM Order o")
    Optional<Integer> findMaxOrderNumber();

    @Query("""
        SELECT oi.bread.name, SUM(oi.quantity)
        FROM OrderItem oi
        JOIN oi.order o
        WHERE o.createdAt >= :from
          AND o.status = com.bakery.bot.entity.OrderStatus.ACCEPTED
        GROUP BY oi.bread.name
        ORDER BY SUM(oi.quantity) DESC
        """)
    List<Object[]> findSalesSince(@Param("from") LocalDateTime from);
}
