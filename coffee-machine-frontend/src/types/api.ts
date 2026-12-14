export type EstadoMaquina = 'PRONTA' | 'PREPARANDO' | 'AGUARDANDO_LIMPEZA' | 'MANUTENCAO';

export type StatusPedido = 'EM_PREPARO' | 'CONCLUIDO' | 'CANCELADO';

export type ItemEstoque = 'AGUA' | 'CAFE' | 'LEITE' | 'CHOCOLATE' | 'ACUCAR' | 'COPOS';

export interface CardapioResponse {
  id: number;
  nome: string;
  preco: number;
  tempoPreparoSegundos: number;
  disponivel: boolean;
}

export interface StatusMaquinaResponse {
  estado: EstadoMaquina;
  creditoAtual: number;
}

export interface CreditoRequest {
  valor: number;
}

export interface CreditoResponse {
  credito: number;
}

export interface TrocoResponse {
  valorDevolvido: number;
  credito: number;
}

export interface PedidoRequest {
  cardapioId: number;
  acucar: number;
}

export interface PedidoResponse {
  id: number;
  cardapio: CardapioResponse;
  acucar: number;
  status: StatusPedido;
  preco: number;
  creditoRestante: number;
  previsaoTermino: string;
}

export interface ErroResponse {
  erro: string;
  mensagem: string;
}

export interface LoginRequest {
  usuario: string;
  senha: string;
}

export interface LoginResponse {
  token: string;
  tipo: string;
}

export interface EstoqueItemResponse {
  item: ItemEstoque;
  atual: number;
  capacidade: number;
  nivelBaixo: boolean;
}

export interface EstoqueResponse {
  reservatorios: EstoqueItemResponse[];
}

export interface ReabastecerRequest {
  item: ItemEstoque;
  quantidade: number;
}

export interface ManutencaoRequest {
  ativo: boolean;
}

export interface AtualizarPrecoRequest {
  novoPreco: number;
}

export interface RelatorioBebidaItemResponse {
  cardapioId: number;
  bebida: string;
  quantidadeVendida: number;
  faturamento: number;
}

export interface RelatorioResponse {
  periodoInicio: string;
  periodoFim: string;
  quantidadeTotalVendida: number;
  faturamentoTotal: number;
  vendasPorBebida: RelatorioBebidaItemResponse[];
}
