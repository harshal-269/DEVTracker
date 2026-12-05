
package com.devtrack.backend.service;

import com.devtrack.backend.config.OtpProperties;
import com.devtrack.backend.exception.EmailDeliveryException;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    private final EmailTemplateService emailTemplateService;

    private final OtpProperties otpProperties;

    private final String senderEmail;

    private final String senderName;

    public EmailService(
            JavaMailSender mailSender,
            EmailTemplateService emailTemplateService,
            OtpProperties otpProperties,
            @Value("${app.mail.from}")
            String senderEmail,
            @Value("${app.mail.sender-name}")
            String senderName
    ) {

        this.mailSender = mailSender;

        this.emailTemplateService = emailTemplateService;

        this.otpProperties = otpProperties;

        this.senderEmail = senderEmail;

        this.senderName = senderName;
    }

    // ==========================================
    // SEND REGISTRATION VERIFICATION EMAIL
    // ==========================================

    public void sendVerificationEmail(
            String recipientEmail,
            String displayName,
            String otp
    ) {

        if (recipientEmail == null
                || recipientEmail.isBlank()
                || otp == null
                || !otp.matches("[0-9]{6}")) {

            throw new IllegalArgumentException(
                    "Invalid verification email parameters"
            );
        }

        int expirationMinutes =
                otpProperties.getExpirationMinutes();

        String htmlContent =
                emailTemplateService.buildVerificationEmail(
                        displayName,
                        otp,
                        expirationMinutes
                );

        String plainTextContent = """
                Welcome to DEVTracker!

                Your email verification code is: %s

                This code expires in %d minutes.

                Never share this verification code with anyone.

                If you did not request this verification,
                you can safely ignore this email.

                DEVTracker
                Track. Learn. Grow.
                """.formatted(
                otp,
                expirationMinutes
        );

        sendEmail(
                recipientEmail,
                "Verify your email address | DEVTracker",
                plainTextContent,
                htmlContent
        );
    }

    // ==========================================
    // INTERNAL EMAIL DELIVERY
    // ==========================================

    private void sendEmail(
            String recipientEmail,
            String subject,
            String plainTextContent,
            String htmlContent
    ) {

        try {

            MimeMessage message =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            StandardCharsets.UTF_8.name()
                    );

            helper.setFrom(
                    senderEmail,
                    senderName
            );

            helper.setTo(recipientEmail);

            helper.setSubject(subject);

            helper.setText(
                    plainTextContent,
                    htmlContent
            );

            mailSender.send(message);

            log.info(
                    "Verification email submitted to SMTP server"
            );

        } catch (
                MessagingException
                | UnsupportedEncodingException
                | MailException exception
        ) {

            log.warn(
                    "Verification email delivery failed: {}",
                    exception.getClass().getSimpleName()
            );

            throw new EmailDeliveryException(
                    "Unable to send verification email. "
                            + "Please try again later.",
                    exception
            );
        }
    }
}
