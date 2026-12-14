import type { ErroResponse } from '../types/api';

const DEFAULT_TIMEOUT_MS = 10000;

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(message: string, status = 0, code = 'ERRO_COMUNICACAO') {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
  }
}

function getBaseUrl(): string {
  const baseUrl = import.meta.env.VITE_API_BASE_URL;
  if (!baseUrl || typeof baseUrl !== 'string') {
    throw new ApiError('URL da API não configurada (VITE_API_BASE_URL).', 0, 'CONFIG_INVALIDA');
  }
  return baseUrl.replace(/\/+$/, '');
}

async function parseErrorBody(response: Response): Promise<ErroResponse | null> {
  try {
    const data: unknown = await response.json();
    if (
      typeof data === 'object' &&
      data !== null &&
      'mensagem' in data &&
      typeof (data as ErroResponse).mensagem === 'string'
    ) {
      return data as ErroResponse;
    }
    return null;
  } catch {
    return null;
  }
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit & { timeoutMs?: number; token?: string | null } = {}
): Promise<T> {
  const {
    timeoutMs = DEFAULT_TIMEOUT_MS,
    headers,
    signal: externalSignal,
    token,
    ...rest
  } = options;
  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), timeoutMs);

  const forwardAbort = () => controller.abort();
  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort();
    } else {
      externalSignal.addEventListener('abort', forwardAbort, { once: true });
    }
  }

  try {
    const url = `${getBaseUrl()}${path.startsWith('/') ? path : `/${path}`}`;
    const authHeaders: Record<string, string> = token
      ? { Authorization: `Bearer ${token}` }
      : {};

    const response = await fetch(url, {
      ...rest,
      signal: controller.signal,
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders,
        ...headers,
      },
    });

    if (!response.ok) {
      const errBody = await parseErrorBody(response);
      if (response.status === 401) {
        throw new ApiError(
          errBody?.mensagem || 'Sessão expirada ou não autenticada. Faça login novamente.',
          401,
          errBody?.erro || 'NAO_AUTORIZADO'
        );
      }
      if (response.status === 403) {
        throw new ApiError(
          errBody?.mensagem || 'Você não possui permissão para executar esta operação.',
          403,
          errBody?.erro || 'SEM_PERMISSAO'
        );
      }
      if (errBody) {
        throw new ApiError(errBody.mensagem, response.status, errBody.erro || 'ERRO_API');
      }
      if (response.status >= 500) {
        throw new ApiError(
          'O servidor da máquina apresentou uma falha interna. Tente novamente.',
          response.status,
          'ERRO_SERVIDOR'
        );
      }
      throw new ApiError(
        `Não foi possível concluir a operação (HTTP ${response.status}).`,
        response.status,
        'ERRO_HTTP'
      );
    }

    try {
      return (await response.json()) as T;
    } catch {
      throw new ApiError(
        'Resposta inesperada recebida do servidor.',
        response.status,
        'RESPOSTA_INVALIDA'
      );
    }
  } catch (error) {
    if (error instanceof ApiError) {
      throw error;
    }
    if (error instanceof DOMException && error.name === 'AbortError') {
      if (externalSignal?.aborted) {
        throw new ApiError('Requisição cancelada.', 0, 'CANCELADA');
      }
      throw new ApiError(
        'Tempo limite esgotado ao comunicar com o servidor.',
        0,
        'TIMEOUT'
      );
    }
    throw new ApiError(
      'Servidor da máquina indisponível no momento.',
      0,
      'SERVIDOR_INDISPONIVEL'
    );
  } finally {
    window.clearTimeout(timeoutId);
    externalSignal?.removeEventListener('abort', forwardAbort);
  }
}
