package com.coffeemachine.config;

import com.coffeemachine.exception.NaoAutorizadoException;
import com.coffeemachine.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Component
@RequiredArgsConstructor
public class OperatorAuthInterceptor implements HandlerInterceptor, WebMvcConfigurer {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final AuthService authService;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/operador/**")
                .excludePathPatterns("/operador/login");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith(PREFIXO_BEARER)) {
            throw new NaoAutorizadoException("Token de autenticação ausente ou inválido.");
        }

        String token = authorizationHeader.substring(PREFIXO_BEARER.length()).trim();
        if (token.isEmpty()) {
            throw new NaoAutorizadoException("Token de autenticação ausente ou inválido.");
        }

        authService.validarToken(authorizationHeader);
        return true;
    }
}
