package com.coffeemachine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManutencaoRequest {

    @NotNull(message = "O indicador de manutenção é obrigatório")
    @Schema(description = "Indica se a máquina deve entrar (true) ou sair (false) do estado de manutenção", example = "true")
    private Boolean ativo;
}
