package com.typem.server.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 액세스 토큰으로 사용자를 인증하는 필터의 뼈대.
 *
 * <p>아직 토큰을 검증하지 않으므로 모든 요청이 비로그인 상태로 처리된다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // TODO: 로그인 기능을 만들 때 Authorization 헤더의 토큰을 검증하고 SecurityContext에 인증 정보를 저장한다.
        filterChain.doFilter(request, response);
    }
}
