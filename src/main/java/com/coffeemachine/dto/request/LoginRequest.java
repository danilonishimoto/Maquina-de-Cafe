package com.coffeemachine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "O usuário é obrigatório")
    @Schema(description = "Nome de usuário do operador", example = "operador")
    private String usuario;

    @NotBlank(message = "A senha é obrigatória")
    @Schema(description = "Senha de acesso do operador", example = "123456")
    private String senha;
}
