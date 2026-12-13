package com.coffeemachine.dto.request;

import com.coffeemachine.entity.enums.ItemEstoque;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReabastecerRequest {

    @NotNull(message = "O item de estoque é obrigatório")
    @Schema(description = "Ingrediente ou insumo a ser reabastecido", example = "CAFE")
    private ItemEstoque item;

    @NotNull(message = "A quantidade para reabastecimento é obrigatória")
    @Positive(message = "A quantidade para reabastecimento deve ser positiva")
    @Schema(description = "Quantidade a ser adicionada ao reservatório", example = "200")
    private Integer quantidade;
}
