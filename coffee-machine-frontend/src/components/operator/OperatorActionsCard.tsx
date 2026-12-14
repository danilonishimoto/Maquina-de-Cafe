import { FormEvent, useState } from 'react';
import { ApiError } from '../../services/api';
import { operadorService } from '../../services/operadorService';
import type { EstadoMaquina, ItemEstoque, StatusMaquinaResponse } from '../../types/api';

interface OperatorActionsCardProps {
  token: string;
  status: StatusMaquinaResponse | null;
  onUnauthorized: () => void;
  onRefreshAll: () => Promise<void>;
}

type PendingConfirm = 'manutencao' | 'limpeza' | null;

const ESTADO_META: Record<EstadoMaquina, { label: string; cls: string }> = {
  PRONTA: { label: 'PRONTA', cls: 'is-ready' },
  PREPARANDO: { label: 'PREPARANDO', cls: 'is-busy' },
  AGUARDANDO_LIMPEZA: { label: 'AGUARDANDO_LIMPEZA', cls: 'is-warn' },
  MANUTENCAO: { label: 'MANUTENCAO', cls: 'is-maint' },
};

const ITEMS: { value: ItemEstoque; label: string }[] = [
  { value: 'AGUA', label: 'Água' },
  { value: 'CAFE', label: 'Café em grãos' },
  { value: 'LEITE', label: 'Leite' },
  { value: 'CHOCOLATE', label: 'Chocolate em pó' },
  { value: 'ACUCAR', label: 'Açúcar' },
  { value: 'COPOS', label: 'Copos' },
];

/**
 * Card 4: Administrative actions for Maintenance, Cleaning, and Restocking.
 */
export function OperatorActionsCard({
  token,
  status,
  onUnauthorized,
  onRefreshAll,
}: OperatorActionsCardProps) {
  const [pendingConfirm, setPendingConfirm] = useState<PendingConfirm>(null);
  const [refillItem, setRefillItem] = useState<ItemEstoque>('CAFE');
  const [refillQty, setRefillQty] = useState('100');
  const [isBusy, setIsBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null
  );

  const isMaintenance = status?.estado === 'MANUTENCAO';

  const handleApiError = (err: unknown, fallback: string) => {
    if (err instanceof ApiError && err.status === 401) {
      onUnauthorized();
      return;
    }
    setFeedback({
      type: 'error',
      text: err instanceof ApiError ? err.message : fallback,
    });
  };

  const executeMaintenance = async () => {
    if (isBusy) return;
    setIsBusy(true);
    setFeedback(null);
    try {
      const updated = await operadorService.alterarManutencao(token, !isMaintenance);
      setPendingConfirm(null);
      await onRefreshAll();
      setFeedback({
        type: 'success',
        text: `Estado atualizado para ${updated.estado}.`,
      });
    } catch (err) {
      handleApiError(err, 'Falha ao alterar modo de manutenção.');
    } finally {
      setIsBusy(false);
    }
  };

  const executeCleaning = async () => {
    if (isBusy) return;
    setIsBusy(true);
    setFeedback(null);
    try {
      const updated = await operadorService.registrarLimpeza(token);
      setPendingConfirm(null);
      await onRefreshAll();
      setFeedback({
        type: 'success',
        text: `Limpeza registrada. Estado atual: ${updated.estado}.`,
      });
    } catch (err) {
      handleApiError(err, 'Falha ao registrar limpeza.');
    } finally {
      setIsBusy(false);
    }
  };

  const handleRefill = async (e: FormEvent) => {
    e.preventDefault();
    if (isBusy) return;

    const qty = Number(refillQty);
    if (!Number.isInteger(qty) || qty <= 0) {
      setFeedback({ type: 'error', text: 'Informe uma quantidade inteira positiva.' });
      return;
    }

    setIsBusy(true);
    setFeedback(null);
    try {
      const res = await operadorService.reabastecer(token, {
        item: refillItem,
        quantidade: qty,
      });
      await onRefreshAll();
      setFeedback({
        type: 'success',
        text: `Reabastecido ${res.item}: ${res.atual} / ${res.capacidade}.`,
      });
    } catch (err) {
      handleApiError(err, 'Falha ao reabastecer reservatório.');
    } finally {
      setIsBusy(false);
    }
  };

  const estadoMeta = status ? ESTADO_META[status.estado] : null;

  return (
    <section className="op-card" aria-label="Ações do operador">
      <div className="op-card-head">
        <div>
          <div className="op-card-title-row">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z" />
            </svg>
            <h3 className="op-card-title">Ações do operador</h3>
          </div>
          <p className="op-endpoint">
            POST /operador/manutencao · /limpeza · /estoque/reabastecer
          </p>
        </div>
        {estadoMeta && (
          <span className={`op-state-badge ${estadoMeta.cls}`}>{estadoMeta.label}</span>
        )}
      </div>

      <div className="op-actions-grid">
        <button
          type="button"
          className="op-btn-secondary"
          disabled={isBusy}
          onClick={() => {
            setFeedback(null);
            setPendingConfirm('manutencao');
          }}
        >
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <circle cx="12" cy="12" r="3" />
            <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z" />
          </svg>
          {isMaintenance ? 'Sair manutenção' : 'Manutenção'}
        </button>

        <button
          type="button"
          className="op-btn-secondary"
          disabled={isBusy}
          onClick={() => {
            setFeedback(null);
            setPendingConfirm('limpeza');
          }}
        >
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6" />
          </svg>
          Limpeza
        </button>
      </div>

      {pendingConfirm && (
        <div className="op-confirm-box" role="alertdialog" aria-label="Confirmação">
          <p className="op-confirm-text">
            {pendingConfirm === 'manutencao'
              ? isMaintenance
                ? 'Deseja tirar a máquina do modo de manutenção?'
                : 'Deseja colocar a máquina em modo de manutenção?'
              : 'Confirmar o registro de limpeza da máquina (requer estado MANUTENCAO)?'}
          </p>
          <div className="op-inline-row">
            <button
              type="button"
              className="op-btn-secondary"
              disabled={isBusy}
              onClick={() => setPendingConfirm(null)}
              style={{ flex: 1 }}
            >
              Cancelar
            </button>
            <button
              type="button"
              className="op-btn-primary"
              disabled={isBusy}
              onClick={pendingConfirm === 'manutencao' ? executeMaintenance : executeCleaning}
              style={{ flex: 1 }}
            >
              {isBusy ? 'Executando...' : 'Confirmar'}
            </button>
          </div>
        </div>
      )}

      <form className="op-refill-box" onSubmit={handleRefill}>
        <span className="op-label">Reabastecimento (requer MANUTENCAO)</span>
        <div className="op-inline-row">
          <select
            className="op-select"
            aria-label="Ingrediente para reabastecimento"
            value={refillItem}
            onChange={(e) => setRefillItem(e.target.value as ItemEstoque)}
            disabled={isBusy}
          >
            {ITEMS.map((it) => (
              <option key={it.value} value={it.value}>
                {it.label}
              </option>
            ))}
          </select>
          <input
            type="number"
            min="1"
            step="1"
            className="op-input"
            aria-label="Quantidade para reabastecer"
            value={refillQty}
            onChange={(e) => setRefillQty(e.target.value)}
            disabled={isBusy}
            style={{ width: '90px' }}
          />
        </div>
        <button type="submit" className="op-btn-primary" disabled={isBusy}>
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <path d="M12 5v14M5 12h14" />
          </svg>
          Reabastecer
        </button>
      </form>

      {feedback && (
        <div className={feedback.type === 'success' ? 'op-msg-success' : 'op-msg-error'}>
          {feedback.text}
        </div>
      )}
    </section>
  );
}
