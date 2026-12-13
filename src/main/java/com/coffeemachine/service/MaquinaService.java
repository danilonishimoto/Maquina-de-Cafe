package com.coffeemachine.service;

import com.coffeemachine.dto.request.CreditoRequest;
import com.coffeemachine.dto.request.ManutencaoRequest;
import com.coffeemachine.dto.response.CreditoResponse;
import com.coffeemachine.dto.response.StatusMaquinaResponse;
import com.coffeemachine.dto.response.TrocoResponse;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import com.coffeemachine.repository.MaquinaStatusRepository;
import com.coffeemachine.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaquinaService {

    private static final Long MAQUINA_ID = 1L;
    private static final BigDecimal LIMITE_CREDITO_MAXIMO = new BigDecimal("50.00");
    private static final List<BigDecimal> VALORES_ACEITOS = List.of(
            new BigDecimal("0.50"),
            new BigDecimal("1.00"),
            new BigDecimal("2.00"),
            new BigDecimal("5.00"),
            new BigDecimal("10.00"),
            new BigDecimal("20.00")
    );

    private final MaquinaStatusRepository maquinaStatusRepository;
    private final PedidoRepository pedidoRepository;

    @Transactional
    public MaquinaStatus obterEstadoAtualizado() {
        MaquinaStatus maquina = buscarMaquinaStatus();

        if (maquina.getEstado() == EstadoMaquina.PREPARANDO && maquina.getPedidoAtualId() != null) {
            Pedido pedido = pedidoRepository.findById(maquina.getPedidoAtualId()).orElse(null);
            if (pedido != null && pedido.isFinalizadoNoTempo(LocalDateTime.now())) {
                pedido.concluir();
                pedidoRepository.save(pedido);

                maquina.registrarPreparoConcluido();
                maquina = maquinaStatusRepository.save(maquina);
            }
        }

        return maquina;
    }

    @Transactional
    public StatusMaquinaResponse consultarStatus() {
        MaquinaStatus maquina = obterEstadoAtualizado();
        return toStatusResponse(maquina);
    }

    @Transactional
    public CreditoResponse inserirCredito(CreditoRequest request) {
        MaquinaStatus maquina = obterEstadoAtualizado();

        if (request == null || request.getValor() == null) {
            throw new BusinessException("O valor do crédito é obrigatório.");
        }

        BigDecimal valorNormalizado = VALORES_ACEITOS.stream()
                .filter(v -> v.compareTo(request.getValor()) == 0)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "Valor de crédito inválido. Valores aceitos: 0.50, 1.00, 2.00, 5.00, 10.00 e 20.00."
                ));

        BigDecimal novoSaldo = maquina.getCreditoAtual().add(valorNormalizado);
        if (novoSaldo.compareTo(LIMITE_CREDITO_MAXIMO) > 0) {
            throw new BusinessException("O crédito acumulado não pode ultrapassar R$ 50,00.");
        }

        maquina.adicionarCredito(valorNormalizado);
        maquinaStatusRepository.save(maquina);

        return CreditoResponse.builder()
                .credito(formatarMoeda(maquina.getCreditoAtual()))
                .build();
    }

    @Transactional
    public TrocoResponse devolverTroco() {
        MaquinaStatus maquina = obterEstadoAtualizado();

        BigDecimal valorDevolvido = formatarMoeda(maquina.getCreditoAtual());
        maquina.zerarCredito();
        maquinaStatusRepository.save(maquina);

        return TrocoResponse.builder()
                .valorDevolvido(valorDevolvido)
                .credito(formatarMoeda(BigDecimal.ZERO))
                .build();
    }

    @Transactional
    public StatusMaquinaResponse alterarManutencao(ManutencaoRequest request) {
        if (request == null || request.getAtivo() == null) {
            throw new BusinessException("O indicador de manutenção é obrigatório.");
        }
        return request.getAtivo() ? entrarManutencao() : sairManutencao();
    }

    @Transactional
    public StatusMaquinaResponse entrarManutencao() {
        MaquinaStatus maquina = obterEstadoAtualizado();

        if (maquina.getEstado() != EstadoMaquina.PRONTA
                && maquina.getEstado() != EstadoMaquina.AGUARDANDO_LIMPEZA) {
            throw new ConflitoOperacaoException(
                    "Não é possível entrar em manutenção no estado atual: " + maquina.getEstado()
            );
        }

        maquina.setEstado(EstadoMaquina.MANUTENCAO);
        maquina = maquinaStatusRepository.save(maquina);

        return toStatusResponse(maquina);
    }

    @Transactional
    public StatusMaquinaResponse sairManutencao() {
        MaquinaStatus maquina = obterEstadoAtualizado();

        if (maquina.getEstado() != EstadoMaquina.MANUTENCAO) {
            throw new ConflitoOperacaoException("A máquina não está em modo de manutenção.");
        }

        maquina.sairManutencao();
        maquina = maquinaStatusRepository.save(maquina);

        return toStatusResponse(maquina);
    }

    @Transactional
    public StatusMaquinaResponse registrarLimpeza() {
        MaquinaStatus maquina = obterEstadoAtualizado();

        if (maquina.getEstado() != EstadoMaquina.MANUTENCAO) {
            throw new ConflitoOperacaoException(
                    "A limpeza só pode ser registrada com a máquina em MANUTENCAO."
            );
        }

        maquina.realizarLimpeza();
        maquina = maquinaStatusRepository.save(maquina);

        return toStatusResponse(maquina);
    }

    @Transactional
    public MaquinaStatus salvar(MaquinaStatus maquina) {
        return maquinaStatusRepository.save(maquina);
    }

    private MaquinaStatus buscarMaquinaStatus() {
        return maquinaStatusRepository.findById(MAQUINA_ID)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Registro de status da máquina não encontrado."
                ));
    }

    private StatusMaquinaResponse toStatusResponse(MaquinaStatus maquina) {
        return StatusMaquinaResponse.builder()
                .estado(maquina.getEstado())
                .creditoAtual(formatarMoeda(maquina.getCreditoAtual()))
                .build();
    }

    private BigDecimal formatarMoeda(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }
}
