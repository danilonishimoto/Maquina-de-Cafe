package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstoqueResponse {

    @Schema(description = "Lista dos reservatórios e seus respectivos níveis de estoque")
    private List<EstoqueItemResponse> reservatorios;
}
