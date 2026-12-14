package com.coffeemachine.entity;

import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.CapacidadeExcedidaException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.exception.CreditoInsuficienteException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EntityDomainTest {

    @Test
    void deveAtualizarPrecoQuandoValorEhValido() {
        Cardapio cardapio = Cardapio.builder().preco(new BigDecimal("4.00")).build();

        cardapio.atualizaPreco(new BigDecimal("5.50"));

        assertEquals(new BigDecimal("5.50"), cardapio.getPreco());
    }

    @Test
    void deveLancarBusinessExceptionAoAtualizarPrecoComValorNuloOuNaoPositivo() {
        Cardapio cardapio = Cardapio.builder().preco(new BigDecimal("4.00")).build();

        assertThrows(BusinessException.class, () -> cardapio.atualizaPreco(null));
        assertThrows(BusinessException.class, () -> cardapio.atualizaPreco(BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> cardapio.atualizaPreco(new BigDecimal("-1.00")));
        assertEquals(new BigDecimal("4.00"), cardapio.getPreco());
    }

    @Test
    void deveLancarBusinessExceptionAoAdicionarCreditoInvalidoOuAcimaDoLimite() {
        MaquinaStatus maquina = MaquinaStatus.builder()
                .estado(EstadoMaquina.PRONTA)
                .creditoAtual(new BigDecimal("45.00"))
                .build();

        assertThrows(BusinessException.class, () -> maquina.adicionarCredito(null));
        assertThrows(BusinessException.class, () -> maquina.adicionarCredito(new BigDecimal("3.00")));
        assertThrows(BusinessException.class, () -> maquina.adicionarCredito(new BigDecimal("10.00")));
        assertEquals(new BigDecimal("45.00"), maquina.getCreditoAtual());
    }

    @Test
    void deveLancarExcecaoAoDebitarCreditoInvalidoOuInsuficiente() {
        MaquinaStatus maquina = MaquinaStatus.builder()
                .estado(EstadoMaquina.PRONTA)
                .creditoAtual(new BigDecimal("5.00"))
                .build();

        assertThrows(BusinessException.class, () -> maquina.debitarCredito(null));
        assertThrows(BusinessException.class, () -> maquina.debitarCredito(BigDecimal.ZERO));
        assertThrows(CreditoInsuficienteException.class, () -> maquina.debitarCredito(new BigDecimal("6.00")));
        assertEquals(new BigDecimal("5.00"), maquina.getCreditoAtual());
    }

    @Test
    void deveLancarConflitoOperacaoExceptionAoRealizarLimpezaForaDeManutencao() {
        MaquinaStatus maquina = MaquinaStatus.builder()
                .estado(EstadoMaquina.PRONTA)
                .preparosDesdeUltimaLimpeza(15)
                .build();

        assertThrows(ConflitoOperacaoException.class, maquina::realizarLimpeza);
        assertEquals(15, maquina.getPreparosDesdeUltimaLimpeza());
    }

    @Test
    void deveLancarExcecoesAoReabastecerEstoqueComValorInvalidoOuAcimaDaCapacidade() {
        Estoque estoque = Estoque.builder()
                .item("AGUA")
                .quantidadeAtual(1800)
                .capacidadeMaxima(2000)
                .limiar(400)
                .build();

        assertThrows(BusinessException.class, () -> estoque.reabastecer(0));
        assertThrows(BusinessException.class, () -> estoque.reabastecer(-10));
        assertThrows(CapacidadeExcedidaException.class, () -> estoque.reabastecer(300));
        assertEquals(1800, estoque.getQuantidadeAtual());
    }
}
