package com.coffeemachine.entity;

import com.coffeemachine.entity.enums.StatusPedido;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "cardapio_id", nullable = false)
    private Cardapio cardapio;

    @Column(name = "porcoes_acucar", nullable = false)
    private Integer porcoesAcucar;

    @Column(name = "valor_cobrado", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorCobrado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPedido status;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "previsao_termino", nullable = false)
    private LocalDateTime previsaoTermino;

    public boolean isFinalizadoNoTempo(LocalDateTime agora) {
        if (this.status != StatusPedido.EM_PREPARO || this.previsaoTermino == null) {
            return false;
        }
        return !agora.isBefore(this.previsaoTermino);
    }

    public void concluir() {
        this.status = StatusPedido.CONCLUIDO;
    }

    public void cancelar() {
        this.status = StatusPedido.CANCELADO;
    }
}