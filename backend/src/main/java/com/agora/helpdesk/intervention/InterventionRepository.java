package com.agora.helpdesk.intervention;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterventionRepository extends JpaRepository<Intervention, UUID> {
    List<Intervention> findByTicketIdOrderByStartedAtDesc(UUID ticketId);
    Optional<Intervention> findFirstByTicketIdAndStatusInOrderByStartedAtDesc(UUID ticketId, Collection<InterventionStatus> statuses);
}
