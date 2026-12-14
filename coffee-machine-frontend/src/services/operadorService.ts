import { apiRequest } from './api';
import type {
  AtualizarPrecoRequest,
  CardapioResponse,
  EstoqueItemResponse,
  EstoqueResponse,
  LoginRequest,
  LoginResponse,
  ReabastecerRequest,
  RelatorioResponse,
  StatusMaquinaResponse,
} from '../types/api';

export const operadorService = {
  login(request: LoginRequest): Promise<LoginResponse> {
    return apiRequest<LoginResponse>('/operador/login', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  },

  consultarEstoque(token: string, signal?: AbortSignal): Promise<EstoqueResponse> {
    return apiRequest<EstoqueResponse>('/operador/estoque', {
      method: 'GET',
      token,
      signal,
    });
  },

  reabastecer(token: string, request: ReabastecerRequest): Promise<EstoqueItemResponse> {
    return apiRequest<EstoqueItemResponse>('/operador/estoque/reabastecer', {
      method: 'POST',
      token,
      body: JSON.stringify(request),
    });
  },

  atualizarPreco(
    token: string,
    id: number,
    request: AtualizarPrecoRequest
  ): Promise<CardapioResponse> {
    return apiRequest<CardapioResponse>(`/operador/produtos/${id}/preco`, {
      method: 'PUT',
      token,
      body: JSON.stringify(request),
    });
  },

  alterarManutencao(token: string, ativo: boolean): Promise<StatusMaquinaResponse> {
    return apiRequest<StatusMaquinaResponse>('/operador/manutencao', {
      method: 'POST',
      token,
      body: JSON.stringify({ ativo }),
    });
  },

  registrarLimpeza(token: string): Promise<StatusMaquinaResponse> {
    return apiRequest<StatusMaquinaResponse>('/operador/limpeza', {
      method: 'POST',
      token,
    });
  },

  gerarRelatorio(
    token: string,
    inicio: string,
    fim: string,
    signal?: AbortSignal
  ): Promise<RelatorioResponse> {
    const params = new URLSearchParams({ inicio, fim });
    return apiRequest<RelatorioResponse>(`/operador/relatorio?${params.toString()}`, {
      method: 'GET',
      token,
      signal,
    });
  },
};
