package com.typem.server.global.security;

import static com.typem.server.global.config.WebConfig.API_PREFIX;

import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.config.AppProperties;
import jakarta.servlet.DispatcherType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String[] DOCS_AND_HEALTH = {
        "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health"
    };

    private static final String[] PUBLIC_API = {
        API_PREFIX + "/auth/**",
        API_PREFIX + "/tests/**",
        API_PREFIX + "/results/**",
        API_PREFIX + "/majors/**"
    };

    private final AppProperties appProperties;
    private final SecurityErrorHandler securityErrorHandler;
    private final JwtProvider jwtProvider;
    private final UserRepository userRepository;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handler ->
                        handler.authenticationEntryPoint(securityErrorHandler)
                                .accessDeniedHandler(securityErrorHandler))
                // 위에서부터 먼저 맞는 규칙이 적용된다. 목록에 없는 경로는 로그인이 필요하다.
                .authorizeHttpRequests(auth ->
                        auth.dispatcherTypeMatchers(DispatcherType.ERROR)
                                .permitAll()
                                .requestMatchers(DOCS_AND_HEALTH)
                                .permitAll()
                                .requestMatchers(API_PREFIX + "/admin/**")
                                .hasRole("ADMIN")
                                .requestMatchers(
                                        API_PREFIX + "/users/me/**", API_PREFIX + "/auth/logout")
                                .authenticated()
                                .requestMatchers(PUBLIC_API)
                                .permitAll()
                                .anyRequest()
                                .authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtProvider, userRepository),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(appProperties.frontendUrl()));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
