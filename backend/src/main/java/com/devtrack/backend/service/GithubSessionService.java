package com.devtrack.backend.service;

import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;
import com.devtrack.backend.enums.AuthProvider;
import com.devtrack.backend.enums.UserRole;
import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.repository.UserProfileRepository;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
public class GithubSessionService {
    private final AccountLinkService links;
    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final RefreshTokenService sessions;
    private final JdbcTemplate jdbc;
    private final RestClient http;
    public GithubSessionService(UserRepository users, UserProfileRepository profiles,
            RefreshTokenService sessions, JdbcTemplate jdbc, AccountLinkService links) {
        this.links=links; this.users = users; this.profiles = profiles; this.sessions = sessions; this.jdbc = jdbc;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).build();
    }
    @Transactional
    public String createSession(OAuth2User principal, String accessToken) {
        Object rawId = principal.getAttribute("id");
        String id = rawId == null ? "" : rawId.toString();
        String login = principal.getAttribute("login");
        if (!id.matches("[0-9]{1,30}") || login == null || !login.matches("[A-Za-z0-9-]{1,39}"))
            throw new UnauthorizedException("Invalid GitHub identity");
        var existing = links.find("GITHUB",id).flatMap(users::findById);
        if (existing.isPresent()) return sessions.createRefreshToken(existing.get().getId());
        List<Map<String,Object>> emails = http.get().uri("https://api.github.com/user/emails")
            .headers(h -> { h.setBearerAuth(accessToken); h.set("Accept", "application/vnd.github+json"); })
            .retrieve().body(new ParameterizedTypeReference<List<Map<String,Object>>>() {});
        String email = emails == null ? null : emails.stream()
            .filter(e -> Boolean.TRUE.equals(e.get("primary")) && Boolean.TRUE.equals(e.get("verified")))
            .map(e -> e.get("email")).filter(String.class::isInstance).map(String.class::cast)
            .findFirst().orElse(null);
        if (email == null || email.isBlank() || email.length() > 254 || !email.contains("@"))
            throw new UnauthorizedException("GitHub requires a verified primary email");
        email = email.strip().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new com.devtrack.backend.exception.AccountLinkRequired("GITHUB",id,email);
        User user = new User(); user.setEmail(email); user.setAuthProvider(AuthProvider.GITHUB);
        user.setProviderId(id); user.setRole(UserRole.USER); user.setEnabled(true); user.setEmailVerified(true);
        user = users.saveAndFlush(user);
        links.bind(user.getId(),"GITHUB",id);
        UserProfile profile = new UserProfile(); profile.setUser(user);
        String name = principal.getAttribute("name");
        if (name == null || name.strip().length() < 2) name = login.length() < 2 ? "Developer" : login;
        name = name.strip(); if (name.length() > 100) name = name.substring(0, Character.isHighSurrogate(name.charAt(99)) ? 99 : 100);
        profile.setDisplayName(name);
        String avatar = principal.getAttribute("avatar_url");
        if (avatar != null && avatar.startsWith("https://avatars.githubusercontent.com/") && avatar.length() <= 1024) profile.setAvatarUrl(avatar);
        profile.setTimezone("UTC"); profile.setOnboardingCompleted(false); profiles.saveAndFlush(profile);
        jdbc.update("INSERT INTO developer_preferences(user_id,github_username,learning_focus) VALUES (?,?,?)", user.getId(), login, "DSA");
        return sessions.createRefreshToken(user.getId());
    }
}
