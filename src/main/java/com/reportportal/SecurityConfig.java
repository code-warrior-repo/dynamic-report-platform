package com.reportportal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
class SecurityConfig {
 @Bean UserDetailsService users(@Value("${portal.admin-password}") String admin,@Value("${portal.user-password}") String user,@Value("${portal.production:false}") boolean production){if(production&&(admin.length()<16||user.length()<16||admin.equals(user)||admin.equals("admin-demo")||user.equals("user-demo")))throw new IllegalStateException("Production requires distinct passwords of at least 16 characters");var e=PasswordEncoderFactories.createDelegatingPasswordEncoder();return new InMemoryUserDetailsManager(User.withUsername("admin").password(e.encode(admin)).roles("ADMIN","USER").build(),User.withUsername("reporter").password(e.encode(user)).roles("USER").build());}
 @Bean SecurityFilterChain security(HttpSecurity h)throws Exception{return h.headers(x->x.contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self' https://cdn.jsdelivr.net 'unsafe-inline'; img-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'"))).authorizeHttpRequests(a->a.requestMatchers("/mock/**","/openapi/**","/app.js","/app.css").permitAll().requestMatchers("/admin/**","/api/admin/**").hasRole("ADMIN").anyRequest().authenticated()).csrf(c->c.ignoringRequestMatchers("/mock/**")).formLogin(f->f.defaultSuccessUrl("/",true)).logout(l->l.logoutSuccessUrl("/login")).build();}
}
