package com.devtrack.backend.exception;
public class AccountLinkRequired extends RuntimeException {
 public final String provider, subject, email;
 public AccountLinkRequired(String provider,String subject,String email){this.provider=provider;this.subject=subject;this.email=email;}
}
