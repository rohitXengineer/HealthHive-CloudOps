package klu;

import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class Access {
    @Bean
    UserDetailsService accounts(@Value("${ADMIN_EMAIL}") String email,
                                @Value("${ADMIN_BCRYPT}") String hash) {
        if (email.isBlank() || !hash.startsWith("$2") || hash.length() != 60)
            throw new IllegalArgumentException("Set ADMIN_EMAIL and ADMIN_BCRYPT");
        return new InMemoryUserDetailsManager(
            User.withUsername(email).password("{bcrypt}" + hash).roles("ADMIN").build());
    }

    @Bean
    SecurityFilterChain filter(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a
                .requestMatchers("/api/csrf", "/health", "/", "/index.html", "/assets/**", "/vite.svg").permitAll()
                .requestMatchers("/api/**").hasRole("ADMIN").anyRequest().denyAll())
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,err) -> res.setStatus(401)))
            .formLogin(f -> f.loginProcessingUrl("/api/auth/login").usernameParameter("email")
                .successHandler((req,res,auth) -> res.setStatus(204))
                .failureHandler((req,res,err) -> res.setStatus(401)).permitAll())
            .logout(l -> l.logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .build();
    }
}
