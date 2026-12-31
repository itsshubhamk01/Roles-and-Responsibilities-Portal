package com.rr360;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.web.cors.*;
import java.util.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwords(){return new BCryptPasswordEncoder();}
 @Bean SecretKeySpec jwtKey(@Value("${app.jwt-secret}") String key,@Value("${app.sample-accounts}") boolean sampleAccounts,@Value("${app.public-access}") boolean publicAccess,@Value("${spring.datasource.url}") String jdbc){
   if(publicAccess && (!sampleAccounts || !(jdbc.startsWith("jdbc:h2:mem:rr_showcase") || jdbc.matches("jdbc:postgresql://[^/]+/rr_showcase(?:\\?.*)?")))) throw new IllegalStateException("Public access requires sample accounts and a dedicated rr_showcase database.");
   if(key.isBlank() && sampleAccounts && !publicAccess)key=java.util.UUID.randomUUID().toString()+java.util.UUID.randomUUID();
   if (key.length()<40 || ((!sampleAccounts || publicAccess) && key.startsWith("local-"))) throw new IllegalStateException("Configure a unique JWT_SECRET of at least 40 characters.");
   return new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256");
 }
 @Bean JwtEncoder jwtEncoder(SecretKeySpec key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
 @Bean JwtDecoder jwtDecoder(SecretKeySpec key){var d=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();d.setJwtValidator(JwtValidators.createDefaultWithIssuer("rr360"));return d;}
 @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-origin:}") String origin){
   var config=new CorsConfiguration();
   if(!origin.isBlank())config.setAllowedOrigins(List.of(origin));
   config.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
   config.setAllowedHeaders(List.of("Authorization","Content-Type"));
   config.setExposedHeaders(List.of("Content-Disposition"));
   config.setMaxAge(3600L);
   var source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/api/**",config);source.registerCorsConfiguration("/actuator/health/**",config);return source;
 }
 @Bean SecurityFilterChain security(HttpSecurity h) throws Exception {
  return h.cors(org.springframework.security.config.Customizer.withDefaults()).csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .authorizeHttpRequests(a->a.requestMatchers("/api/auth/login","/api/auth/access-options","/actuator/health","/actuator/health/readiness","/","/index.html","/assets/**","/pidilite-logo.webp","/favicon.ico","/role-import-template.xlsx").permitAll().anyRequest().authenticated())
    .oauth2ResourceServer(o->o.jwt(j->{})).build();
 }
}
