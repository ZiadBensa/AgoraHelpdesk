package com.agora.helpdesk.intervention;

import com.agora.helpdesk.common.BaseEntity;
import com.agora.helpdesk.ticket.Ticket;
import com.agora.helpdesk.user.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "intervention", schema = "helpdesk")
@Getter
@Setter
@NoArgsConstructor
public class Intervention extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "technician_id", nullable = false)
    private AppUser technician;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private InterventionStatus status = InterventionStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "effective_minutes", nullable = false)
    private Integer effectiveMinutes = 0;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(name = "details_json", columnDefinition = "text")
    private String detailsJson;

    @OneToMany(mappedBy = "intervention", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("startedAt ASC")
    private List<WorkSession> sessions = new ArrayList<>();
}
