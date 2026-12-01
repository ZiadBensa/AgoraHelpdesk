package com.agora.helpdesk.notification;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MailOutboxRepository extends JpaRepository<MailOutbox, Long> {
    List<MailOutbox> findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus status);
    List<MailOutbox> findTop30ByOrderByCreatedAtDesc();
}
