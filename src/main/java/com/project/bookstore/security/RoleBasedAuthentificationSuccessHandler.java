package com.project.bookstore.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;

import static com.project.bookstore.security.RoleName.ROLE_ADMIN;

@Component
public class RoleBasedAuthentificationSuccessHandler implements AuthenticationSuccessHandler {
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        if (authentication.getAuthorities().stream().anyMatch(a -> Objects.equals(a.getAuthority(), ROLE_ADMIN))) {
            response.sendRedirect("/admin");
        } else {
            response.sendRedirect("/");
        }
    }
}
