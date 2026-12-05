
package com.devtrack.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "app.otp")
@Validated
@Getter
@Setter
public class OtpProperties {

    @Min(6)
    @Max(6)
    private int length = 6;

    @Min(1)
    @Max(15)
    private int expirationMinutes = 5;

    @Min(30)
    @Max(300)
    private int resendCooldownSeconds = 60;

    @Min(1)
    @Max(10)
    private int maxAttempts = 5;

    @Min(0)
    @Max(5)
    private int maxResends = 3;

    @Min(15)
    @Max(60)
    private int registrationExpirationMinutes = 30;

    @NotBlank
    private String secret;
}
