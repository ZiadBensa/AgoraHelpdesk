package com.agora.helpdesk.auth.dto;

import com.agora.helpdesk.integration.ad.AuthProviderType;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.Role;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank String identifier,
            @NotBlank String password
    ) {}

    public record CurrentUserDto(
            UUID id,
            String fullName,
            String firstName,
            String lastName,
            String email,
            AuthProviderType authProvider,
            Set<Role> roles,
            UUID clientOrgId,
            String clientOrgName
    ) {
        public static CurrentUserDto from(AppUser u) {
            return new CurrentUserDto(
                    u.getId(),
                    u.getFullName(),
                    u.getFirstName(),
                    u.getLastName(),
                    u.getEmail(),
                    u.getAuthProvider(),
                    u.getRoles(),
                    u.getClientOrg() != null ? u.getClientOrg().getId() : null,
                    u.getClientOrg() != null ? u.getClientOrg().getName() : null
            );
        }
    }

    public record AuthResponse(
            String accessToken,
            long expiresInSeconds,
            CurrentUserDto user
    ) {}
}
