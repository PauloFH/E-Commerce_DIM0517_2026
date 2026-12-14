import { beforeEach, describe, expect, it } from 'vitest'
import { mockNuxtImport, mountSuspended } from '@nuxt/test-utils/runtime'
import Pagina from '~/pages/vendedor/index.vue'

mockNuxtImport('useLoja', () => () => ({
  consultarReajuste: async () => [],
}))

mockNuxtImport('useProdutosConhecidos', () => () => ({
  produtos: computed(() => [
    { codigo: 123, preco: 59.9, estoque: 15, tipo: 'DESTAQUE', pontuacao: 15, vistoEm: 3 },
    { codigo: 789, preco: 24.5, estoque: 0, tipo: 'NORMAL', vistoEm: 2 },
    { codigo: 456, preco: 69.9, estoque: 7, vistoEm: 1 },
    // incoerente de propósito: um Normal com pontuação velha nunca mostra pontos
    { codigo: 321, preco: 10, estoque: 2, tipo: 'NORMAL', pontuacao: 15, vistoEm: 0 },
    { codigo: 654, preco: 200, estoque: 7, tipo: 'IMPORTADO', vistoEm: 0 },
  ]),
  registrar: () => {},
}))

describe('visão geral do vendedor', () => {
  beforeEach(async () => {
    await useNuxtApp().$i18n.setLocale('pt-BR')
  })

  it('cada produto tem código, preço, estoque, selo e as ações com os rótulos dos cards', async () => {
    const pagina = await mountSuspended(Pagina, { route: '/vendedor' })
    const linhas = pagina.findAll('tbody tr')
    expect(linhas).toHaveLength(5)

    const primeira = linhas[0]!
    expect(primeira.find('.codigo').text()).toBe('123')
    expect(primeira.find('.codigo').attributes('data-rotulo')).toBe('Código')
    expect(primeira.find('.preco').attributes('data-rotulo')).toBe('Preço')
    expect(primeira.find('.estoque').attributes('data-rotulo')).toBe('Estoque')
    expect(primeira.find('.estoque').text()).toBe('15')
    expect(primeira.find('.situacao').text()).toBe('Em estoque')
    expect(primeira.findAll('.acoes a').map(a => a.text())).toEqual(['Repor', 'Dar baixa'])
    expect(primeira.findAll('.acoes a').map(a => a.attributes('href'))).toEqual([
      '/vendedor/estoque?codigo=123',
      '/vendedor/estoque?codigo=123&aba=baixa',
    ])
    expect(linhas[1]!.find('.situacao').text()).toBe('Esgotado')
  })

  it('a tabela mantém os papéis de tabela quando vira cards no celular', async () => {
    const pagina = await mountSuspended(Pagina, { route: '/vendedor' })
    expect(pagina.find('table').attributes('role')).toBe('table')
    expect(pagina.findAll('thead th').map(th => th.attributes('role'))).toEqual(Array(7).fill('columnheader'))
    const primeira = pagina.findAll('tbody tr')[0]!
    expect(primeira.attributes('role')).toBe('row')
    expect(primeira.find('th').attributes('role')).toBe('rowheader')
    expect(primeira.findAll('td').map(td => td.attributes('role'))).toEqual(Array(6).fill('cell'))
  })

  it('mostra Tipo e Pontos depois de Estoque e antes de Situação', async () => {
    const pagina = await mountSuspended(Pagina, { route: '/vendedor' })
    expect(pagina.findAll('thead th').map(th => th.text()))
      .toEqual(['Código', 'Preço', 'Estoque', 'Tipo', 'Pontos', 'Situação', 'Ações'])
    expect(pagina.text()).toContain('Produtos importados podem ter o preço reajustado por uma taxa percentual, todos de uma vez, no painel abaixo da tabela.')
  })

  it('o Destaque tem selo e pontos; o Normal e o tipo desconhecido não mostram pontuação', async () => {
    const pagina = await mountSuspended(Pagina, { route: '/vendedor' })
    const [destaque, normal, desconhecido, normalComPontos, importado] = pagina.findAll('tbody tr')

    expect(destaque!.find('.tipo .selo').text()).toBe('Destaque')
    expect(destaque!.find('.pontos').text()).toBe('15')
    expect(destaque!.find('.pontos-card strong').text()).toBe('15 pontos')
    expect(destaque!.find('.pontos-card .caption').text()).toBe('de popularidade')
    expect(normal!.find('.tipo').text()).toBe('Normal')
    expect(normal!.find('.tipo .selo').exists()).toBe(false)
    expect(normal!.find('.pontos').text()).toBe('—')
    expect(normal!.find('.pontos-card').exists()).toBe(false)
    expect(desconhecido!.find('.tipo').text()).toBe('—')
    expect(desconhecido!.find('.pontos').text()).toBe('—')
    expect(normalComPontos!.find('.pontos').text()).toBe('—')
    expect(normalComPontos!.find('.pontos-card').exists()).toBe(false)
    expect(importado!.get('.tipo .importado').text()).toBe('Importado')
    expect(importado!.get('.pontos').text()).toBe('—')
    expect(importado!.find('.pontos-card').exists()).toBe(false)
  })

  it('em inglês os rótulos e o selo acompanham o idioma', async () => {
    await useNuxtApp().$i18n.setLocale('en')
    const pagina = await mountSuspended(Pagina, { route: '/vendedor' })
    expect(pagina.findAll('thead th').map(th => th.text()).slice(3, 5)).toEqual(['Type', 'Points'])
    expect(pagina.find('tbody tr .tipo .selo').text()).toBe('Featured')
    expect(pagina.find('tbody tr .pontos-card strong').text()).toBe('15 points')
    expect(pagina.find('tbody tr .pontos-card .caption').text()).toBe('of popularity')
  })
})
