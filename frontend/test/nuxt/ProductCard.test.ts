import { beforeEach, describe, expect, it } from 'vitest'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import ProductCard from '~/components/ProductCard.vue'

describe('cartão de produto', () => {
  beforeEach(async () => {
    await useNuxtApp().$i18n.setLocale('pt-BR')
  })

  it('com saldo negativo mostra Esgotado e oculta a ação de adicionar', async () => {
    const cartao = await mountSuspended(ProductCard, { props: { codigo: 123, estoque: -5 } })

    expect(cartao.text()).toContain('Esgotado')
    expect(cartao.find('button').exists()).toBe(false)
  })

  it('com saldo desconhecido permite adicionar', async () => {
    const cartao = await mountSuspended(ProductCard, { props: { codigo: 123 } })

    expect(cartao.find('button').exists()).toBe(true)
  })
})
