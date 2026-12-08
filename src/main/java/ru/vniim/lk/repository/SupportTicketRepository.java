package ru.vniim.lk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import ru.vniim.lk.entity.SupportTicket;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    @EntityGraph(attributePaths = "attachments")
    List<SupportTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @EntityGraph(attributePaths = "attachments")
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "attachments")
    Optional<SupportTicket> findWithAttachmentsById(Long id);

    Optional<SupportTicket> findTopByNumberStartingWithOrderByNumberDesc(String prefix);
}
