package com.agora.helpdesk.user;

import com.agora.helpdesk.common.BaseEntity;
import com.agora.helpdesk.integration.ad.AuthProviderType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "app_user", schema = "helpdesk")
@Getter
@Setter
@NoArgsConstructor
public class AppUser extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_provider", nullable = false, length = 20)
    private AuthProviderType authProvider = AuthProviderType.LOCAL;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "ad_object_guid", unique = true, length = 64)
    private String adObjectGuid;

    @Column(name = "ad_sam_account_name", unique = true, length = 100)
    private String adSamAccountName;

    @Column(name = "ad_upn", unique = true, length = 180)
    private String adUpn;

    @Column(name = "ad_synced_at")
    private Instant adSyncedAt;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(length = 40)
    private String phone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_org_id")
    private ClientOrg clientOrg;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_role",
            schema = "helpdesk",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    private Set<Role> roles = new LinkedHashSet<>();

    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }
}
