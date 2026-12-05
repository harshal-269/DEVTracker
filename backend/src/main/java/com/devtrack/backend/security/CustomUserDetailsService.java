
package com.devtrack.backend.security;

import com.devtrack.backend.entity.User;
import com.devtrack.backend.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(
            UserRepository userRepository
    ) {

        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(
            String email
    ) throws UsernameNotFoundException {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(
                        () -> new UsernameNotFoundException(
                                "User not found"
                        )
                );

        return buildUserDetails(user);
    }

    public UserDetails loadUserById(
            Long userId
    ) throws UsernameNotFoundException {

        User user = userRepository
                .findById(userId)
                .orElseThrow(
                        () -> new UsernameNotFoundException(
                                "User not found"
                        )
                );

        return buildUserDetails(user);
    }

    private UserDetails buildUserDetails(User user) {

        return org.springframework.security.core.userdetails.User

                .withUsername(
                        user.getId().toString()
                )

                .password(
                        user.getPasswordHash() == null
                                ? "{disabled}"
                                : user.getPasswordHash()
                )

                .roles(
                        user.getRole().name()
                )

                .disabled(
                        !user.isEnabled()
                                || !user.isEmailVerified()
                )

                .build();
    }
}
