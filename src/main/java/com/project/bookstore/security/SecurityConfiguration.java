package com.project.bookstore.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import static com.project.bookstore.security.RoleName.ROLE_ADMIN;
import static org.springframework.http.HttpMethod.*;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration  {
    private final UserSecurityService userSecurityService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthenticationSuccessHandler loginSuccessHandler;

    public SecurityConfiguration(UserSecurityService userSecurityService, BCryptPasswordEncoder passwordEncoder,
                                 AuthenticationSuccessHandler loginSuccessHandler) {
        this.userSecurityService = userSecurityService;
        this.passwordEncoder = passwordEncoder;
        this.loginSuccessHandler = loginSuccessHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/registration**",
                                "/js/**",
                                "/css/**",
                                "/img/**",
                                "/swagger-ui/**",
                                "/v3/api-docs/**").permitAll()
                        .requestMatchers(GET, "/api/books/**").permitAll()
                        .requestMatchers(POST, "/api/books/**").hasAuthority(ROLE_ADMIN)
                        .requestMatchers(PUT, "/api/books/**").hasAuthority(ROLE_ADMIN)
                        .requestMatchers(DELETE, "/api/books/**").hasAuthority(ROLE_ADMIN)
                        .requestMatchers("/admin/**").hasAuthority(ROLE_ADMIN)
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll()
                        .successHandler(loginSuccessHandler))
                .logout(logout -> logout
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        final var auth = new DaoAuthenticationProvider();
        auth.setUserDetailsService(userSecurityService);
        auth.setPasswordEncoder(passwordEncoder);
        return auth;
    }
}
