package com.agora.helpdesk.user;

import com.agora.helpdesk.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "client_org", schema = "helpdesk")
@Getter
@Setter
@NoArgsConstructor
public class ClientOrg extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "contact_email", length = 180)
    private String contactEmail;

    @Column(length = 40)
    private String phone;

    @Column(nullable = false)
    private boolean active = true;
}
