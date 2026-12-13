package com.coffeemachine.controller;

import com.coffeemachine.dto.request.AtualizarPrecoRequest;
import com.coffeemachine.dto.request.LoginRequest;
import com.coffeemachine.dto.request.ManutencaoRequest;
import com.coffeemachine.dto.request.ReabastecerRequest;
import com.coffeemachine.dto.response.CardapioResponse;
import com.coffeemachine.dto.response.ErroResponse;
import com.coffeemachine.dto.response.EstoqueItemResponse;
import com.coffeemachine.dto.response.EstoqueResponse;
import com.coffeemachine.dto.response.LoginResponse;
import com.coffeemachine.dto.response.RelatorioResponse;
import com.coffeemachine.dto.response.StatusMaquinaResponse;
import com.coffeemachine.service.AuthService;
import com.coffeemachine.service.CardapioService;
import com.coffeemachine.service.EstoqueService;
import com.coffeemachine.service.MaquinaService;
import com.coffeemachine.service.RelatorioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/operador")
@RequiredArgsConstructor
@Tag(name = "2. Operador", description = "Operações administrativas: login, estoque, preços, manutenção, limpeza e relatórios")
@SecurityRequirement(name = "bearerAuth")
public class OperadorController {

    private final AuthService authService;
    private final EstoqueService estoqueService;
    private final CardapioService cardapioService;
    private final MaquinaService maquinaService;
    private final RelatorioService relatorioService;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Autenticar operador", description = "Valida as credenciais do operador e retorna o token Bearer para acesso às rotas administrativas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticação realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados de login inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "401", description = "Usuário ou senha inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }

    @GetMapping("/estoque")
    @Operation(summary = "Consultar estoque", description = "Retorna a quantidade atual e capacidade máxima de cada reservatório da máquina.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estoque consultado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<EstoqueResponse> consultarEstoque() {
        return ResponseEntity.ok(estoqueService.consultarEstoque());
    }

    @PostMapping("/estoque/reabastecer")
    @Operation(summary = "Reabastecer estoque", description = "Adiciona quantidade a um reservatório de insumo com a máquina em modo de manutenção.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservatório reabastecido com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados de reabastecimento inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Reservatório não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "Máquina não está em modo de manutenção",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "422", description = "Capacidade máxima do reservatório excedida",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<EstoqueItemResponse> reabastecer(@Valid @RequestBody ReabastecerRequest request) {
        return ResponseEntity.ok(estoqueService.reabastecer(request));
    }

    @PutMapping("/produtos/{id}/preco")
    @Operation(summary = "Atualizar preço de bebida", description = "Atualiza o preço de uma bebida do cardápio pelo ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Preço atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Novo preço inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Bebida não encontrada no cardápio",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<CardapioResponse> atualizarPreco(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarPrecoRequest request) {
        return ResponseEntity.ok(cardapioService.atualizarPreco(id, request));
    }

    @PostMapping("/manutencao")
    @Operation(summary = "Alterar modo de manutenção", description = "Ativa ou desativa o modo de manutenção da máquina.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado de manutenção atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Indicador de manutenção inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Status da máquina não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "Transição de estado não permitida no estado atual",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<StatusMaquinaResponse> alterarManutencao(@Valid @RequestBody ManutencaoRequest request) {
        return ResponseEntity.ok(maquinaService.alterarManutencao(request));
    }

    @PostMapping("/limpeza")
    @Operation(summary = "Registrar limpeza", description = "Registra a conclusão da limpeza da máquina enquanto estiver em modo de manutenção.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Limpeza registrada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Status da máquina não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "Máquina não está em modo de manutenção",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<StatusMaquinaResponse> registrarLimpeza() {
        return ResponseEntity.ok(maquinaService.registrarLimpeza());
    }

    @GetMapping("/relatorio")
    @Operation(summary = "Gerar relatório de vendas", description = "Gera o relatório consolidado de vendas e faturamento no período informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Relatório gerado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de período ausentes ou inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<RelatorioResponse> gerarRelatorio(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return ResponseEntity.ok(relatorioService.gerarRelatorio(inicio, fim));
    }
}
