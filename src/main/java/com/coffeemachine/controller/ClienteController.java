package com.coffeemachine.controller;

import com.coffeemachine.dto.request.CreditoRequest;
import com.coffeemachine.dto.request.PedidoRequest;
import com.coffeemachine.dto.response.CardapioResponse;
import com.coffeemachine.dto.response.CreditoResponse;
import com.coffeemachine.dto.response.ErroResponse;
import com.coffeemachine.dto.response.PedidoResponse;
import com.coffeemachine.dto.response.StatusMaquinaResponse;
import com.coffeemachine.dto.response.TrocoResponse;
import com.coffeemachine.service.CardapioService;
import com.coffeemachine.service.MaquinaService;
import com.coffeemachine.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "1. Cliente", description = "Operações públicas do painel da máquina: cardápio, crédito, pedidos e troco")
public class ClienteController {

    private final CardapioService cardapioService;
    private final MaquinaService maquinaService;
    private final PedidoService pedidoService;

    @GetMapping("/produtos")
    @Operation(summary = "Listar cardápio", description = "Retorna todas as bebidas do cardápio com preço e disponibilidade atual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cardápio listado com sucesso")
    })
    public ResponseEntity<List<CardapioResponse>> listarProdutos() {
        return ResponseEntity.ok(cardapioService.listarCardapio());
    }

    @GetMapping("/status")
    @Operation(summary = "Consultar status da máquina", description = "Retorna o estado operacional atual da máquina e o crédito disponível.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status consultado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Status da máquina não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<StatusMaquinaResponse> consultarStatus() {
        return ResponseEntity.ok(maquinaService.consultarStatus());
    }

    @PostMapping("/credito")
    @Operation(summary = "Inserir crédito", description = "Adiciona um valor monetário válido ao saldo disponível na máquina (máximo R$ 50,00).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Crédito inserido com sucesso"),
            @ApiResponse(responseCode = "400", description = "Valor inválido ou limite máximo de crédito excedido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<CreditoResponse> inserirCredito(@Valid @RequestBody CreditoRequest request) {
        return ResponseEntity.ok(maquinaService.inserirCredito(request));
    }

    @PostMapping("/troco")
    @Operation(summary = "Devolver troco", description = "Devolve todo o crédito restante na máquina e zera o saldo atual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Troco devolvido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Status da máquina não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<TrocoResponse> devolverTroco() {
        return ResponseEntity.ok(maquinaService.devolverTroco());
    }

    @PostMapping("/pedidos")
    @Operation(summary = "Criar pedido", description = "Realiza um novo pedido de bebida com a quantidade de açúcar escolhida.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido criado e em preparo"),
            @ApiResponse(responseCode = "400", description = "Dados do pedido inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "402", description = "Crédito insuficiente para o pedido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Bebida não encontrada no cardápio",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "Máquina ocupada com outro preparo ou estoque insuficiente",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "503", description = "Máquina indisponível (manutenção ou aguardando limpeza)",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<PedidoResponse> criarPedido(@Valid @RequestBody PedidoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.criarPedido(request));
    }

    @GetMapping("/pedidos/{id}")
    @Operation(summary = "Consultar pedido", description = "Retorna os detalhes e o status atualizado de um pedido pelo ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido consultado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<PedidoResponse> consultarPedido(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.consultarPedido(id));
    }

    @PostMapping("/pedidos/{id}/cancelar")
    @Operation(summary = "Cancelar pedido", description = "Cancela um pedido em preparo e estorna o valor cobrado para o crédito da máquina.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido cancelado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "Pedido não pode ser cancelado no status atual",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<PedidoResponse> cancelarPedido(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.cancelarPedido(id));
    }
}
