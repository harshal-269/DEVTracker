package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.exception.BadRequestException;
import com.devtrack.backend.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class OnboardingController {
    private final JdbcTemplate jdbc;
    public OnboardingController(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Request(@NotBlank @Size(min=2,max=100) String displayName,
        @Size(max=39) @Pattern(regexp="[A-Za-z0-9-]*") String githubUsername,
        @Size(max=100) @Pattern(regexp="[A-Za-z0-9_-]*") String leetcodeUsername,
        @NotBlank @Pattern(regexp="DSA|Web development|Projects|General") String learningFocus) {}
    @PutMapping("/onboarding")
    @Transactional
    public ApiResponse<Void> complete(Authentication authentication, @Valid @RequestBody Request request) {
        long id = Long.parseLong(authentication.getName());
        String name = request.displayName().strip();
        if (name.length() < 2) throw new BadRequestException("Display name is too short");
        int count = jdbc.update("UPDATE user_profiles SET display_name=?, onboarding_completed=TRUE WHERE user_id=?", name, id);
        if (count == 0 && Boolean.FALSE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM user_profiles WHERE user_id=?)", Boolean.class, id))) throw new ResourceNotFoundException("Profile not found");
        jdbc.update("INSERT INTO developer_preferences(user_id,github_username,leetcode_username,learning_focus) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE github_username=VALUES(github_username),leetcode_username=VALUES(leetcode_username),learning_focus=VALUES(learning_focus)", id, blankToNull(request.githubUsername()), blankToNull(request.leetcodeUsername()), request.learningFocus());
        return ApiResponse.success("Onboarding completed", null);
    }
    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value; }
}
