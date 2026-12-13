package com.coffeemachine.service;

import com.coffeemachine.dto.request.LoginRequest;
import com.coffeemachine.dto.response.LoginResponse;
import com.coffeemachine.exception.NaoAutorizadoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final String operadorUsuario;
    private final String operadorSenha;
    private final Set<String> tokensAtivos = ConcurrentHashMap.newKeySet();

    public AuthService(
            @Value("${OPERATOR_USER:admin}") String operadorUsuario,
            @Value("${OPERATOR_PASSWORD:admin123}") String operadorSenha) {
        this.operadorUsuario = operadorUsuario;
        this.operadorSenha = operadorSenha;
    }

    public LoginResponse autenticar(LoginRequest request) {
        if (request == null
                || !operadorUsuario.equals(request.getUsuario())
                || !operadorSenha.equals(request.getSenha())) {
            throw new NaoAutorizadoException("Usuário ou senha inválidos.");
        }

        String token = UUID.randomUUID().toString();
        tokensAtivos.add(token);

        return LoginResponse.builder()
                .token(token)
                .tipo("Bearer")
                .build();
    }

    public void validarToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(PREFIXO_BEARER)) {
            throw new NaoAutorizadoException("Token de autenticação ausente ou inválido.");
        }

        String token = authorizationHeader.substring(PREFIXO_BEARER.length()).trim();
        if (token.isEmpty() || !tokensAtivos.contains(token)) {
            throw new NaoAutorizadoException("Token de autenticação inválido ou expirado.");
        }
    }
}
