package com.coffeemachine.dto.response;

import com.coffeemachine.entity.enums.ItemEstoque;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstoqueItemResponse {

    @Schema(description = "Identificador do item de estoque", example = "AGUA")
    private ItemEstoque item;

    @Schema(description = "Quantidade atual disponível no reservatório", example = "1600")
    private Integer atual;

    @Schema(description = "Capacidade máxima do reservatório", example = "2000")
    private Integer capacidade;

    @Schema(description = "Indica se o nível atual está abaixo do limiar configurado", example = "false")
    private Boolean nivelBaixo;
}
