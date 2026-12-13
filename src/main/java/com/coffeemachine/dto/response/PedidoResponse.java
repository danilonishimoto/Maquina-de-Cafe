package com.coffeemachine.dto.response;

import com.coffeemachine.entity.enums.StatusPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoResponse {

    @Schema(description = "Identificador único do pedido", example = "1")
    private Long id;

    @Schema(description = "Dados da bebida selecionada no cardápio")
    private CardapioResponse cardapio;

    @Schema(description = "Quantidade de porções de açúcar selecionada (0 a 3)", example = "1")
    private Integer acucar;

    @Schema(description = "Status atual do pedido", example = "EM_PREPARO")
    private StatusPedido status;

    @Schema(description = "Valor cobrado pelo pedido em reais", example = "6.50")
    private BigDecimal preco;

    @Schema(description = "Crédito restante na máquina após o pedido em reais", example = "3.50")
    private BigDecimal creditoRestante;

    @Schema(description = "Data e hora previstas para término do preparo", example = "2026-12-13T14:00:12")
    private LocalDateTime previsaoTermino;
}
