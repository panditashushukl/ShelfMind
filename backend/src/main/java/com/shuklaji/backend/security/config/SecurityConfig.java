package com.shuklaji.backend.security.config;

import com.shuklaji.backend.security.filter.IndexTokenFilter;
import com.shuklaji.backend.security.filter.JwtAuthFilter;
import com.shuklaji.backend.security.filter.McpTokenFilter;
import com.shuklaji.backend.security.service.UserDetailsServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@Slf4j
public class SecurityConfig {

    private final Oauth2Properties oauth2Properties;

    public SecurityConfig(Oauth2Properties oauth2Properties) {
        this.oauth2Properties = oauth2Properties;
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter() {
        return new JwtAuthFilter();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   @Value("${index.api-token:}") String indexApiToken,
                                                   @Value("${mcp.api-token:}") String mcpApiToken,
                                                   @Value("${mcp.rate-limit-per-minute:60}") int mcpRateLimitPerMinute) throws Exception {
        http
                .cors(withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                // Allow same-origin framing so ShelfMind's embedded Digital PDF Reading Room iframe renders safely
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .authorizeHttpRequests(auth -> {
                    // Auth endpoints
                    auth.requestMatchers("/api/v1/auth/signin", "/api/v1/auth/signup", "/api/v1/auth/refresh", "/api/v1/auth/refreshToken").permitAll();
                    auth.requestMatchers("/api/v1/auth/me", "/api/v1/auth", "/api/v1/auth/profile").hasAuthority("USER");

                    // Book endpoints - owned/private first, then public read, protected write
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/books/mine").hasAuthority("USER");
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/books/**").permitAll();
                    auth.requestMatchers(HttpMethod.HEAD, "/api/v1/books/**").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/books", "/api/v1/books/*/pdf").hasAuthority("USER");
                    auth.requestMatchers(HttpMethod.PUT, "/api/v1/books/**").hasAuthority("USER");
                    auth.requestMatchers(HttpMethod.DELETE, "/api/v1/books/**").hasAuthority("USER");

                    // Bookmarks - private user shelf
                    auth.requestMatchers("/api/v1/bookmarks/**").hasAuthority("USER");

                    // Comments - public read, protected write
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/comments/**").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/comments/**").hasAuthority("USER");

                    // Ratings - public read, protected write
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/ratings/**").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/ratings/**").hasAuthority("USER");

                    // Borrows - protected
                    auth.requestMatchers("/api/v1/borrows/**").hasAuthority("USER");

                    // Health & version
                    auth.requestMatchers("/actuator/health", "/actuator/health/**", "/api/v1/version").permitAll();

                    // OpenAPI
                    auth.requestMatchers("/swagger-ui/**", "/api-docs/**", "/v3/api-docs/**", "/swagger-resources/**", "/swagger-ui.html").permitAll();

                    // AI streaming public (rate-limited per IP)
                    auth.requestMatchers("/api/v1/ai/books/ask/stream").permitAll();

                    // AI protected endpoints
                    auth.requestMatchers("/api/v1/ai/books/ask/**").hasAuthority("USER");
                    auth.requestMatchers("/api/v1/ai/books/remaining").hasAuthority("USER");
                    auth.requestMatchers("/api/v1/ai/books/index").hasAuthority("USER");

                    // Other AI endpoints (semantic search, qdrant health)
                    auth.requestMatchers("/api/v1/ai/**").permitAll();

                    // Feature flags
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/features").permitAll();

                    // MCP server: dedicated static bearer token
                    auth.requestMatchers("/mcp", "/mcp/**").hasAuthority(McpTokenFilter.AUTHORITY);

                    // GitHub OAuth (if enabled)
                    if (oauth2Properties.isEnabled()) {
                        auth.requestMatchers("/api/v1/github/**").permitAll();
                    }

                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        request -> request.getRequestURI().startsWith("/api/") || McpTokenFilter.isMcpPath(request.getRequestURI())))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new IndexTokenFilter(indexApiToken), JwtAuthFilter.class)
                .addFilterBefore(new McpTokenFilter(mcpApiToken, mcpRateLimitPerMinute), JwtAuthFilter.class);

        if (oauth2Properties.isEnabled()) {
            log.info("OAuth2 authentication enabled");
            http
                    .oauth2Login(Customizer.withDefaults())
                    .formLogin(Customizer.withDefaults());
        }

        return http.build();
    }

    @Bean
    public UserDetailsServiceImpl userDetailsServiceImpl() {
        return new UserDetailsServiceImpl();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
