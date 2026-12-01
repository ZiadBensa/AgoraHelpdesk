package com.agora.helpdesk.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientOrgRepository extends JpaRepository<ClientOrg, UUID> {
    Optional<ClientOrg> findByCodeIgnoreCase(String code);
    List<ClientOrg> findAllByOrderByNameAsc();
}
