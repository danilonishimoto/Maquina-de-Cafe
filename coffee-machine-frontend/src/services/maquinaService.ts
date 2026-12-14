import { apiRequest } from './api';
import type { CreditoResponse, StatusMaquinaResponse, TrocoResponse } from '../types/api';

export const maquinaService = {
  consultarStatus(signal?: AbortSignal): Promise<StatusMaquinaResponse> {
    return apiRequest<StatusMaquinaResponse>('/status', { method: 'GET', signal });
  },

  inserirCredito(valor: number): Promise<CreditoResponse> {
    return apiRequest<CreditoResponse>('/credito', {
      method: 'POST',
      body: JSON.stringify({ valor }),
    });
  },

  devolverTroco(): Promise<TrocoResponse> {
    return apiRequest<TrocoResponse>('/troco', {
      method: 'POST',
    });
  },
};
