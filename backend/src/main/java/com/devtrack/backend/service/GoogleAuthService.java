
package com.devtrack.backend.service;

import com.devtrack.backend.dto.UserResponse;
import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;
import com.devtrack.backend.enums.AuthProvider;
import com.devtrack.backend.enums.UserRole;
import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.ResourceNotFoundException;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.repository.UserProfileRepository;
import com.devtrack.backend.util.UserMapper;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class GoogleAuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public GoogleAuthService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
    }

    // ==============================
    // PROCESS GOOGLE AUTHENTICATION
    // ==============================

    @Transactional
    public UserResponse authenticateGoogleUser(
            OidcUser oidcUser
    ) {

        String providerId = oidcUser.getSubject();
        String email = oidcUser.getEmail();

        Boolean emailVerified =
                oidcUser.getEmailVerified();

        if (providerId == null
                || providerId.isBlank()
                || providerId.length() > 255) {

            throw new UnauthorizedException(
                    "Invalid Google account identity"
            );
        }

        if (email == null
                || email.isBlank()
                || email.length() > 254
                || !Boolean.TRUE.equals(emailVerified)) {

            throw new UnauthorizedException(
                    "Google email could not be verified"
            );
        }

        email = email.strip()
                .toLowerCase(Locale.ROOT);

        Optional<User> existingGoogleUser =
                userRepository
                        .findByAuthProviderAndProviderId(
                                AuthProvider.GOOGLE,
                                providerId
                        );

        if (existingGoogleUser.isPresent()) {

            return authenticateExistingUser(
                    existingGoogleUser.get()
            );
        }

        // Never automatically link an existing
        // local account based only on its email.

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new ConflictException(
                    "An account with this email already exists. "
                            + "Please use your original login method."
            );
        }

        return registerGoogleUser(
                oidcUser,
                providerId,
                email
        );
    }

    // ==============================
    // EXISTING GOOGLE USER
    // ==============================

    private UserResponse authenticateExistingUser(
            User user
    ) {

        if (!user.isEnabled()) {

            throw new UnauthorizedException(
                    "This account is disabled"
            );
        }

        UserProfile profile =
                userProfileRepository
                        .findByUserId(user.getId())
                        .orElseThrow(
                                () -> new ResourceNotFoundException(
                                        "User profile not found"
                                )
                        );

        return UserMapper.toResponse(user, profile);
    }

    // ==============================
    // REGISTER NEW GOOGLE USER
    // ==============================

    private UserResponse registerGoogleUser(
            OidcUser oidcUser,
            String providerId,
            String email
    ) {

        User user = new User();

        user.setEmail(email);
        user.setPasswordHash(null);
        user.setRole(UserRole.USER);
        user.setAuthProvider(AuthProvider.GOOGLE);
        user.setProviderId(providerId);
        user.setEnabled(true);
        user.setEmailVerified(true);

        User savedUser =
                userRepository.saveAndFlush(user);

        UserProfile profile = new UserProfile();

        profile.setUser(savedUser);

        profile.setDisplayName(
                resolveDisplayName(
                        oidcUser.getFullName(),
                        email
                )
        );

        profile.setAvatarUrl(
                resolveAvatarUrl(oidcUser.getPicture())
        );

        profile.setTimezone("UTC");
        profile.setOnboardingCompleted(false);

        UserProfile savedProfile =
                userProfileRepository.saveAndFlush(profile);

        return UserMapper.toResponse(
                savedUser,
                savedProfile
        );
    }

    // ==============================
    // RESOLVE DISPLAY NAME
    // ==============================

    private String resolveDisplayName(
            String fullName,
            String email
    ) {

        String displayName = fullName;

        if (displayName == null
                || displayName.isBlank()) {

            displayName = email.split("@", 2)[0];
        }

        displayName = displayName.strip();

        if (displayName.isBlank()) {
            displayName = "Developer";
        }

        return limitLength(displayName, 100);
    }

    // ==============================
    // RESOLVE PROFILE PICTURE
    // ==============================

    private String resolveAvatarUrl(String picture) {

        if (picture == null
                || picture.isBlank()
                || picture.length() > 1024
                || !picture.startsWith("https://")) {

            return null;
        }

        return picture;
    }

    private String limitLength(
            String value,
            int maxLength
    ) {

        if (value.length() <= maxLength) {
            return value;
        }

        int end = maxLength;

        if (Character.isHighSurrogate(
                value.charAt(end - 1))) {

            end--;
        }

        return value.substring(0, end);
    }
}
