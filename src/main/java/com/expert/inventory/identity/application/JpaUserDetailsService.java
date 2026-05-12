package com.expert.inventory.identity.application;

import com.expert.inventory.identity.domain.User;
import com.expert.inventory.identity.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Loads {@link UserDetails} from the {@code users} table. The login identifier may be a username
 * <em>or</em> an email.
 */
@Service
@RequiredArgsConstructor
public class JpaUserDetailsService implements UserDetailsService {

  private final UserRepository userRepository;

  @Override
  @Transactional(readOnly = true)
  public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
    User user = userRepository.findByUsername(identifier)
        .or(() -> userRepository.findByEmail(identifier))
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + identifier));

    Set<SimpleGrantedAuthority> authorities = user.getRoles()
        .stream()
        .map(r -> new SimpleGrantedAuthority(r.getName()))
        .collect(Collectors.toUnmodifiableSet());

    return org.springframework.security.core.userdetails.User.builder()
        .username(user.getUsername())
        .password(user.getPasswordHash())
        .authorities(authorities)
        .disabled(!user.isEnabled())
        .accountLocked(!user.isAccountNonLocked())
        .build();
  }
}

