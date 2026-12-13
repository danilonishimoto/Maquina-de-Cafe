package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErroResponse {

    @Schema(description = "Código textual identificador do erro", example = "CREDITO_INSUFICIENTE")
    private String erro;

    @Schema(description = "Descrição detalhada do erro ocorrido", example = "Crédito insuficiente para preparar a bebida selecionada.")
    private String mensagem;
}
