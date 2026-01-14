package com.ife.filestorage.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Autowired
    private JwtFilter jwtFilter;



    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/**")
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                    "/api/files/**",
                    "/api/folders/**",
                    "/api/analytics/**"
                ).hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                .requestMatchers(
                "/api/auth/**"
                ).permitAll()
                
               


                .anyRequest().authenticated()
                
            )
            
            .cors(cors -> {})
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
            

    return http.build();
    }

}
