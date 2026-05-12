package com.expert.inventory.identity.application;

import com.expert.inventory.identity.domain.Role;
import com.expert.inventory.identity.domain.RoleRepository;
import com.expert.inventory.identity.domain.User;
import com.expert.inventory.identity.domain.UserAlreadyExistsException;
import com.expert.inventory.identity.domain.UserRepository;
import com.expert.inventory.identity.infrastructure.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use-case orchestrator for user registration and login.
 *
 * <p>Coordinates the domain repositories, password hashing, the Spring
 * {@link AuthenticationManager}, and {@link JwtService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private static final String DEFAULT_ROLE = "ROLE_USER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new UserAlreadyExistsException("Username already in use: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException("Email already in use: " + request.email());
        }

        Role role = roleRepository.findByName(DEFAULT_ROLE)
                .orElseGet(() -> roleRepository.save(Role.builder().name(DEFAULT_ROLE).build()));

        User user = User.register(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password()),
                role);

        userRepository.save(user);
        log.info("Registered new user '{}'", user.getUsername());

        // Reload via UserDetailsService so the token reflects the same view as login.
        UserDetails principal = userDetailsService.loadUserByUsername(user.getUsername());
        return buildResponse(principal);
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.usernameOrEmail(), request.password()));

        UserDetails principal = (authentication.getPrincipal() instanceof UserDetails ud)
                ? ud
                : userDetailsService.loadUserByUsername(authentication.getName());

        log.debug("User '{}' authenticated", principal.getUsername());
        return buildResponse(principal);
    }

    private AuthResponse buildResponse(UserDetails principal) {
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMillis() / 1000, principal.getUsername());
    }
}

