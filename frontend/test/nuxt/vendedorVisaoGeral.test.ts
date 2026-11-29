import { beforeEach, describe, expect, it } from 'vitest'
import { mockNuxtImport, mountSuspended } from '@nuxt/test-utils/runtime'
import Pagina from '~/pages/vendedor/index.vue'

mockNuxtImport('useProdutosConhecidos', () => () => ({
  produtos: computed(() => [
    { codigo: 123, preco: 59.9, estoque: 15, vistoEm: 2 },
    { codigo: 789, preco: 24.5, estoque: 0, vistoEm: 1 },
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
    expect(linhas).toHaveLength(2)

    const primeira = linhas[0]!
    expect(primeira.find('.codigo').text()).toBe('123')
    expect(primeira.find('.codigo').attributes('data-rotulo')).toBe('Código')
    expect(primeira.find('.preco').attributes('data-rotulo')).toBe('Preço')
    expect(primeira.find('.estoque').attributes('data-rotulo')).toBe('Estoque')
    expect(primeira.find('.estoque').text()).toBe('15')
    expect(primeira.find('.situacao').text()).toBe('Em estoque')
    expect(primeira.findAll('.acoes a').map(a => a.text())).toEqual(['Repor', 'Dar baixa'])
    expect(linhas[1]!.find('.situacao').text()).toBe('Esgotado')
  })
})
