import { describe, expect, it } from 'vitest'
import { listar, lerProdutosDoStorage, pontosDaVenda, pontuacaoAposVenda, registrar } from '../../app/utils/produtosConhecidos'

describe('produtosConhecidos', () => {
  it('mescla sem apagar campos conhecidos', () => {
    let mapa = registrar({}, { codigo: 5, preco: 10 }, 100)
    mapa = registrar(mapa, { codigo: 5, estoque: 3 }, 200)
    expect(mapa[5]).toEqual({ codigo: 5, preco: 10, estoque: 3, vistoEm: 200 })
  })

  it('lista do mais recente para o mais antigo', () => {
    let mapa = registrar({}, { codigo: 1 }, 100)
    mapa = registrar(mapa, { codigo: 2 }, 300)
    mapa = registrar(mapa, { codigo: 3 }, 200)
    expect(listar(mapa).map(p => p.codigo)).toEqual([2, 3, 1])
  })

  it('mantém o estoque negativo salvo, para o produto continuar esgotado ao recarregar', () => {
    const json = JSON.stringify({ 7: { codigo: 7, estoque: -5, vistoEm: 10 }, 8: { codigo: 8, estoque: 2.5, vistoEm: 10 } })
    expect(lerProdutosDoStorage(json)).toEqual({ 7: { codigo: 7, estoque: -5, vistoEm: 10 }, 8: { codigo: 8, vistoEm: 10 } })
  })

  it('lê o storage e tolera lixo', () => {
    const json = JSON.stringify({ 1: { codigo: 1, preco: 9.9, vistoEm: 10 }, 2: { codigo: 'x' }, 3: null })
    expect(lerProdutosDoStorage(json)).toEqual({ 1: { codigo: 1, preco: 9.9, vistoEm: 10 } })
    for (const lixo of [null, undefined, '', 'não é json', '[]', '42', 'null']) {
      expect(lerProdutosDoStorage(lixo)).toEqual({})
    }
  })

  it('guarda o tipo e a pontuação do Destaque e ignora o null do Normal', () => {
    let mapa = registrar({}, { codigo: 1, tipo: 'DESTAQUE', pontuacao: 10 }, 100)
    mapa = registrar(mapa, { codigo: 2, tipo: 'NORMAL', pontuacao: null }, 100)
    mapa = registrar(mapa, { codigo: 1, estoque: 4 }, 200)
    expect(mapa[1]).toEqual({ codigo: 1, tipo: 'DESTAQUE', pontuacao: 10, estoque: 4, vistoEm: 200 })
    expect(mapa[2]).toEqual({ codigo: 2, tipo: 'NORMAL', vistoEm: 100 })
  })

  it('lê tipo e pontuação válidos e descarta o que não é', () => {
    const json = JSON.stringify({
      1: { codigo: 1, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 10 },
      2: { codigo: 2, tipo: 'IMPORTADO', pontuacao: -1, vistoEm: 10 },
      3: { codigo: 3, tipo: 7, pontuacao: 2.5, vistoEm: 10 },
      4: { codigo: 4, tipo: 'NORMAL', pontuacao: null, vistoEm: 10 },
    })
    expect(lerProdutosDoStorage(json)).toEqual({
      1: { codigo: 1, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 10 },
      2: { codigo: 2, vistoEm: 10 },
      3: { codigo: 3, vistoEm: 10 },
      4: { codigo: 4, tipo: 'NORMAL', vistoEm: 10 },
    })
  })

  it('1 ponto a cada 10 unidades vendidas, em divisão inteira', () => {
    expect([54, 9, 10, 12, 100].map(pontosDaVenda)).toEqual([5, 0, 1, 1, 10])
  })

  it('soma os pontos da venda só ao Destaque com pontuação conhecida', () => {
    const destaque = { codigo: 1, tipo: 'DESTAQUE' as const, pontuacao: 10, vistoEm: 1 }
    expect(pontuacaoAposVenda(destaque, 54)).toBe(15)
    expect(pontuacaoAposVenda(destaque, 9)).toBe(10)
    expect(pontuacaoAposVenda({ ...destaque, pontuacao: 2_147_483_647 }, 54)).toBe(2_147_483_647)
    expect(pontuacaoAposVenda({ ...destaque, pontuacao: undefined }, 54)).toBeUndefined()
    expect(pontuacaoAposVenda({ codigo: 2, tipo: 'NORMAL', vistoEm: 1 }, 54)).toBeUndefined()
    expect(pontuacaoAposVenda({ codigo: 3, vistoEm: 1 }, 54)).toBeUndefined()
    expect(pontuacaoAposVenda(undefined, 54)).toBeUndefined()
  })
})
