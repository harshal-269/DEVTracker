package com.devtrack.backend.service;

import com.devtrack.backend.config.OtpProperties;
import com.devtrack.backend.exception.EmailDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class EmailService {
    private final JavaMailSender mailSender;
    private final EmailTemplateService emailTemplateService;
    private final OtpProperties otpProperties;
    private final String senderEmail;
    private final String senderName;
    private final boolean production;
    private final String brevoKey;
    private final String brevoSender;
    private final String brevoName;
    private final RestClient brevo;

    public EmailService(JavaMailSender mailSender,
                        EmailTemplateService emailTemplateService,
                        OtpProperties otpProperties,
                        @Value("${app.mail.from}") String senderEmail,
                        @Value("${app.mail.sender-name}") String senderName,
                        Environment environment,
                        @Value("${BREVO_API_KEY:}") String brevoKey,
                        @Value("${BREVO_SENDER_EMAIL:}") String brevoSender,
                        @Value("${BREVO_SENDER_NAME:DEVTracker}") String brevoName) {
        this.mailSender = mailSender;
        this.emailTemplateService = emailTemplateService;
        this.otpProperties = otpProperties;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        this.production = environment.acceptsProfiles(Profiles.of("prod"));
        this.brevoKey = brevoKey;
        this.brevoSender = brevoSender;
        this.brevoName = brevoName;
        if (production && (brevoKey.isBlank() || brevoSender.isBlank() || brevoName.isBlank())) {
            throw new IllegalStateException("Production Brevo email configuration is missing");
        }
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.brevo = RestClient.builder().baseUrl("https://api.brevo.com")
                .requestFactory(factory).build();
    }

    public void sendVerificationEmail(String recipientEmail, String displayName, String otp) {
        if (recipientEmail == null || recipientEmail.isBlank() || otp == null || !otp.matches("[0-9]{6}")) {
            throw new IllegalArgumentException("Invalid verification email parameters");
        }
        int expirationMinutes = otpProperties.getExpirationMinutes();
        String htmlContent = emailTemplateService.buildVerificationEmail(displayName, otp, expirationMinutes);
        String plainTextContent = """
                Welcome to DEVTracker!

                Your email verification code is: %s

                This code expires in %d minutes.

                Never share this verification code with anyone.

                If you did not request this verification,
                you can safely ignore this email.

                DEVTracker
                Track. Learn. Grow.
                """.formatted(otp, expirationMinutes);
        String subject = "Verify your email address | DEVTracker";
        if (production) {
            sendBrevo(recipientEmail, subject, plainTextContent, htmlContent);
        } else {
            sendSmtp(recipientEmail, subject, plainTextContent, htmlContent);
        }
    }

    public void sendPasswordResetEmail(String recipient, String otp) {
        if (!otp.matches("[0-9]{6}")) throw new IllegalArgumentException("Invalid code");
        String subject = "Reset your password | DEVTracker";
        String text = "Your password reset code is: " + otp + ". It expires in 5 minutes. If you did not request this, ignore this email.";
        String html = "<h2>DEVTracker password recovery</h2><p>Your verification code:</p><h1>" + otp + "</h1><p>Expires in 5 minutes. Never share this code. Ignore this email if you did not request it.</p>";
        if (production) sendBrevo(recipient, subject, text, html);
        else sendSmtp(recipient, subject, text, html);
    }

    public void sendAccountLinkEmail(String recipient,String provider,String code) {
        String subject="Confirm new DEVTracker login method";
        String text="Only enter this code in DEVTracker if YOU just requested to connect "+provider+" to your existing account. Code: "+code+". Expires in 5 minutes. Never share it. Ignore unexpected requests.";
        String html="<p>"+text+"</p>";
        if(production) sendBrevo(recipient,subject,text,html); else sendSmtp(recipient,subject,text,html);
    }
    public void sendProfileActionEmail(String recipient, String purpose, String code) {
        String action = "DELETE".equals(purpose) ? "permanently delete your DEVTracker account" : purpose.startsWith("UNLINK_") ? "disconnect a sign-in provider from your DEVTracker account" : "change your DEVTracker password";
        String subject = "Confirm DEVTracker account action";
        String text = "Only enter this code if YOU requested to " + action + ". Code: " + code + ". Expires in 5 minutes. Never share it. Ignore unexpected requests.";
        if(production) sendBrevo(recipient,subject,text,"<p>"+text+"</p>"); else sendSmtp(recipient,subject,text,"<p>"+text+"</p>");
    }
    private void sendBrevo(String recipient, String subject, String text, String html) {
        try {
            var response = brevo.post().uri("/v3/smtp/email")
                    .header("api-key", brevoKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sender", Map.of("email", brevoSender, "name", brevoName),
                            "to", List.of(Map.of("email", recipient)),
                            "subject", subject, "textContent", text, "htmlContent", html))
                    .retrieve().toBodilessEntity();
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("Unexpected email API status");
            }
            log.info("Verification email accepted by Brevo API");
        } catch (RestClientResponseException ex) {
            log.warn("Brevo email request failed: HTTP {}", ex.getStatusCode().value());
            throw deliveryFailure(new IllegalStateException("Brevo HTTP " + ex.getStatusCode().value()));
        } catch (RestClientException | IllegalStateException ex) {
            log.warn("Brevo email request failed: {}", ex.getClass().getSimpleName());
            throw deliveryFailure(new IllegalStateException("Brevo email request failed"));
        }
    }

    private void sendSmtp(String recipient, String subject, String text, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(senderEmail, senderName);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(text, html);
            mailSender.send(message);
            log.info("Verification email submitted to SMTP server");
        } catch (MessagingException | UnsupportedEncodingException | MailException ex) {
            log.warn("Verification email delivery failed: {}", ex.getClass().getSimpleName());
            throw deliveryFailure(new IllegalStateException("SMTP email request failed"));
        }
    }

    private EmailDeliveryException deliveryFailure(Exception cause) {
        return new EmailDeliveryException("Unable to send verification email. Please try again later.", cause);
    }
}
