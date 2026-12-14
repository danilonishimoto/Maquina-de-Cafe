import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '../api';
import { pedidoService } from '../pedidoService';
import type { PedidoResponse } from '../../types/api';
import { preparationAudio } from './PreparationAudio';

export type PreparationPhase =
  | 'idle'
  | 'camera_out'
  | 'grinding'
  | 'pouring'
  | 'completed';

export interface PreparationState {
  phase: PreparationPhase;
  pedido: PedidoResponse | null;
  fillProgress: number;
  liquidColor: string;
  error: string | null;
}

const CAMERA_OUT_MS = 750;
const COMPLETED_HOLD_MS = 3200;
const POLL_INTERVAL_MS = 1200;

export function getBeverageLiquidColor(nome: string): string {
  const lower = nome.toLowerCase();
  if (lower.includes('chocolate')) return '#4a2511';
  if (lower.includes('cappuccino') || lower.includes('leite')) return '#8d5b3a';
  return '#2b1407';
}

/**
 * Coordinates the cinematic preparation sequence synchronized with
 * real Spring Boot order polling (GET /pedidos/{id}).
 * Never marks an order completed locally without backend confirmation.
 */
export function usePreparationController(onSequenceFinished?: () => void) {
  const [state, setState] = useState<PreparationState>({
    phase: 'idle',
    pedido: null,
    fillProgress: 0,
    liquidColor: '#2b1407',
    error: null,
  });

  const startTimeRef = useRef<number>(0);
  const completedTimeoutRef = useRef<number | null>(null);
  const completedOrderIdsRef = useRef<Set<number>>(new Set());
  const onFinishedRef = useRef(onSequenceFinished);
  onFinishedRef.current = onSequenceFinished;

  const stopSequence = useCallback(() => {
    preparationAudio.stopAll();
    if (completedTimeoutRef.current !== null) {
      window.clearTimeout(completedTimeoutRef.current);
      completedTimeoutRef.current = null;
    }
    setState({
      phase: 'idle',
      pedido: null,
      fillProgress: 0,
      liquidColor: '#2b1407',
      error: null,
    });
  }, []);

  const startPreparation = useCallback((pedido: PedidoResponse) => {
    if (completedTimeoutRef.current !== null) {
      window.clearTimeout(completedTimeoutRef.current);
      completedTimeoutRef.current = null;
    }
    startTimeRef.current = performance.now();
    const liquidColor = getBeverageLiquidColor(pedido.cardapio.nome);

    if (pedido.status === 'CONCLUIDO') {
      if (completedOrderIdsRef.current.has(pedido.id)) return;
      completedOrderIdsRef.current.add(pedido.id);
      preparationAudio.playReadyBeep();
      setState({
        phase: 'completed',
        pedido,
        fillProgress: 1,
        liquidColor,
        error: null,
      });
      return;
    }

    setState({
      phase: 'camera_out',
      pedido,
      fillProgress: 0,
      liquidColor,
      error: null,
    });
  }, []);

  // Visual phase timeline (camera_out -> grinding -> pouring) while backend is EM_PREPARO
  useEffect(() => {
    if (
      state.phase !== 'camera_out' &&
      state.phase !== 'grinding' &&
      state.phase !== 'pouring'
    ) {
      return;
    }
    if (!state.pedido) return;

    const totalMs = Math.max(3000, state.pedido.cardapio.tempoPreparoSegundos * 1000);
    const grindEndMs = CAMERA_OUT_MS + Math.min(2500, Math.max(1400, totalMs * 0.35));

    const tickId = window.setInterval(() => {
      const elapsed = performance.now() - startTimeRef.current;

      setState((prev) => {
        if (prev.phase === 'completed' || prev.phase === 'idle') return prev;

        if (elapsed < CAMERA_OUT_MS) {
          return prev;
        }

        if (elapsed < grindEndMs) {
          if (prev.phase !== 'grinding') {
            preparationAudio.playGrinding();
            return { ...prev, phase: 'grinding', fillProgress: 0 };
          }
          return prev;
        }

        const pourDuration = Math.max(1500, totalMs - grindEndMs);
        const pourProgress = Math.min(0.96, (elapsed - grindEndMs) / pourDuration);
        if (prev.phase !== 'pouring') {
          preparationAudio.playPouring();
        }
        return {
          ...prev,
          phase: 'pouring',
          fillProgress: Math.max(prev.fillProgress, pourProgress),
        };
      });
    }, 60);

    return () => window.clearInterval(tickId);
  }, [state.phase, state.pedido?.id]);

  // Backend polling: only GET /pedidos/{id} returning CONCLUIDO triggers 'completed'
  useEffect(() => {
    const pedidoId = state.pedido?.id;
    if (
      !pedidoId ||
      (state.phase !== 'camera_out' &&
        state.phase !== 'grinding' &&
        state.phase !== 'pouring')
    ) {
      return;
    }

    let cancelled = false;
    const controller = new AbortController();

    const poll = async () => {
      try {
        const updated = await pedidoService.consultarPedido(pedidoId, controller.signal);
        if (cancelled) return;

        if (updated.status === 'CONCLUIDO') {
          if (completedOrderIdsRef.current.has(updated.id)) return;
          completedOrderIdsRef.current.add(updated.id);
          preparationAudio.playReadyBeep();
          setState((prev) => ({
            ...prev,
            phase: 'completed',
            pedido: updated,
            fillProgress: 1,
            error: null,
          }));
        } else if (updated.status === 'CANCELADO') {
          stopSequence();
          onFinishedRef.current?.();
        }
      } catch (err) {
        if (cancelled) return;
        if (err instanceof ApiError && err.code === 'CANCELADA') return;
        setState((prev) => ({
          ...prev,
          error:
            err instanceof ApiError
              ? err.message
              : 'Falha ao acompanhar status do preparo.',
        }));
      }
    };

    const intervalId = window.setInterval(poll, POLL_INTERVAL_MS);
    return () => {
      cancelled = true;
      controller.abort();
      window.clearInterval(intervalId);
    };
  }, [state.phase, state.pedido?.id, stopSequence]);

  // Hold 'completed' state briefly before returning to idle
  useEffect(() => {
    if (state.phase !== 'completed') return;

    completedTimeoutRef.current = window.setTimeout(() => {
      stopSequence();
      onFinishedRef.current?.();
    }, COMPLETED_HOLD_MS);

    return () => {
      if (completedTimeoutRef.current !== null) {
        window.clearTimeout(completedTimeoutRef.current);
        completedTimeoutRef.current = null;
      }
    };
  }, [state.phase, stopSequence]);

  // Cleanup audio on unmount
  useEffect(() => {
    return () => {
      preparationAudio.stopAll();
    };
  }, []);

  return {
    preparation: state,
    startPreparation,
    stopSequence,
  };
}
