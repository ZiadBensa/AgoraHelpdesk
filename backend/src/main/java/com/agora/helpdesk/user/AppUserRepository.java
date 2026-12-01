package com.agora.helpdesk.user;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    @Query("SELECT u FROM AppUser u LEFT JOIN FETCH u.clientOrg WHERE LOWER(u.email) = LOWER(:identifier) OR LOWER(u.adSamAccountName) = LOWER(:identifier) OR LOWER(u.adUpn) = LOWER(:identifier)")
    Optional<AppUser> findByIdentifier(@Param("identifier") String identifier);

    Optional<AppUser> findByEmailIgnoreCase(String email);

    @Query("SELECT DISTINCT u FROM AppUser u LEFT JOIN FETCH u.clientOrg JOIN u.roles r WHERE r IN :roles ORDER BY u.lastName ASC, u.firstName ASC")
    List<AppUser> findByRolesIn(@Param("roles") Collection<Role> roles);

    @Query("SELECT DISTINCT u FROM AppUser u JOIN u.roles r WHERE r = :role AND u.active = true")
    List<AppUser> findActiveByRole(@Param("role") Role role);

    @Query("SELECT DISTINCT u FROM AppUser u LEFT JOIN FETCH u.clientOrg WHERE u.clientOrg IS NOT NULL ORDER BY u.lastName ASC, u.firstName ASC")
    List<AppUser> findAllClientUsers();

    @Query("SELECT DISTINCT u FROM AppUser u WHERE u.clientOrg IS NULL ORDER BY u.lastName ASC, u.firstName ASC")
    List<AppUser> findAllInternalUsers();

    @Modifying
    @Query("UPDATE AppUser u SET u.failedAttempts = 0, u.lastLoginAt = :now WHERE u.id = :id")
    void recordSuccessfulLogin(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Query("UPDATE AppUser u SET u.failedAttempts = u.failedAttempts + 1 WHERE u.id = :id")
    void incrementFailedAttempts(@Param("id") UUID id);
}
