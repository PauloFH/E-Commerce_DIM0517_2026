export interface ProblemDetail {
  status: number
  title: string
  detail: string
  codigoErro?: string
  // corpo do 409 de estoque insuficiente: {"erro": "..."}, sem Problem Detail
  erro?: string
  argumentos?: unknown[]
  erros?: { campo: string, chave: string, mensagem?: string }[]
}

export type TipoProduto = 'NORMAL' | 'DESTAQUE' | 'IMPORTADO'

export interface Produto {
  codigo: number
  preco: number
  estoque: number
  tipo: TipoProduto
  // a pontuação é nula para Normal e Importado
  pontuacao: number | null
}

export interface ProdutoReajustado {
  codigo: number
  precoAnterior: number
  preco: number
}

export interface EstoqueProduto {
  codigo: number
  estoque: number
}

// a consulta também traz tipo e pontuação; a entrada e a saída só código e estoque
export interface EstoqueConsultado extends EstoqueProduto {
  tipo: TipoProduto
  pontuacao: number | null
}

export interface ItemVenda {
  codigo: number
  quantidade: number
}

export interface Venda {
  total: number
  itens: { codigo: number, quantidade: number, subtotal: number, estoque: number, pontuacao: number | null }[]
}

// converte o erro do $fetch em ProblemDetail; sem resposta HTTP é erro de rede (status 0)
export function normalizarErro(erro: unknown, mensagemRede: string, mensagemGenerica: string): ProblemDetail {
  const e = (erro ?? {}) as { response?: unknown, status?: number, statusCode?: number, data?: Record<string, unknown> }
  if (!e.response && !e.status && !e.statusCode) {
    return { status: 0, title: mensagemRede, detail: mensagemRede }
  }
  const dados = e.data && typeof e.data === 'object' ? e.data : {}
  const texto = (v: unknown) => (typeof v === 'string' && v ? v : undefined)
  const problema: ProblemDetail = {
    status: typeof dados.status === 'number' ? dados.status : (e.status ?? e.statusCode ?? 0),
    title: texto(dados.title) ?? mensagemGenerica,
    detail: texto(dados.detail) ?? mensagemGenerica,
  }
  const codigoErro = texto(dados.codigoErro)
  if (codigoErro) problema.codigoErro = codigoErro
  const mensagemErro = texto(dados.erro)
  if (mensagemErro) problema.erro = mensagemErro
  if (Array.isArray(dados.argumentos)) problema.argumentos = dados.argumentos
  if (Array.isArray(dados.erros)) {
    problema.erros = (dados.erros as Record<string, unknown>[])
      .filter(e => e && typeof e.campo === 'string' && typeof e.chave === 'string')
      .map((e) => {
        const erro: { campo: string, chave: string, mensagem?: string } = { campo: e.campo as string, chave: e.chave as string }
        const mensagem = texto(e.mensagem)
        if (mensagem) erro.mensagem = mensagem
        return erro
      })
  }
  return problema
}
