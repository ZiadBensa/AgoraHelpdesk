package com.agora.helpdesk.auth;

import com.agora.helpdesk.auth.dto.AuthDtos.AuthResponse;
import com.agora.helpdesk.auth.dto.AuthDtos.CurrentUserDto;
import com.agora.helpdesk.auth.dto.AuthDtos.LoginRequest;
import com.agora.helpdesk.common.ApiException;
import com.agora.helpdesk.integration.ad.AuthProviderType;
import com.agora.helpdesk.integration.ad.DirectoryAuthenticator;
import com.agora.helpdesk.user.AppUser;
import com.agora.helpdesk.user.AppUserRepository;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AgoraTokenCodec tokenCodec;
    private final DirectoryAuthenticator directoryAuthenticator;

    public AuthController(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AgoraTokenCodec tokenCodec,
            DirectoryAuthenticator directoryAuthenticator) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenCodec = tokenCodec;
        this.directoryAuthenticator = directoryAuthenticator;
    }

    @PostMapping("/auth/login")
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        String id = request.identifier().trim();
        AppUser user = userRepository.findByIdentifier(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Identifiants invalides."));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ce compte est désactivé.");
        }

        if (user.getAuthProvider() == AuthProviderType.AD_LDAP && directoryAuthenticator.isEnabled()) {
            directoryAuthenticator.authenticate(id, request.password());
        } else {
            if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
                userRepository.incrementFailedAttempts(user.getId());
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
            }
        }

        userRepository.recordSuccessfulLogin(user.getId(), Instant.now());
        String jwt = tokenCodec.mintAccessToken(user);
        return new AuthResponse(jwt, AgoraTokenCodec.ACCESS_TTL_SECONDS, CurrentUserDto.from(user));
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public CurrentUserDto me() {
        return CurrentUserDto.from(tokenCodec.requireCurrentUser());
    }
}
