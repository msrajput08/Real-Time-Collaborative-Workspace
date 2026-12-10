package com.workspace;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.*;
import com.workspace.Model.Account;
@Service
public class AuthService {
 private final AccountRepository accounts; private final PasswordEncoder passwords; private final JwtEncoder jwt;
 public AuthService(AccountRepository a,PasswordEncoder p,JwtEncoder j){accounts=a;passwords=p;jwt=j;}
 public static String email(String email){return email.trim().toLowerCase(Locale.ROOT);}
 @Transactional public Map<String,Object> register(String name,String email,String password){
  validatePassword(password);if(accounts.findByEmail(email(email)).isPresent()) throw ApiError.conflict("Email already registered");
  var a=new Account();a.name=name.trim();a.email=email(email);a.passwordHash=passwords.encode(password);accounts.saveAndFlush(a);return session(a);
 }
 @Transactional(readOnly=true) public Map<String,Object> login(String email,String password){
  validatePassword(password);var a=accounts.findByEmail(email(email)).orElseThrow(()->new ApiError(HttpStatus.UNAUTHORIZED,"Invalid credentials"));
  if(!passwords.matches(password,a.passwordHash)) throw new ApiError(HttpStatus.UNAUTHORIZED,"Invalid credentials");return session(a);
 }
 @Transactional public void logout(long id){var a=accounts.findLockedById(id).orElseThrow(ApiError::notFound);a.tokenVersion++;}
 @Transactional public Map<String,Object> password(long id,String current,String next){
  validatePassword(current);validatePassword(next);var a=accounts.findLockedById(id).orElseThrow(ApiError::notFound);if(!passwords.matches(current,a.passwordHash))throw ApiError.bad("Current password is incorrect");
  a.passwordHash=passwords.encode(next);a.tokenVersion++;return session(a);
 }
 private void validatePassword(String value){if(value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw ApiError.bad("Password must be at most 72 UTF-8 bytes");}
 private Map<String,Object> session(Account a){
  var now=Instant.now();var claims=JwtClaimsSet.builder().issuer("workspace").subject(a.id.toString()).issuedAt(now).expiresAt(now.plusSeconds(28800)).claim("ver",a.tokenVersion).build();
  String token=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
  return Map.of("token",token,"user",Views.user(a));
 }
}
