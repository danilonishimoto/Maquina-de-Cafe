package com.coffeemachine.controller;

import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.Estoque;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.entity.enums.ItemEstoque;
import com.coffeemachine.repository.CardapioRepository;
import com.coffeemachine.repository.EstoqueRepository;
import com.coffeemachine.repository.MaquinaStatusRepository;
import com.coffeemachine.repository.PedidoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OperadorControllerIT {

    private static final Map<String, Integer> CAPACIDADES_INICIAIS = Map.of(
            ItemEstoque.AGUA.name(), 2000,
            ItemEstoque.CAFE.name(), 500,
            ItemEstoque.LEITE.name(), 1000,
            ItemEstoque.CHOCOLATE.name(), 400,
            ItemEstoque.ACUCAR.name(), 300,
            ItemEstoque.COPOS.name(), 50
    );

    private static final Map<String, BigDecimal> PRECOS_INICIAIS = Map.of(
            "Café expresso", new BigDecimal("4.00"),
            "Café longo", new BigDecimal("4.50"),
            "Café com leite", new BigDecimal("6.00"),
            "Cappuccino", new BigDecimal("6.50"),
            "Chocolate quente", new BigDecimal("7.00")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CardapioRepository cardapioRepository;

    @Autowired
    private EstoqueRepository estoqueRepository;

    @Autowired
    private MaquinaStatusRepository maquinaStatusRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Value("${OPERATOR_USER:admin}")
    private String operadorUsuario;

    @Value("${OPERATOR_PASSWORD:admin123}")
    private String operadorSenha;

    private Long bebidaId;

    @BeforeEach
    void setUp() {
        restaurarEstadoPadrao();
        bebidaId = cardapioRepository.findAllByOrderByIdAsc().getFirst().getId();
    }

    @AfterAll
    void tearDown() {
        restaurarEstadoPadrao();
    }

    private void restaurarEstadoPadrao() {
        MaquinaStatus maquina = maquinaStatusRepository.findById(1L).orElseThrow();
        maquina.setEstado(EstadoMaquina.PRONTA);
        maquina.setCreditoAtual(BigDecimal.ZERO.setScale(2));
        maquina.setPreparosDesdeUltimaLimpeza(0);
        maquina.setPedidoAtualId(null);
        maquinaStatusRepository.save(maquina);

        pedidoRepository.deleteAll();

        List<Estoque> estoques = estoqueRepository.findAll();
        for (Estoque estoque : estoques) {
            Integer capacidade = CAPACIDADES_INICIAIS.get(estoque.getItem());
            if (capacidade != null) {
                estoque.setQuantidadeAtual(capacidade);
            }
        }
        estoqueRepository.saveAll(estoques);

        List<Cardapio> cardapios = cardapioRepository.findAll();
        for (Cardapio item : cardapios) {
            BigDecimal precoOriginal = PRECOS_INICIAIS.get(item.getBebida());
            if (precoOriginal != null) {
                item.setPreco(precoOriginal);
            }
        }
        cardapioRepository.saveAll(cardapios);
    }

    @Test
    void deveBloquearAcessoSemTokenOuComTokenInvalido() throws Exception {
        mockMvc.perform(get("/operador/estoque"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/operador/estoque")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/operador/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"usuario\": \"%s\", \"senha\": \"errada\"}", operadorUsuario)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveExecutarFluxoCompletoAutenticadoDoOperador() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/operador/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"usuario\": \"%s\", \"senha\": \"%s\"}", operadorUsuario, operadorSenha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asText();
        String bearer = "Bearer " + token;

        mockMvc.perform(get("/operador/estoque")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservatorios.length()").value(6));

        mockMvc.perform(post("/operador/estoque/reabastecer")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"item\": \"AGUA\", \"quantidade\": 100}"))
                .andExpect(status().isConflict());

        Estoque agua = estoqueRepository.findByItem(ItemEstoque.AGUA.name()).orElseThrow();
        agua.setQuantidadeAtual(1500);
        estoqueRepository.save(agua);

        mockMvc.perform(post("/operador/manutencao")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("MANUTENCAO"));

        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 1}", bebidaId)))
                .andExpect(status().isServiceUnavailable());

        mockMvc.perform(post("/operador/estoque/reabastecer")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"item\": \"AGUA\", \"quantidade\": 500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atual").value(2000));

        mockMvc.perform(post("/operador/estoque/reabastecer")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"item\": \"AGUA\", \"quantidade\": 1}"))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/operador/limpeza")
                        .header("Authorization", bearer))
                .andExpect(status().isOk());

        mockMvc.perform(put("/operador/produtos/{id}/preco", bebidaId)
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"novoPreco\": 5.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(5.50));

        mockMvc.perform(put("/operador/produtos/{id}/preco", bebidaId)
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"novoPreco\": 0.00}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/operador/manutencao")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PRONTA"));

        mockMvc.perform(get("/operador/relatorio")
                        .header("Authorization", bearer)
                        .param("inicio", "2026-01-01T00:00:00")
                        .param("fim", "2026-12-31T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeTotalVendida").value(0));
    }
}
