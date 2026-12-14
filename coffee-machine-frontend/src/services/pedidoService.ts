import { apiRequest } from './api';
import type { PedidoRequest, PedidoResponse } from '../types/api';

export const pedidoService = {
  criarPedido(request: PedidoRequest): Promise<PedidoResponse> {
    return apiRequest<PedidoResponse>('/pedidos', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  },

  consultarPedido(id: number, signal?: AbortSignal): Promise<PedidoResponse> {
    return apiRequest<PedidoResponse>(`/pedidos/${id}`, { method: 'GET', signal });
  },

  cancelarPedido(id: number): Promise<PedidoResponse> {
    return apiRequest<PedidoResponse>(`/pedidos/${id}/cancelar`, {
      method: 'POST',
    });
  },
};
