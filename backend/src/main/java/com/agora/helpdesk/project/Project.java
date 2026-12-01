package com.agora.helpdesk.project;

import com.agora.helpdesk.common.BaseEntity;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.ClientOrg;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "project", schema = "helpdesk")
@Getter
@Setter
@NoArgsConstructor
public class Project extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ProjectStatus status = ProjectStatus.IN_PROGRESS;

    @Column(name = "progress_pct", nullable = false)
    private Integer progressPct = 0;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "client_org_id")
    private ClientOrg clientOrg;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "due_date")
    private LocalDate dueDate;
}
