import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { ApiError } from '../services/api';
import { cardapioService } from '../services/cardapioService';
import { maquinaService } from '../services/maquinaService';
import { pedidoService } from '../services/pedidoService';
import { preparationAudio } from '../services/preparation/PreparationAudio';
import { BeverageIllustration } from './TouchscreenAssets';
import type {
  CardapioResponse,
  EstadoMaquina,
  PedidoResponse,
  StatusMaquinaResponse,
  TrocoResponse,
} from '../types/api';

type ScreenStep =
  | 'credit'
  | 'change_returned'
  | 'select'
  | 'customize'
  | 'preparing'
  | 'confirmed'
  | 'cancelled';

interface TouchscreenUIProps {
  onExit: () => void;
  onOrderCreated?: (pedido: PedidoResponse) => void;
}

const ESTADO_LABELS: Record<EstadoMaquina, string> = {
  PRONTA: 'Pronta',
  PREPARANDO: 'Preparando',
  AGUARDANDO_LIMPEZA: 'Limpeza',
  MANUTENCAO: 'Manutenção',
};

const QUICK_CREDIT_VALUES = [5, 10, 20];

function formatPrice(value: number): string {
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function getUnavailableMessage(estado: EstadoMaquina): string {
  switch (estado) {
    case 'PREPARANDO':
      return 'Máquina ocupada com outro preparo no momento.';
    case 'AGUARDANDO_LIMPEZA':
      return 'Máquina aguardando limpeza. Novos pedidos bloqueados.';
    case 'MANUTENCAO':
      return 'Máquina em manutenção. Novos pedidos indisponíveis.';
    default:
      return '';
  }
}

/**
 * Interactive touchscreen interface rendered directly over Display_Screen,
 * integrated with the Spring Boot REST API.
 */
export function TouchscreenUI({ onExit, onOrderCreated }: TouchscreenUIProps) {
  const [step, setStep] = useState<ScreenStep>('credit');
  const [cardapio, setCardapio] = useState<CardapioResponse[]>([]);
  const [maquinaStatus, setMaquinaStatus] = useState<StatusMaquinaResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [creditInput, setCreditInput] = useState('5.00');
  const [isAddingCredit, setIsAddingCredit] = useState(false);
  const [isRefunding, setIsRefunding] = useState(false);
  const [refundResult, setRefundResult] = useState<TrocoResponse | null>(null);
  const [creditFeedback, setCreditFeedback] = useState<{
    type: 'success' | 'error';
    text: string;
  } | null>(null);

  const [selectedBeverage, setSelectedBeverage] = useState<CardapioResponse | null>(null);
  const [sugarPortions, setSugarPortions] = useState<number>(1);

  const [actionError, setActionError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [activePedido, setActivePedido] = useState<PedidoResponse | null>(null);

  const loadInitialData = useCallback(async (signal?: AbortSignal) => {
    setIsLoading(true);
    setLoadError(null);
    try {
      const [produtos, status] = await Promise.all([
        cardapioService.listarProdutos(signal),
        maquinaService.consultarStatus(signal),
      ]);
      setCardapio(produtos);
      setMaquinaStatus(status);
    } catch (err) {
      if (err instanceof ApiError && err.code === 'CANCELADA') return;
      const msg =
        err instanceof ApiError
          ? err.message
          : 'Não foi possível carregar os dados da máquina.';
      setLoadError(msg);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    loadInitialData(controller.signal);
    return () => controller.abort();
  }, [loadInitialData]);

  // Poll GET /pedidos/{id} while an order is in EM_PREPARO
  useEffect(() => {
    if (step !== 'preparing' || !activePedido) return;

    let cancelled = false;
    const pollController = new AbortController();

    const poll = async () => {
      try {
        const updated = await pedidoService.consultarPedido(
          activePedido.id,
          pollController.signal
        );
        if (cancelled) return;
        setActivePedido(updated);
        setMaquinaStatus((prev) =>
          prev ? { ...prev, creditoAtual: updated.creditoRestante } : prev
        );

        if (updated.status === 'CONCLUIDO') {
          setStep('confirmed');
          loadInitialData().catch(() => {});
        } else if (updated.status === 'CANCELADO') {
          setStep('cancelled');
          loadInitialData().catch(() => {});
        }
      } catch (err) {
        if (cancelled) return;
        if (err instanceof ApiError && err.code === 'CANCELADA') return;
        setActionError(
          err instanceof ApiError
            ? err.message
            : 'Falha ao consultar o andamento do preparo.'
        );
      }
    };

    const intervalId = window.setInterval(poll, 1500);
    return () => {
      cancelled = true;
      pollController.abort();
      window.clearInterval(intervalId);
    };
  }, [step, activePedido?.id, loadInitialData]);

  const minBeveragePrice = useMemo(() => {
    const available = cardapio.filter((b) => b.disponivel);
    if (available.length === 0) return null;
    return Math.min(...available.map((b) => b.preco));
  }, [cardapio]);

  const handleAddCredit = async (e: FormEvent) => {
    e.preventDefault();
    if (isAddingCredit) return;

    const parsed = Number(creditInput.replace(',', '.'));
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setCreditFeedback({ type: 'error', text: 'Informe um valor positivo válido.' });
      return;
    }

    setCreditFeedback(null);
    setIsAddingCredit(true);
    try {
      const res = await maquinaService.inserirCredito(parsed);
      setMaquinaStatus((prev) => (prev ? { ...prev, creditoAtual: res.credito } : prev));
      setCreditFeedback({
        type: 'success',
        text: `Crédito adicionado! Saldo: ${formatPrice(res.credito)}.`,
      });
    } catch (err) {
      setCreditFeedback({
        type: 'error',
        text: err instanceof ApiError ? err.message : 'Erro ao adicionar crédito.',
      });
    } finally {
      setIsAddingCredit(false);
    }
  };

  const handleRefundChange = async () => {
    if (isRefunding || isAddingCredit || (maquinaStatus?.creditoAtual ?? 0) <= 0) return;

    setCreditFeedback(null);
    setIsRefunding(true);
    try {
      const res = await maquinaService.devolverTroco();
      setMaquinaStatus((prev) => (prev ? { ...prev, creditoAtual: res.credito } : prev));
      setRefundResult(res);
      setStep('change_returned');
    } catch (err) {
      setCreditFeedback({
        type: 'error',
        text:
          err instanceof ApiError
            ? err.message
            : 'Não foi possível devolver o troco.',
      });
    } finally {
      setIsRefunding(false);
    }
  };

  const handleContinueToCatalog = () => {
    setCreditFeedback(null);
    setActionError(null);
    setStep('select');
  };

  const handlePickBeverage = (beverage: CardapioResponse) => {
    if (!beverage.disponivel || maquinaStatus?.estado !== 'PRONTA') return;
    setActionError(null);
    setSelectedBeverage(beverage);
    setSugarPortions(1);
    setStep('customize');
  };

  const handleConfirmOrder = async () => {
    if (!selectedBeverage || isSubmitting) return;
    if (sugarPortions < 0 || sugarPortions > 3) {
      setActionError('A quantidade de açúcar deve estar entre 0 e 3 porções.');
      return;
    }

    setActionError(null);
    setIsSubmitting(true);
    preparationAudio.unlock();
    try {
      const pedido = await pedidoService.criarPedido({
        cardapioId: selectedBeverage.id,
        acucar: sugarPortions,
      });
      if (onOrderCreated) {
        onOrderCreated(pedido);
        return;
      }
      setActivePedido(pedido);
      setMaquinaStatus((prev) =>
        prev
          ? { ...prev, estado: 'PREPARANDO', creditoAtual: pedido.creditoRestante }
          : prev
      );
      setStep(pedido.status === 'CONCLUIDO' ? 'confirmed' : 'preparing');
    } catch (err) {
      setActionError(
        err instanceof ApiError ? err.message : 'Falha ao enviar o pedido para a máquina.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleCancelOrder = async () => {
    if (!activePedido || isSubmitting) return;
    setActionError(null);
    setIsSubmitting(true);
    try {
      const cancelled = await pedidoService.cancelarPedido(activePedido.id);
      setActivePedido(cancelled);
      setStep('cancelled');
      await loadInitialData();
    } catch (err) {
      setActionError(err instanceof ApiError ? err.message : 'Não foi possível cancelar.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleReset = () => {
    setActionError(null);
    setCreditFeedback(null);
    setRefundResult(null);
    setSelectedBeverage(null);
    setActivePedido(null);
    setSugarPortions(1);
    setStep('credit');
    loadInitialData();
  };

  const isMachineReady = maquinaStatus?.estado === 'PRONTA';
  const availableCount = cardapio.filter((b) => b.disponivel).length;
  const currentBalance = maquinaStatus?.creditoAtual ?? 0;
  const canContinueToCatalog =
    currentBalance > 0 && (minBeveragePrice === null || currentBalance >= minBeveragePrice);

  return (
    <div
      className="ts-screen"
      role="region"
      aria-label="Interface touchscreen da máquina de café"
      onPointerDown={(e) => e.stopPropagation()}
    >
      <div className="ts-topbar">
        <div className="ts-status-group">
          {maquinaStatus ? (
            <>
              <span
                className={`ts-status-pill ${isMachineReady ? 'is-ready' : 'is-busy'}`}
              >
                {ESTADO_LABELS[maquinaStatus.estado]}
              </span>
              <span className="ts-credit-pill" title="Saldo disponível">
                {formatPrice(maquinaStatus.creditoAtual)}
              </span>
            </>
          ) : (
            <h2 className="ts-title">Coffee Machine</h2>
          )}
        </div>
        <div className="ts-topbar-actions">
          {step === 'select' && (
            <button
              type="button"
              className="ts-exit-btn"
              onClick={() => {
                setCreditFeedback(null);
                setStep('credit');
              }}
            >
              Crédito
            </button>
          )}
          <button type="button" className="ts-exit-btn" onClick={onExit}>
            Voltar
          </button>
        </div>
      </div>

      {isLoading && (
        <div className="ts-center-state" role="status">
          <p className="ts-subtitle">Conectando à máquina...</p>
        </div>
      )}

      {!isLoading && loadError && (
        <div className="ts-center-state" role="alert">
          <p className="ts-error-text">{loadError}</p>
          <button
            type="button"
            className="ts-btn-primary"
            style={{ flex: 'none', padding: '0 14px' }}
            onClick={() => loadInitialData()}
          >
            Tentar novamente
          </button>
        </div>
      )}

      {!isLoading && !loadError && step === 'credit' && (
        <div key="credit" className="ts-body">
          <div className="ts-credit-header">
            <div>
              <p className="ts-credit-title">Adicione crédito para começar</p>
              <span className="ts-credit-sub">
                {minBeveragePrice !== null
                  ? `Mínimo para pedido: ${formatPrice(minBeveragePrice)}`
                  : 'Insira o valor desejado'}
              </span>
            </div>
            <div className="ts-balance-actions">
              <div className="ts-balance-box">
                <span className="ts-balance-label">Saldo</span>
                <strong className="ts-balance-value">{formatPrice(currentBalance)}</strong>
              </div>
              <button
                type="button"
                className="ts-refund-btn"
                disabled={currentBalance <= 0 || isRefunding || isAddingCredit}
                onClick={handleRefundChange}
                title="Devolver todo o crédito disponível"
              >
                <svg
                  width="10"
                  height="10"
                  viewBox="0 0 16 16"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  aria-hidden="true"
                >
                  <path d="M3 7H10.5a3 3 0 1 1 0 6H7" />
                  <path d="M5.5 4.5 3 7l2.5 2.5" />
                </svg>
                {isRefunding ? 'Devolvendo...' : 'Devolver troco'}
              </button>
            </div>
          </div>

          <form className="ts-credit-form" onSubmit={handleAddCredit}>
            <div className="ts-quick-row" role="group" aria-label="Valores rápidos">
              {QUICK_CREDIT_VALUES.map((val) => (
                <button
                  key={val}
                  type="button"
                  className={`ts-quick-btn ${Number(creditInput) === val ? 'is-selected' : ''}`}
                  disabled={isAddingCredit}
                  onClick={() => setCreditInput(val.toFixed(2))}
                >
                  R$ {val}
                </button>
              ))}
            </div>

            <div className="ts-credit-input-row">
              <input
                type="number"
                step="0.50"
                min="0.50"
                className="ts-credit-input"
                aria-label="Valor de crédito em reais"
                value={creditInput}
                onChange={(e) => setCreditInput(e.target.value)}
                disabled={isAddingCredit}
              />
              <button
                type="submit"
                className="ts-btn-secondary ts-add-credit-btn"
                disabled={isAddingCredit}
              >
                {isAddingCredit ? 'Enviando...' : 'Adicionar crédito'}
              </button>
            </div>
          </form>

          {creditFeedback && (
            <div
              className={
                creditFeedback.type === 'success' ? 'ts-banner-success' : 'ts-banner-error'
              }
            >
              {creditFeedback.text}
            </div>
          )}

            <button
              type="button"
              className="ts-btn-primary ts-continue-btn"
              disabled={!canContinueToCatalog || isRefunding}
              onClick={handleContinueToCatalog}
            >
              Continuar para bebidas
            </button>
          </div>
        )}

      {!isLoading && !loadError && step === 'change_returned' && refundResult && (
        <div key="change_returned" className="ts-body">
          <div className="ts-confirmed-box">
            <div className="ts-check-badge" aria-hidden="true">
              ✓
            </div>
            <p className="ts-confirmed-title">Troco devolvido!</p>
            <p className="ts-refund-amount">{formatPrice(refundResult.valorDevolvido)}</p>
            <p className="ts-confirmed-detail">Retire seu dinheiro.</p>
          </div>

          <div className="ts-actions">
            <button
              type="button"
              className="ts-btn-primary"
              onClick={() => {
                setRefundResult(null);
                setCreditFeedback(null);
                setStep('credit');
              }}
            >
              Continuar
            </button>
          </div>
        </div>
      )}

      {!isLoading && !loadError && step === 'select' && (
        <div key="select" className="ts-body">
          {maquinaStatus && !isMachineReady ? (
            <div className="ts-banner-warn" role="status">
              {getUnavailableMessage(maquinaStatus.estado)}
            </div>
          ) : availableCount === 0 ? (
            <div className="ts-banner-warn" role="status">
              Nenhuma bebida disponível no estoque atual.
            </div>
          ) : (
            <p className="ts-subtitle">Escolha sua bebida:</p>
          )}

          {actionError && <div className="ts-banner-error">{actionError}</div>}

          <div className="ts-beverage-list">
            {cardapio.map((bev) => {
              const disabled = !bev.disponivel || !isMachineReady;
              return (
                <button
                  key={bev.id}
                  type="button"
                  disabled={disabled}
                  className={`ts-beverage-btn ${disabled ? 'is-disabled' : ''}`}
                  onClick={() => handlePickBeverage(bev)}
                >
                  <span className="ts-beverage-media">
                    <BeverageIllustration nome={bev.nome} />
                  </span>
                  <span className="ts-beverage-info">
                    <span className="ts-beverage-name">{bev.nome}</span>
                    <span className="ts-beverage-price">
                      {bev.disponivel ? formatPrice(bev.preco) : 'Indisponível'}
                    </span>
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {!isLoading && !loadError && step === 'customize' && selectedBeverage && (
        <div key="customize" className="ts-body">
          <div className="ts-sugar-section">
            <span className="ts-label">
              {selectedBeverage.nome} · Açúcar (0 a 3 porções):
            </span>
            <div className="ts-sugar-grid" role="group" aria-label="Quantidade de açúcar">
              {[0, 1, 2, 3].map((portion) => (
                <button
                  key={portion}
                  type="button"
                  disabled={isSubmitting}
                  className={`ts-sugar-btn ${sugarPortions === portion ? 'is-active' : ''}`}
                  aria-pressed={sugarPortions === portion}
                  onClick={() => setSugarPortions(portion)}
                >
                  {portion}
                </button>
              ))}
            </div>
          </div>

          {actionError && <div className="ts-banner-error">{actionError}</div>}

          <div className="ts-summary-box">
            <div className="ts-summary-meta">
              <span>{selectedBeverage.nome}</span>
              <span className="ts-subtitle" style={{ margin: 0 }}>
                Açúcar: {sugarPortions} {sugarPortions === 1 ? 'porção' : 'porções'} ·{' '}
                {selectedBeverage.tempoPreparoSegundos}s
              </span>
            </div>
            <span className="ts-summary-price">{formatPrice(selectedBeverage.preco)}</span>
          </div>

          <div className="ts-actions">
            <button
              type="button"
              disabled={isSubmitting}
              className="ts-btn-secondary"
              onClick={() => {
                setActionError(null);
                setStep('select');
              }}
            >
              Trocar
            </button>
            <button
              type="button"
              disabled={isSubmitting}
              className="ts-btn-primary"
              onClick={handleConfirmOrder}
            >
              {isSubmitting ? 'Enviando...' : 'Confirmar'}
            </button>
          </div>
        </div>
      )}

      {!isLoading && !loadError && step === 'preparing' && activePedido && (
        <div key="preparing" className="ts-body">
          <div className="ts-confirmed-box">
            <div className="ts-spinner" aria-hidden="true" />
            <p className="ts-confirmed-title">
              Preparando {activePedido.cardapio.nome}...
            </p>
            <p className="ts-confirmed-detail">
              Pedido #{activePedido.id} · Açúcar: {activePedido.acucar} ·{' '}
              {activePedido.status}
            </p>
            {actionError && <div className="ts-banner-error">{actionError}</div>}
          </div>

          <div className="ts-actions">
            <button
              type="button"
              disabled={isSubmitting}
              className="ts-btn-secondary"
              onClick={handleCancelOrder}
            >
              {isSubmitting ? 'Cancelando...' : 'Cancelar pedido'}
            </button>
          </div>
        </div>
      )}

      {!isLoading && !loadError && step === 'confirmed' && activePedido && (
        <div key="confirmed" className="ts-body">
          <div className="ts-confirmed-box">
            <div className="ts-check-badge" aria-hidden="true">
              ✓
            </div>
            <p className="ts-confirmed-title">{activePedido.cardapio.nome} pronto!</p>
            <p className="ts-confirmed-detail">
              Pedido #{activePedido.id} · {formatPrice(activePedido.preco)} · Saldo:{' '}
              {formatPrice(activePedido.creditoRestante)}
            </p>
          </div>

          <div className="ts-actions">
            <button type="button" className="ts-btn-secondary" onClick={handleReset}>
              Novo pedido
            </button>
            <button type="button" className="ts-btn-primary" onClick={onExit}>
              Ver máquina
            </button>
          </div>
        </div>
      )}

      {!isLoading && !loadError && step === 'cancelled' && (
        <div key="cancelled" className="ts-body">
          <div className="ts-confirmed-box">
            <p className="ts-confirmed-title">Pedido cancelado</p>
            <p className="ts-confirmed-detail">
              Crédito estornado para o saldo da máquina.
            </p>
          </div>

          <div className="ts-actions">
            <button type="button" className="ts-btn-primary" onClick={handleReset}>
              Voltar ao início
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
