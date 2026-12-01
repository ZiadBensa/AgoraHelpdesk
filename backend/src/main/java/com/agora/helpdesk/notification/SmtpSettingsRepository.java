package com.agora.helpdesk.notification;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SmtpSettingsRepository extends JpaRepository<SmtpSettings, Integer> {
}
