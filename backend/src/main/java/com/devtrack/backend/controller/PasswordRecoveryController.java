package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.service.EmailService;
import com.devtrack.backend.service.RateLimitService;
import com.devtrack.backend.exception.EmailDeliveryException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class PasswordRecoveryController {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final EmailService email;
    private final PasswordEncoder encoder;
    private final RateLimitService limits;
    private final byte[] secret;
    private final SecureRandom random = new SecureRandom();
    public PasswordRecoveryController(JdbcTemplate db, TransactionTemplate tx, EmailService email,
            PasswordEncoder encoder, RateLimitService limits, @Value("${app.otp.secret}") String secret) {
        this.db=db; this.tx=tx; this.email=email; this.encoder=encoder; this.limits=limits;
        this.secret=Base64.getDecoder().decode(secret);
    }
    public record Start(@NotBlank @Email @Size(max=254) String email) {}
    public record Verify(@NotBlank @Pattern(regexp="[a-f0-9-]{36}") String challengeId,
                         @NotBlank @Pattern(regexp="[0-9]{6}") String otp) {}
    public record Reset(@NotBlank @Pattern(regexp="[a-f0-9-]{36}") String challengeId,
                        @NotBlank @Pattern(regexp="[A-Za-z0-9_-]{43}") String resetToken,
                        @NotBlank @Size(min=8,max=72) String password) {}
    private record Delivery(String address,String otp) {}
    private record State(long userId,String challenge,String otpHash,Instant expires,Instant window,Instant sent,int sends,int attempts,String resetHash,Instant resetExpires,boolean consumed) {}
    private String hash(String purpose,String challenge,String value) {
        try { Mac mac=Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret,"HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((purpose+":"+challenge+":"+value).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    private boolean equal(String a,String b) { return a!=null && b!=null && MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII),b.getBytes(StandardCharsets.US_ASCII)); }
    private Timestamp ts(Instant i){return Timestamp.from(i);}
    private List<State> states(String column,Object value) {
        // Column is selected exclusively by internal callers.
        return db.query("SELECT * FROM password_reset_tokens WHERE "+column+"=? FOR UPDATE",(r,n)->new State(r.getLong("user_id"),r.getString("challenge_id"),r.getString("otp_hash"),r.getTimestamp("expires_at").toInstant(),r.getTimestamp("window_start").toInstant(),r.getTimestamp("sent_at").toInstant(),r.getInt("sends"),r.getInt("attempts"),r.getString("reset_hash"),r.getTimestamp("reset_expires")==null?null:r.getTimestamp("reset_expires").toInstant(),r.getBoolean("consumed")),value);
    }
    private ResponseEntity<ApiResponse<Object>> result(HttpStatus status,String message,Object data){
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(status.is2xxSuccessful()?ApiResponse.success(message,data):ApiResponse.error(message,data));
    }
    @PostMapping({"/forgot-password","/resend-reset-otp"})
    public ResponseEntity<ApiResponse<Object>> start(@Valid @RequestBody Start body){
        String address=body.email().strip().toLowerCase(Locale.ROOT), challenge=UUID.randomUUID().toString();
        if(limits.isAllowed("reset-email:"+hash("limit","email",address),4,Duration.ofMinutes(30)) && limits.isAllowed("reset-global",60,Duration.ofHours(1))) {
            Delivery delivery=tx.execute(status->{
                Instant now=Instant.now();
                var ids=db.query("SELECT id FROM users WHERE email=? AND auth_provider='LOCAL' AND enabled=TRUE AND email_verified=TRUE AND password_hash IS NOT NULL FOR UPDATE",(r,n)->r.getLong(1),address);
                if(ids.isEmpty())return null;
                long id=ids.getFirst(); var rows=states("user_id",id); State old=rows.isEmpty()?null:rows.getFirst();
                boolean same=old!=null && old.window().plusSeconds(1800).isAfter(now);
                if(old!=null && (old.sent().plusSeconds(60).isAfter(now) || (same && (old.sends()>=4 || old.attempts()>=5))))return null;
                String otp=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));
                if(old!=null)db.update("DELETE FROM password_reset_tokens WHERE user_id=?",id);
                db.update("INSERT INTO password_reset_tokens(user_id,challenge_id,otp_hash,expires_at,window_start,sent_at,sends,attempts,consumed) VALUES(?,?,?,?,?,?,?,?,FALSE)",id,challenge,hash("otp",challenge,otp),ts(now.plusSeconds(300)),ts(same?old.window():now),ts(now),same?old.sends()+1:1,same?old.attempts():0);
                return new Delivery(address,otp);
            });
            if(delivery!=null)try{email.sendPasswordResetEmail(delivery.address(),delivery.otp());}catch(EmailDeliveryException ignored){ /* provider logs failure; generic response avoids account disclosure */ }
        }
        return result(HttpStatus.ACCEPTED,"If the account is eligible, a reset code will be sent.",Map.of("challengeId",challenge,"expiresIn",300,"resendAfter",60));
    }
    @PostMapping("/verify-reset-otp")
    public ResponseEntity<ApiResponse<Object>> verify(@Valid @RequestBody Verify body){
        String token=tx.execute(status->{
            var rows=states("challenge_id",body.challengeId()); if(rows.isEmpty())return null;
            State s=rows.getFirst(); Instant now=Instant.now();
            if(s.consumed()||s.resetHash()!=null||s.attempts()>=5||!s.expires().isAfter(now))return null;
            if(!equal(s.otpHash(),hash("otp",s.challenge(),body.otp()))){db.update("UPDATE password_reset_tokens SET attempts=attempts+1 WHERE user_id=?",s.userId());return null;}
            byte[] bytes=new byte[32];random.nextBytes(bytes);String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            db.update("UPDATE password_reset_tokens SET reset_hash=?,reset_expires=? WHERE user_id=?",hash("reset",s.challenge(),raw),ts(now.plusSeconds(300)),s.userId());return raw;
        });
        return token==null?result(HttpStatus.BAD_REQUEST,"Invalid or expired verification code.",null):result(HttpStatus.OK,"Code verified",Map.of("resetToken",token,"expiresIn",300));
    }
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Object>> reset(@Valid @RequestBody Reset body){
        if(body.password().getBytes(StandardCharsets.UTF_8).length>72)return result(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes.",null);
        Boolean success=tx.execute(status->{
            // Lock user before challenge, matching start's lock order.
            var ids=db.query("SELECT user_id FROM password_reset_tokens WHERE challenge_id=?",(r,n)->r.getLong(1),body.challengeId());if(ids.isEmpty())return false;
            long id=ids.getFirst();var users=db.query("SELECT id FROM users WHERE id=? AND enabled=TRUE AND email_verified=TRUE AND auth_provider='LOCAL' FOR UPDATE",(r,n)->r.getLong(1),id);if(users.isEmpty())return false;
            var rows=states("challenge_id",body.challengeId());if(rows.isEmpty())return false;State s=rows.getFirst();
            if(s.consumed()||s.resetExpires()==null||!s.resetExpires().isAfter(Instant.now())||!equal(s.resetHash(),hash("reset",s.challenge(),body.resetToken())))return false;
            db.update("UPDATE users SET password_hash=?,updated_at=? WHERE id=?",encoder.encode(body.password()),ts(Instant.now()),id);
            db.update("UPDATE refresh_tokens SET revoked=TRUE WHERE user_id=? AND revoked=FALSE",id);
            db.update("UPDATE password_reset_tokens SET consumed=TRUE,reset_hash=NULL WHERE user_id=?",id);return true;
        });
        return Boolean.TRUE.equals(success)?result(HttpStatus.OK,"Password reset successfully",null):result(HttpStatus.BAD_REQUEST,"Invalid or expired reset session.",null);
    }
}
