package com.coffeemachine.entity;

import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.exception.CreditoInsuficienteException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name="maquina_status")
public class MaquinaStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "estado")
    @Enumerated(EnumType.STRING)
    private EstadoMaquina estado;

    @Column(name = "credito_atual")
    private BigDecimal creditoAtual;

    @Column(name = "preparos_desde_ultima_limpeza")
    private Integer preparosDesdeUltimaLimpeza;

    @Column(name = "pedido_atual_id")
    private Long pedidoAtualId;

    private static final Set<BigDecimal> valoresAceitos = Set.of(
            new BigDecimal("0.50"), new BigDecimal("1.00"), new BigDecimal("2.00"),
            new BigDecimal("5.00"), new BigDecimal("10.00"), new BigDecimal("20.00")
    );

    private static final int LIMITE_PREPAROS_LIMPEZA = 30;

    public void adicionarCredito(BigDecimal valor) {
        if (valor == null || valoresAceitos.stream().noneMatch(v -> v.compareTo(valor) == 0)) {
            throw new BusinessException(
                    "Valor de crédito inválido. Valores aceitos: 0.50, 1.00, 2.00, 5.00, 10.00 e 20.00."
            );
        }

        BigDecimal limiteMaximo = new BigDecimal("50.00");

        if (creditoAtual.add(valor).compareTo(limiteMaximo) > 0) {
            throw new BusinessException("O crédito acumulado não pode ultrapassar R$ 50,00.");
        }

        creditoAtual = creditoAtual.add(valor);
    }

    public void debitarCredito(BigDecimal valor) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O valor para débito deve ser maior que zero.");
        }

        if (creditoAtual == null || creditoAtual.subtract(valor).compareTo(BigDecimal.ZERO) < 0) {
            throw new CreditoInsuficienteException("Crédito insuficiente para realizar o pedido.");
        }

        creditoAtual = creditoAtual.subtract(valor);
    }

    public void zerarCredito() {
        creditoAtual = BigDecimal.ZERO;
    }

    public void registrarPreparoConcluido() {
        this.preparosDesdeUltimaLimpeza++;
        this.pedidoAtualId = null;

        if (this.preparosDesdeUltimaLimpeza >= LIMITE_PREPAROS_LIMPEZA) {
            this.estado = EstadoMaquina.AGUARDANDO_LIMPEZA;
        } else {
            this.estado = EstadoMaquina.PRONTA;
        }
    }

    public void realizarLimpeza() {
        if (this.estado != EstadoMaquina.MANUTENCAO) {
            throw new ConflitoOperacaoException("A limpeza só pode ser registrada com a máquina em MANUTENCAO.");
        }
        this.preparosDesdeUltimaLimpeza = 0;
    }

    public void sairManutencao() {
        if (this.preparosDesdeUltimaLimpeza >= LIMITE_PREPAROS_LIMPEZA) {
            this.estado = EstadoMaquina.AGUARDANDO_LIMPEZA;
        } else {
            this.estado = EstadoMaquina.PRONTA;
        }
    }
}