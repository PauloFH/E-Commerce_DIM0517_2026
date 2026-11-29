import { beforeEach, describe, expect, it } from 'vitest'
import { RouterLink } from 'vue-router'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import SellerSidebar from '~/components/SellerSidebar.vue'

describe('menu do vendedor', () => {
  beforeEach(async () => {
    await useNuxtApp().$i18n.setLocale('pt-BR')
  })

  it('marca só o item da página atual com aria-current', async () => {
    // o NuxtLink delega ao RouterLink, que o ambiente de teste não resolve sozinho
    const menu = await mountSuspended(SellerSidebar, {
      route: '/vendedor/estoque',
      global: { stubs: { NuxtLink: RouterLink } },
    })
    const atuais = menu.findAll('[aria-current="page"]')
    expect(atuais).toHaveLength(1)
    expect(atuais[0]!.attributes('href')).toBe('/vendedor/estoque')
  })

  it('tem o rótulo curto "Estoque" para o celular e o nome completo no aria-label', async () => {
    const menu = await mountSuspended(SellerSidebar, { route: '/vendedor' })
    const estoque = menu.find('a[href="/vendedor/estoque"]')
    expect(estoque.attributes('aria-label')).toBe('Gerenciar estoque')
    expect(estoque.find('.so-celular').text()).toBe('Estoque')
    expect(estoque.find('.so-desktop').text()).toBe('Gerenciar estoque')
  })

  it('não põe aria-label nos itens que já têm texto curto', async () => {
    const menu = await mountSuspended(SellerSidebar, { route: '/vendedor' })
    expect(menu.find('a[href="/vendedor/produtos/novo"]').attributes('aria-label')).toBeUndefined()
  })
})
