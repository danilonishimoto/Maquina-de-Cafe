import { apiRequest } from './api';
import type { CardapioResponse } from '../types/api';

export const cardapioService = {
  listarProdutos(signal?: AbortSignal): Promise<CardapioResponse[]> {
    return apiRequest<CardapioResponse[]>('/produtos', { method: 'GET', signal });
  },
};
