package com.example.course.coursemanagement.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;
    private final JwtAuthFilter          jwtAuthFilter;

    // Đọc danh sách origin từ biến môi trường, mặc định localhost khi dev
    @Value("${app.cors.origins:http://localhost:5173}")
    private String corsOriginsRaw;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // ── Public (no token needed) ──
                        .requestMatchers("/api/auth/**").permitAll()
                        // Swagger UI
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/payment/vnpay-return").permitAll()
                        .requestMatchers("/api/payment/vnpay-ipn").permitAll()
                        .requestMatchers("/api/certificates/verify/**").permitAll()
                        .requestMatchers("/api/test/email/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reviews/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/leaderboard/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/courses/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/users/profile/*").permitAll()
                        .requestMatchers("/api/coupons/apply").authenticated()
                        .requestMatchers("/api/coupons/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/quizzes/*/attempts/reset").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.GET,    "/api/quizzes/lesson/*/attempts/admin").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST,   "/api/progress/admin/complete").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/progress/admin/complete").hasAnyRole("ADMIN","INSTRUCTOR")
                        // ── ADMIN only ──
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/notifications/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET,    "/api/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/users/**").hasRole("ADMIN")
                        // Profile & password: authenticated user tự update được
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/profile").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/password").authenticated()
                        // Các PUT khác (thông tin user): chỉ ADMIN
                        .requestMatchers(HttpMethod.PUT,    "/api/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/users/*/role").hasRole("ADMIN")
                        .requestMatchers("/api/users/*/ban").hasRole("ADMIN")
                        .requestMatchers("/api/users/*/unban").hasRole("ADMIN")
                        .requestMatchers("/api/users/*/downgrade").hasRole("ADMIN")
                        .requestMatchers("/api/grades/assign").hasRole("ADMIN")
                        .requestMatchers("/api/grades/calculate/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST,   "/api/quizzes").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.PUT,    "/api/quizzes/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/quizzes/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST,   "/api/quizzes/*/questions").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.PUT,    "/api/quizzes/questions/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/quizzes/questions/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers("/api/quizzes/admin/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers("/api/quizzes/*/admin/detail").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST,   "/api/courses").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.PUT,    "/api/courses/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/courses/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers("/api/certificates/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/payment/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/instructor-applications/**").hasRole("ADMIN")
                        // ── INSTRUCTOR ──
                        .requestMatchers("/api/instructor/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.GET,    "/api/sections/**").permitAll()
                        .requestMatchers(HttpMethod.POST,   "/api/sections/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.PUT,    "/api/sections/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/sections/**").hasAnyRole("ADMIN","INSTRUCTOR")
                        // ── Authenticated (any logged-in user) ──
                        .requestMatchers("/api/instructor-applications/**").authenticated()
                        .anyRequest().authenticated()
                )
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        // Hỗ trợ nhiều origin cách nhau bởi dấu phẩy
        // VD: CORS_ALLOWED_ORIGINS=http://localhost:5173,https://app.eduflow.com
        List<String> allowedOrigins = Arrays.asList(corsOriginsRaw.split(","));

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}