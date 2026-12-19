package press.folio;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService accounts(Shoppers shoppers) {
        return handle -> shoppers.findById(handle)
            .filter(s -> s.passwordHash != null)
            .map(s -> User.withUsername(s.handle).password(s.passwordHash).roles("SHOPPER").build())
            .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Guests can shop. Spring Security owns the authenticated principal and CSRF checks.
        return http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .formLogin(login -> login.loginProcessingUrl("/api/login")
                .successHandler((req, res, auth) -> res.setStatus(204))
                .failureHandler((req, res, error) -> res.setStatus(401)))
            .logout(logout -> logout.logoutUrl("/api/logout")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
            .build();
    }
}
