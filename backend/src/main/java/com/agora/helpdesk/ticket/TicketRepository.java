package com.agora.helpdesk.ticket;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    @Query(value = "SELECT nextval('helpdesk.ticket_ref_seq')", nativeQuery = true)
    long nextReferenceNumber();

    @Query(
            value = "SELECT setval('helpdesk.ticket_ref_seq', "
                    + "GREATEST(COALESCE((SELECT MAX(CAST(SUBSTRING(reference FROM '[0-9]+$') AS BIGINT)) FROM helpdesk.ticket), 0), 1), "
                    + "(SELECT COUNT(*) > 0 FROM helpdesk.ticket))",
            nativeQuery = true
    )
    long syncReferenceSequence();

    List<Ticket> findByClientOrgIdOrderByCreatedAtDesc(UUID clientOrgId);

    List<Ticket> findByAssigneeIdOrderByCreatedAtDesc(UUID assigneeId);

    List<Ticket> findAllByOrderByCreatedAtDesc();

    long countByAssigneeIdAndStatusIn(UUID assigneeId, Collection<TicketStatus> statuses);

    long countByStatus(TicketStatus status);

    long countByPriority(Priority priority);
}
