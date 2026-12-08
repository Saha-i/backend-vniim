package ru.vniim.lk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import ru.vniim.lk.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @EntityGraph(attributePaths = "items")
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(Long id);

    Optional<Order> findByNumber(String number);

    boolean existsByNumber(String number);

    Optional<Order> findTopByNumberStartingWithOrderByNumberDesc(String prefix);
}
