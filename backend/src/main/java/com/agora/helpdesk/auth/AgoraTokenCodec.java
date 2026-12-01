package com.agora.helpdesk.auth;

import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import com.agora.helpdesk.user.Role;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Component
public class AgoraTokenCodec {

    public static final long ACCESS_TTL_SECONDS = 3600L;

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AppUserRepository userRepository;

    public AgoraTokenCodec(
            @Value("${agora.security.jwt-secret:agora-helpdesk-mvp-hmac-key-2026-secret-value-min-32-bytes}") String secret,
            AppUserRepository userRepository) {
        byte[] keyBytes = secret.getBytes();
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.userRepository = userRepository;
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public String mintAccessToken(AppUser user) {
        Instant now = Instant.now();
        Set<String> effectiveRoles = expandRoles(user.getRoles());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("agora-helpdesk")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(ACCESS_TTL_SECONDS))
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", effectiveRoles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public static Set<String> expandRoles(Set<Role> rawRoles) {
        Set<String> out = new LinkedHashSet<>();
        for (Role r : rawRoles) {
            out.add(r.name());
            if (r == Role.DISPATCHER) {
                out.add(Role.TECHNICIAN.name());
            }
        }
        return out;
    }

    public static Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Collection<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return Set.of();
        }
        return roles.stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .collect(Collectors.toSet());
    }

    public AppUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw ApiException.forbidden("Session non authentifiée.");
        }
        UUID userId = UUID.fromString(jwt.getSubject());
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.forbidden("Utilisateur introuvable."));
    }
}
