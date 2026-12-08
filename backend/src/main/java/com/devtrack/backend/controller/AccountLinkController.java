package com.devtrack.backend.controller;
import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AccountLinkController {
 private final AccountLinkService links;private final AuthCookieService cookies;
 public AccountLinkController(AccountLinkService links,AuthCookieService cookies){this.links=links;this.cookies=cookies;}
 public record Verify(@NotBlank @Pattern(regexp="[a-f0-9-]{36}") String challengeId,@NotBlank @Pattern(regexp="[0-9]{6}") String otp){}
 @PostMapping("/verify-account-link") public ResponseEntity<ApiResponse<Void>> verify(@Valid @RequestBody Verify body){
  String token=links.verify(body.challengeId(),body.otp());
  if(token==null)return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).body(ApiResponse.<Void>error("Invalid or expired code",null));
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header(HttpHeaders.SET_COOKIE,cookies.createRefreshCookie(token).toString()).body(ApiResponse.<Void>success("Login method connected",null));
 }
}
