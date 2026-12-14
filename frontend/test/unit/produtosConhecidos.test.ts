import { describe, expect, it } from 'vitest'
import { listar, lerProdutosDoStorage, registrar } from '../../app/utils/produtosConhecidos'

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
      2: { codigo: 2, tipo: 'IMPORTADO', pontuacao: 12, vistoEm: 10 },
      3: { codigo: 3, tipo: 7, pontuacao: 2.5, vistoEm: 10 },
      4: { codigo: 4, tipo: 'NORMAL', pontuacao: null, vistoEm: 10 },
    })
    expect(lerProdutosDoStorage(json)).toEqual({
      1: { codigo: 1, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 10 },
      2: { codigo: 2, tipo: 'IMPORTADO', vistoEm: 10 },
      3: { codigo: 3, vistoEm: 10 },
      4: { codigo: 4, tipo: 'NORMAL', vistoEm: 10 },
    })
  })

  it('o recadastro como Normal apaga a pontuação guardada, assim como o null explícito', () => {
    let mapa = registrar({}, { codigo: 1, tipo: 'DESTAQUE', pontuacao: 15 }, 100)
    mapa = registrar(mapa, { codigo: 1, tipo: 'NORMAL', pontuacao: null }, 200)
    expect(mapa[1]).toEqual({ codigo: 1, tipo: 'NORMAL', vistoEm: 200 })

    mapa = registrar({}, { codigo: 2, tipo: 'DESTAQUE', pontuacao: 15 }, 100)
    mapa = registrar(mapa, { codigo: 2, tipo: 'NORMAL' }, 200)
    expect(mapa[2]).toEqual({ codigo: 2, tipo: 'NORMAL', vistoEm: 200 })

    mapa = registrar({}, { codigo: 3, tipo: 'DESTAQUE', pontuacao: 15 }, 100)
    mapa = registrar(mapa, { codigo: 3, pontuacao: null }, 200)
    expect(mapa[3]).toEqual({ codigo: 3, tipo: 'DESTAQUE', vistoEm: 200 })
  })

  it('descarta a pontuação de um Normal ao ler o storage', () => {
    const json = JSON.stringify({
      1: { codigo: 1, tipo: 'NORMAL', pontuacao: 15, vistoEm: 10 },
      2: { codigo: 2, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 10 },
    })
    expect(lerProdutosDoStorage(json)).toEqual({
      1: { codigo: 1, tipo: 'NORMAL', vistoEm: 10 },
      2: { codigo: 2, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 10 },
    })
  })
})
