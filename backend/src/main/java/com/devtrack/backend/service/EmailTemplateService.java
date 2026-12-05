
package com.devtrack.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class EmailTemplateService {

    public String buildVerificationEmail(
            String displayName,
            String otp,
            int expirationMinutes
    ) {

        String safeName = HtmlUtils.htmlEscape(
                displayName == null || displayName.isBlank()
                        ? "Developer"
                        : displayName
        );

        String safeOtp = HtmlUtils.htmlEscape(otp);

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                    <title>Verify your DEVTracker account</title>
                </head>

                <body style="margin:0;
                             padding:0;
                             background-color:#09090f;
                             font-family:Arial,Helvetica,sans-serif;
                             color:#ffffff;">

                    <table role="presentation"
                           width="100%%"
                           cellspacing="0"
                           cellpadding="0"
                           style="background-color:#09090f;">

                        <tr>
                            <td align="center"
                                style="padding:32px 12px;">

                                <table role="presentation"
                                       width="100%%"
                                       cellspacing="0"
                                       cellpadding="0"
                                       style="max-width:560px;
                                              background-color:#111118;
                                              border:1px solid #27272f;
                                              border-radius:16px;">

                                    <tr>
                                        <td style="padding:32px 28px 24px;
                                                   border-bottom:1px solid #27272f;">

                                            <div style="font-size:28px;
                                                        font-weight:bold;
                                                        color:#a78bfa;">
                                                &lt;/&gt; DEVTracker
                                            </div>

                                            <div style="font-size:11px;
                                                        letter-spacing:2px;
                                                        color:#a1a1aa;
                                                        margin-top:8px;">
                                                TRACK. LEARN. GROW.
                                            </div>

                                        </td>
                                    </tr>

                                    <tr>
                                        <td style="padding:32px 28px;">

                                            <h1 style="font-size:25px;
                                                       line-height:1.4;
                                                       color:#ffffff;
                                                       margin:0 0 24px;">
                                                Verify your email address
                                            </h1>

                                            <p style="font-size:15px;
                                                      color:#e4e4e7;
                                                      line-height:1.7;">
                                                Hey %s,
                                            </p>

                                            <p style="font-size:15px;
                                                      color:#a1a1aa;
                                                      line-height:1.7;">
                                                Welcome to DEVTracker!
                                                You're one step away from
                                                starting your developer journey.
                                                Enter the verification code
                                                below to complete your
                                                registration.
                                            </p>

                                            <table role="presentation"
                                                   width="100%%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   style="margin:28px 0;">

                                                <tr>
                                                    <td align="center"
                                                        style="padding:28px 12px;
                                                               background-color:#181323;
                                                               border:1px solid #6d28d9;
                                                               border-radius:12px;">

                                                        <div style="font-size:11px;
                                                                    color:#a78bfa;
                                                                    letter-spacing:2px;">
                                                            YOUR VERIFICATION CODE
                                                        </div>

                                                        <div style="font-size:36px;
                                                                    font-weight:bold;
                                                                    letter-spacing:8px;
                                                                    color:#ddd6fe;
                                                                    margin:20px 0;">
                                                            %s
                                                        </div>

                                                        <div style="font-size:13px;
                                                                    color:#a1a1aa;">
                                                            Expires in %d minutes
                                                        </div>

                                                    </td>
                                                </tr>

                                            </table>

                                            <div style="background-color:#1c1c25;
                                                        border-radius:10px;
                                                        padding:18px;">

                                                <p style="font-size:14px;
                                                          font-weight:bold;
                                                          color:#c4b5fd;
                                                          margin:0 0 8px;">
                                                    Security reminder
                                                </p>

                                                <p style="font-size:13px;
                                                          line-height:1.7;
                                                          color:#a1a1aa;
                                                          margin:0;">
                                                    Never share this verification
                                                    code with anyone.
                                                    DEVTracker will never ask
                                                    you for your OTP outside
                                                    the application.
                                                </p>

                                            </div>

                                            <p style="font-size:13px;
                                                      color:#a1a1aa;
                                                      line-height:1.7;
                                                      margin-top:24px;">
                                                If you didn't request this
                                                verification, you can safely
                                                ignore this email.
                                            </p>

                                        </td>
                                    </tr>

                                    <tr>
                                        <td align="center"
                                            style="padding:24px;
                                                   border-top:1px solid #27272f;">

                                            <p style="font-size:13px;
                                                      color:#a78bfa;
                                                      margin:0 0 8px;">
                                                DEVTracker —
                                                Your Developer Journey
                                            </p>

                                            <p style="font-size:11px;
                                                      color:#a1a1aa;
                                                      margin:0;">
                                                This is an automated email.
                                                Please do not reply.
                                            </p>

                                        </td>
                                    </tr>

                                </table>

                            </td>
                        </tr>

                    </table>

                </body>
                </html>
                """.formatted(
                safeName,
                safeOtp,
                expirationMinutes
        );
    }
}
