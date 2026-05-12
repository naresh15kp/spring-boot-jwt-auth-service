package com.expert.inventory.identity.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lightweight protected endpoints used to verify that the JWT filter chain works
 * end-to-end. Any authenticated caller can hit {@code /me}.
 */
@RestController
@RequestMapping("/api/v1")
public class MeController {

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal UserDetails principal) {
        return Map.of(
                "username", principal.getUsername(),
                "authorities", principal.getAuthorities()
        );
    }
}

