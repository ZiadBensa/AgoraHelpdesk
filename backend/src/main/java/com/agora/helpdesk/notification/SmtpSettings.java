package com.agora.helpdesk.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "smtp_settings", schema = "helpdesk")
@Getter
@Setter
@NoArgsConstructor
public class SmtpSettings {

    @Id
    private Integer id = 1;

    @Column(nullable = false)
    private boolean enabled = false;

    @Column(nullable = false, length = 180)
    private String host = "smtp.helpdesk.lab";

    @Column(nullable = false)
    private Integer port = 587;

    @Column(length = 180)
    private String username = "";

    @Column(name = "password_secret", length = 255)
    private String passwordSecret = "";

    @Column(name = "from_address", nullable = false, length = 180)
    private String fromAddress = "helpdesk@agora.lab";

    @Column(name = "from_name", nullable = false, length = 120)
    private String fromName = "Agora Helpdesk Lab";

    @Column(name = "starttls_enabled", nullable = false)
    private boolean starttlsEnabled = true;

    @Column(name = "ssl_enabled", nullable = false)
    private boolean sslEnabled = false;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
