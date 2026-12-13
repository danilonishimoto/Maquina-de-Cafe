package com.coffeemachine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoRequest {

    @NotNull(message = "O ID da bebida no cardápio é obrigatório")
    @Schema(description = "ID da bebida no cardápio (1 a 5)", example = "4")
    private Long cardapioId;

    @NotNull(message = "A quantidade de açúcar é obrigatória")
    @Min(value = 0, message = "A quantidade de açúcar deve ser no mínimo 0")
    @Max(value = 3, message = "A quantidade de açúcar deve ser no máximo 3")
    @Schema(description = "Quantidade de porções de açúcar (0 a 3)", example = "1")
    private Integer acucar;
}
