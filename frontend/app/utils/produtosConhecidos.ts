import type { TipoProduto } from '~/utils/api'

export interface ProdutoConhecido {
  codigo: number
  preco?: number
  estoque?: number
  // sem tipo = ainda não se sabe (produto só consultado pelo código)
  tipo?: TipoProduto
  // só existe para o Destaque
  pontuacao?: number
  vistoEm: number
}

export interface ProdutoParcial {
  codigo: number
  preco?: number
  estoque?: number
  tipo?: TipoProduto
  pontuacao?: number | null
}

export type MapaProdutos = Record<string, ProdutoConhecido>

const inteiroPositivo = (v: unknown): v is number => Number.isInteger(v) && (v as number) > 0
const tipoValido = (v: unknown): v is TipoProduto => v === 'NORMAL' || v === 'DESTAQUE'
const numeroValido = (v: unknown): v is number => typeof v === 'number' && Number.isFinite(v) && v >= 0

// mescla sem apagar campos já conhecidos e marca o produto como visto agora
export function registrar(
  mapa: MapaProdutos,
  parcial: ProdutoParcial,
  agora = Date.now(),
): MapaProdutos {
  const atual = mapa[parcial.codigo]
  const novo: ProdutoConhecido = { ...atual, codigo: parcial.codigo, vistoEm: agora }
  if (parcial.preco !== undefined) novo.preco = parcial.preco
  if (parcial.estoque !== undefined) novo.estoque = parcial.estoque
  if (parcial.tipo !== undefined) novo.tipo = parcial.tipo
  // o null do Normal não vira pontuação
  if (parcial.pontuacao !== undefined && parcial.pontuacao !== null) novo.pontuacao = parcial.pontuacao
  return { ...mapa, [parcial.codigo]: novo }
}

// 1 ponto a cada 10 unidades vendidas, a mesma regra do backend
export const pontosDaVenda = (quantidade: number) => Math.floor(quantidade / 10)

// shortcut: a resposta da venda não traz a pontuação e a API não tem consulta de produto, então a soma é feita aqui
// sobre o que este navegador já conhece; vendas feitas em outro lugar não aparecem. Trocar quando a API devolver a pontuação.
export function pontuacaoAposVenda(produto: ProdutoConhecido | undefined, quantidade: number): number | undefined {
  if (produto?.tipo !== 'DESTAQUE' || produto.pontuacao === undefined) return undefined
  return Math.min(produto.pontuacao + pontosDaVenda(quantidade), 2_147_483_647)
}

// mais recentes primeiro
export function listar(mapa: MapaProdutos): ProdutoConhecido[] {
  return Object.values(mapa).sort((a, b) => b.vistoEm - a.vistoEm)
}

// leitura tolerante: qualquer entrada inválida é descartada
export function lerProdutosDoStorage(json: string | null | undefined): MapaProdutos {
  if (!json) return {}
  try {
    const dados: unknown = JSON.parse(json)
    if (!dados || typeof dados !== 'object' || Array.isArray(dados)) return {}
    const mapa: MapaProdutos = {}
    for (const d of Object.values(dados) as Record<string, unknown>[]) {
      if (!d || typeof d !== 'object' || !inteiroPositivo(d.codigo) || !numeroValido(d.vistoEm)) continue
      const p: ProdutoConhecido = { codigo: d.codigo, vistoEm: d.vistoEm }
      if (numeroValido(d.preco)) p.preco = d.preco
      // a saída pode deixar o estoque negativo, e ele precisa continuar como esgotado depois de recarregar
      if (Number.isInteger(d.estoque)) p.estoque = d.estoque as number
      if (tipoValido(d.tipo)) p.tipo = d.tipo
      if (Number.isInteger(d.pontuacao) && (d.pontuacao as number) >= 0) p.pontuacao = d.pontuacao as number
      mapa[p.codigo] = p
    }
    return mapa
  }
  catch {
    return {}
  }
}
