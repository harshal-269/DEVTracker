
package com.devtrack.backend.security;

import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.service.AuthCookieService;
import com.devtrack.backend.service.GoogleSessionService;
import com.devtrack.backend.service.GithubSessionService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.user.OAuth2User;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2AuthenticationSuccessHandler
        implements AuthenticationSuccessHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    OAuth2AuthenticationSuccessHandler.class
            );

    private final com.devtrack.backend.service.AccountLinkService links;
    private final GoogleSessionService googleSessionService;
    private final GithubSessionService githubSessionService;
    private final OAuth2AuthorizedClientService authorizedClients;
    private final AuthCookieService authCookieService;

    private final OAuth2AuthenticationFailureHandler failureHandler;

    private final String frontendUrl;

    public OAuth2AuthenticationSuccessHandler(
            GoogleSessionService googleSessionService,
            com.devtrack.backend.service.AccountLinkService links,
            GithubSessionService githubSessionService,
            OAuth2AuthorizedClientService authorizedClients,
            AuthCookieService authCookieService,
            OAuth2AuthenticationFailureHandler failureHandler,
            @Value("${app.frontend.url}") String frontendUrl
    ) {

        this.links=links;
        this.googleSessionService = googleSessionService;
        this.githubSessionService = githubSessionService;
        this.authorizedClients = authorizedClients;
        this.authCookieService = authCookieService;
        this.failureHandler = failureHandler;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        // ==============================
        // VALIDATE GOOGLE AUTHENTICATION
        // ==============================

        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            failureHandler.redirectFailure(request, response, "oauth_failed");
            return;
        }
        String provider = oauthToken.getAuthorizedClientRegistrationId();
        ResponseCookie refreshCookie;

        try {

            // ==============================
            // CREATE GOOGLE USER SESSION
            // ==============================

            String refreshToken;
            if ("google".equals(provider) && authentication.getPrincipal() instanceof OidcUser oidcUser) {
                refreshToken = googleSessionService.createGoogleSession(oidcUser);
            } else if ("github".equals(provider) && authentication.getPrincipal() instanceof OAuth2User githubUser) {
                var client = authorizedClients.loadAuthorizedClient("github", oauthToken.getName());
                if (client == null) throw new UnauthorizedException("GitHub authorization missing");
                try {
                    refreshToken = githubSessionService.createSession(githubUser, client.getAccessToken().getTokenValue());
                } finally {
                    authorizedClients.removeAuthorizedClient("github", oauthToken.getName());
                }
            } else {
                throw new UnauthorizedException("Unsupported OAuth provider");
            }

            refreshCookie =
                    authCookieService
                            .createRefreshCookie(refreshToken);

        } catch (com.devtrack.backend.exception.AccountLinkRequired required) {
            try {
                String challenge=links.start(required);
                SecurityContextHolder.clearContext();
                HttpSession session=request.getSession(false); if(session!=null)session.invalidate();
                response.setHeader("Cache-Control","no-store");
                response.sendRedirect(frontendUrl+"/auth/callback#link="+challenge);
            } catch (com.devtrack.backend.exception.EmailDeliveryException e) {
                log.warn("OAuth account-link email delivery failed");
                failureHandler.redirectFailure(request,response,"link_email_failed");
            } catch (ConflictException e) {
                log.info("OAuth account-link request blocked by existing connection or cooldown");
                failureHandler.redirectFailure(request,response,"link_pending");
            } catch (UnauthorizedException e) {
                failureHandler.redirectFailure(request,response,"account_unavailable");
            } catch (RuntimeException e) {
                log.error("OAuth account-link creation failed: {}", e.getClass().getSimpleName());
                failureHandler.redirectFailure(request,response,"oauth_failed");
            }
            return;
        } catch (ConflictException exception) {

            failureHandler.redirectFailure(
                    request,
                    response,
                    "account_exists"
            );

            return;

        } catch (UnauthorizedException exception) {

            failureHandler.redirectFailure(
                    request,
                    response,
                    "account_unavailable"
            );

            return;

        } catch (RuntimeException exception) {

            log.error(
                    "OAuth session creation failed: {}",
                    exception.getClass().getSimpleName()
            );

            failureHandler.redirectFailure(
                    request,
                    response,
                    "oauth_failed"
            );

            return;
        }

        // ==============================
        // CLEAR TEMPORARY OAUTH SESSION
        // ==============================

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        // ==============================
        // SEND REFRESH TOKEN COOKIE
        // ==============================

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                refreshCookie.toString()
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        // ==============================
        // REDIRECT TO FRONTEND
        // ==============================

        response.sendRedirect(
                frontendUrl + "/auth/callback?status=success"
        );
    }
}
