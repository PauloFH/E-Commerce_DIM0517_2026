// o código vira Integer no backend
const MAIOR_INTEIRO = 2_147_483_647
// NUMERIC(12,2) da tabela de produtos
const MAIOR_CENTAVOS = 999_999_999_999

export type ErroCodigo = 'obrigatorio' | 'invalido'
export type ErroPreco = 'obrigatorio' | 'negativo' | 'acimaDoLimite'

export function validarCodigo(texto: string): ErroCodigo | null {
  const limpo = texto.trim()
  if (!limpo) return 'obrigatorio'
  return /^[1-9]\d*$/.test(limpo) && Number(limpo) <= MAIOR_INTEIRO ? null : 'invalido'
}

/** Lê os dígitos como centavos, distinguindo campo vazio, zero e sinal negativo. */
export function centavosDe(texto: string): number | 'negativo' | null {
  if (/[-−]/.test(texto)) return 'negativo'

  const digitos = texto.replace(/\D/g, '')
  if (!digitos) return null

  // 15 dígitos ainda cabem num número exato do JS; acima disso o validador já acusa o limite
  return Number(digitos.replace(/^0+/, '').slice(0, 15))
}

export function validarPreco(centavos: ReturnType<typeof centavosDe>): ErroPreco | null {
  if (centavos === null) return 'obrigatorio'
  if (centavos === 'negativo' || centavos < 0) return 'negativo'
  return centavos > MAIOR_CENTAVOS ? 'acimaDoLimite' : null
}

/** Interpreta o estoque inicial em unidades. Um campo vazio representa zero. */
export function estoqueInicialDe(texto: string): number | null {
  const limpo = texto.trim()
  if (!limpo) return 0
  if (!/^\d+$/.test(limpo) || Number(limpo) > MAIOR_INTEIRO) return null
  return Number(limpo)
}
