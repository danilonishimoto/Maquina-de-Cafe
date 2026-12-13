package com.coffeemachine.controller;

import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.Estoque;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.entity.enums.ItemEstoque;
import com.coffeemachine.repository.CardapioRepository;
import com.coffeemachine.repository.EstoqueRepository;
import com.coffeemachine.repository.MaquinaStatusRepository;
import com.coffeemachine.repository.PedidoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ClienteControllerIT {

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

    private Long cappuccinoId;
    private Long chocolateQuenteId;

    @BeforeEach
    void setUp() {
        restaurarEstadoPadrao();

        List<Cardapio> cardapio = cardapioRepository.findAllByOrderByIdAsc();
        cappuccinoId = cardapio.stream()
                .filter(c -> "Cappuccino".equals(c.getBebida()))
                .findFirst()
                .orElseThrow()
                .getId();
        chocolateQuenteId = cardapio.stream()
                .filter(c -> "Chocolate quente".equals(c.getBebida()))
                .findFirst()
                .orElseThrow()
                .getId();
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
    void deveExecutarFluxoCompletoDoCliente() throws Exception {
        mockMvc.perform(get("/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[*].nome", hasItem("Cappuccino")));

        mockMvc.perform(get("/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PRONTA"))
                .andExpect(jsonPath("$.creditoAtual").value(0.00));

        mockMvc.perform(post("/credito")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 10.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credito").value(10.00));

        MvcResult pedidoResult = mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 2}", cappuccinoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EM_PREPARO"))
                .andExpect(jsonPath("$.creditoRestante").value(3.50))
                .andReturn();

        JsonNode pedidoJson = objectMapper.readTree(pedidoResult.getResponse().getContentAsString());
        Long pedidoId = pedidoJson.get("id").asLong();

        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 1}", cappuccinoId)))
                .andExpect(status().isConflict());

        Pedido pedido = pedidoRepository.findById(pedidoId).orElseThrow();
        pedido.setPrevisaoTermino(LocalDateTime.now().minusSeconds(1));
        pedidoRepository.save(pedido);

        mockMvc.perform(get("/pedidos/{id}", pedidoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"));

        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 0}", chocolateQuenteId)))
                .andExpect(status().isPaymentRequired());

        mockMvc.perform(post("/troco"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorDevolvido").value(3.50))
                .andExpect(jsonPath("$.credito").value(0.00));
    }

    @Test
    void deveRetornarErrosHttpECancelarPedidoEmPreparo() throws Exception {
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardapioId\": 9999, \"acucar\": 1}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 4}", cappuccinoId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/credito")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 3.00}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/credito")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 10.00}"))
                .andExpect(status().isOk());

        MvcResult pedidoResult = mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"cardapioId\": %d, \"acucar\": 1}", cappuccinoId)))
                .andExpect(status().isCreated())
                .andReturn();

        Long pedidoId = objectMapper.readTree(pedidoResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/pedidos/{id}/cancelar", pedidoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.creditoRestante").value(10.00));

        Integer coposAposCancelamento = estoqueRepository.findByItem(ItemEstoque.COPOS.name())
                .orElseThrow()
                .getQuantidadeAtual();
        assertEquals(49, coposAposCancelamento);
    }
}
