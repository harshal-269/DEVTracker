package com.devtrack.backend.service;
import com.devtrack.backend.exception.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.time.*;
import java.sql.Timestamp;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
@Service
public class AccountLinkService {
 private final JdbcTemplate db; private final EmailService mail; private final RateLimitService limits; private final RefreshTokenService sessions; private final byte[] secret;
 private final SecureRandom random=new SecureRandom();
 public AccountLinkService(JdbcTemplate db,EmailService mail,RateLimitService limits,RefreshTokenService sessions,@Value("${app.otp.secret}") String secret){this.db=db;this.mail=mail;this.limits=limits;this.sessions=sessions;this.secret=Base64.getDecoder().decode(secret);}
 public Optional<Long> find(String provider,String subject){return db.query("SELECT user_id FROM auth_identities WHERE provider=? AND provider_id=?",(rs,n)->rs.getLong(1),provider,subject).stream().findFirst();}
 public void bind(long user,String provider,String subject){db.update("INSERT INTO auth_identities(provider,provider_id,user_id) VALUES(?,?,?)",provider,subject,user);}
 private String hash(String challenge,String code){try{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(secret,"HmacSHA256"));return HexFormat.of().formatHex(m.doFinal(("account-link:"+challenge+":"+code).getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 @Transactional
 public String start(AccountLinkRequired request){
  var ids=db.query("SELECT id FROM users WHERE email=? AND enabled=TRUE AND email_verified=TRUE FOR UPDATE",(rs,n)->rs.getLong(1),request.email);
  if(ids.isEmpty())throw new UnauthorizedException("Account unavailable");long id=ids.getFirst();
  if(!db.queryForList("SELECT user_id FROM auth_identities WHERE user_id=? AND provider=?",Long.class,id,request.provider).isEmpty())throw new ConflictException("Provider already connected");
  // Reuse only an active challenge for the exact same verified OAuth identity.
  // Do not reset the attempt counter or send another email during the cooldown.
  Instant current = Instant.now();
  var active = db.queryForList("SELECT challenge_id FROM auth_link_challenges WHERE user_id=? AND provider=? AND provider_id=? AND email=? AND consumed=FALSE AND attempts<5 AND expires_at>? AND sent_at>?", String.class, id, request.provider, request.subject, request.email, Timestamp.from(current), Timestamp.from(current.minusSeconds(60)));
  if (!active.isEmpty()) return active.getFirst();
  if(!db.queryForList("SELECT user_id FROM auth_link_challenges WHERE user_id=? AND sent_at>?",Long.class,id,Timestamp.from(current.minusSeconds(60))).isEmpty())throw new ConflictException("Try again later");
  if(!limits.isAllowed("link-user:"+id,3,Duration.ofHours(1))||!limits.isAllowed("link-global",60,Duration.ofHours(1)))throw new ConflictException("Try again later");
  String challenge=UUID.randomUUID().toString(),code=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));Instant now=Instant.now();
  db.update("DELETE FROM auth_link_challenges WHERE user_id=?",id);
  db.update("INSERT INTO auth_link_challenges(user_id,challenge_id,provider,provider_id,email,otp_hash,expires_at,sent_at) VALUES(?,?,?,?,?,?,?,?)",id,challenge,request.provider,request.subject,request.email,hash(challenge,code),Timestamp.from(now.plusSeconds(300)),Timestamp.from(now));
  mail.sendAccountLinkEmail(request.email,request.provider,code);return challenge;
 }
 private record State(long id,String provider,String subject,String email,String hash,Instant expiry,int attempts,boolean consumed){}
 @Transactional
 public String verify(String challenge,String code){
  var ids=db.queryForList("SELECT user_id FROM auth_link_challenges WHERE challenge_id=?",Long.class,challenge);if(ids.isEmpty())return null;
  long id=ids.getFirst();var emails=db.queryForList("SELECT email FROM users WHERE id=? AND enabled=TRUE AND email_verified=TRUE FOR UPDATE",String.class,id);if(emails.isEmpty())return null;
  var rows=db.query("SELECT * FROM auth_link_challenges WHERE challenge_id=? FOR UPDATE",(rs,n)->new State(rs.getLong("user_id"),rs.getString("provider"),rs.getString("provider_id"),rs.getString("email"),rs.getString("otp_hash"),rs.getTimestamp("expires_at").toInstant(),rs.getInt("attempts"),rs.getBoolean("consumed")),challenge);
  if(rows.isEmpty())return null;State s=rows.getFirst();if(s.id()!=id||!emails.getFirst().equalsIgnoreCase(s.email())||s.consumed()||s.attempts()>=5||!s.expiry().isAfter(Instant.now()))return null;
  if(!MessageDigest.isEqual(s.hash().getBytes(StandardCharsets.US_ASCII),hash(challenge,code).getBytes(StandardCharsets.US_ASCII))){db.update("UPDATE auth_link_challenges SET attempts=attempts+1 WHERE user_id=?",id);return null;}
  bind(id,s.provider(),s.subject());db.update("UPDATE auth_link_challenges SET consumed=TRUE WHERE user_id=?",id);return sessions.createRefreshToken(id);
 }
}
