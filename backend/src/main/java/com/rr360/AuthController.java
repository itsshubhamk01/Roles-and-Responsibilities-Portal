package com.rr360;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 @org.springframework.beans.factory.annotation.Value("${app.sample-accounts}") boolean sampleAccounts;
 @org.springframework.beans.factory.annotation.Value("${app.public-access}") boolean publicAccess;
 private final AccountRepository accounts; private final PasswordEncoder pw; private final JwtEncoder jwt;
 AuthController(AccountRepository a,PasswordEncoder p,JwtEncoder j){accounts=a;pw=p;jwt=j;}
 record Login(@NotBlank @Email @Size(max=160) String email,@NotBlank @Size(max=100) String password){}
 record User(String email,String name,String role,String division,String assignedRoleCode){}
 static User view(Account a){return new User(a.email,a.name,a.accessRole,a.division,a.assignedRoleCode);}
 record AccessAccount(String role,String email,String password,String scope){}
 @GetMapping("/access-options") Map<String,Object> accessOptions(){
  List<AccessAccount> available=sampleAccounts?List.of(
   new AccessAccount("Administrator","admin@example.com","ChangeMe123!","All divisions"),
   new AccessAccount("Division Head","head@example.com","ChangeMe123!","Sales"),
   new AccessAccount("Coordinator","editor@example.com","ChangeMe123!","Sales"),
   new AccessAccount("Management","management@example.com","ChangeMe123!","Company-wide reporting"),
   new AccessAccount("Employee","viewer@example.com","ChangeMe123!","Assigned R&R: RR-002")):List.of();
  return Map.of("sampleWorkspace",sampleAccounts,"publicAccess",publicAccess,"accounts",available);
 }
 @PostMapping("/login") Map<String,Object> login(@Valid @RequestBody Login l){
   Account a=accounts.findByEmail(l.email().trim().toLowerCase(Locale.ROOT)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"));
   if (!pw.matches(l.password(),a.passwordHash)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
   Instant now=Instant.now();
   var claims=JwtClaimsSet.builder().issuer("rr360").subject(a.email).issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
   String token=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
   return Map.of("token",token,"user",view(a));
 }
 @GetMapping("/me") User me(Authentication auth){return view(accounts.findByEmail(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED)));}
}
