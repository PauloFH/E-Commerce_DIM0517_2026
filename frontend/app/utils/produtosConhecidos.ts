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
const tipoValido = (v: unknown): v is TipoProduto => v === 'NORMAL' || v === 'DESTAQUE' || v === 'IMPORTADO'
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
  if (parcial.pontuacao !== undefined && parcial.pontuacao !== null) novo.pontuacao = parcial.pontuacao
  // fora do Destaque, ou com null explícito, a pontuação guardada deixou de valer
  if ((parcial.tipo !== undefined && parcial.tipo !== 'DESTAQUE') || parcial.pontuacao === null) delete novo.pontuacao
  return { ...mapa, [parcial.codigo]: novo }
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
      if (p.tipo !== 'NORMAL' && p.tipo !== 'IMPORTADO' && Number.isInteger(d.pontuacao) && (d.pontuacao as number) >= 0) p.pontuacao = d.pontuacao as number
      mapa[p.codigo] = p
    }
    return mapa
  }
  catch {
    return {}
  }
}
