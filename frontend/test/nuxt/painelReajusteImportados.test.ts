import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { enableAutoUnmount, flushPromises } from '@vue/test-utils'
import { mockNuxtImport, mountSuspended } from '@nuxt/test-utils/runtime'
import Painel from '~/components/PainelReajusteImportados.vue'
import type { ProdutoReajustado } from '~/utils/api'

const { consultarReajuste, reajustarImportados } = vi.hoisted(() => ({
  consultarReajuste: vi.fn(),
  reajustarImportados: vi.fn(),
}))
mockNuxtImport('useLoja', () => () => ({ consultarReajuste, reajustarImportados }))

const vigentes = [
  { codigo: 321, precoAnterior: 200, preco: 200 },
  { codigo: 654, precoAnterior: 45.9, preco: 45.9 },
]
const previa = [
  { codigo: 321, precoAnterior: 200, preco: 221 },
  { codigo: 654, precoAnterior: 45.9, preco: 50.72 },
]

async function abrir() {
  const tela = await mountSuspended(Painel)
  await flushPromises()
  return tela
}

async function revisar(tela: Awaited<ReturnType<typeof abrir>>, taxa = '10,5') {
  await tela.get('input').setValue(taxa)
  await tela.get('form').trigger('submit')
  await flushPromises()
}

enableAutoUnmount(afterEach)

describe('painel de reajuste de importados', () => {
  beforeEach(async () => {
    await useNuxtApp().$i18n.setLocale('pt-BR')
    useProdutosConhecidos()
    await new Promise<void>(resolve => onNuxtReady(() => resolve()))
    useState('produtos-conhecidos').value = {}
    consultarReajuste.mockReset()
    consultarReajuste.mockResolvedValueOnce(vigentes).mockResolvedValue(previa)
    reajustarImportados.mockReset()
  })

  it('confirma pela API que o lote está vazio, mesmo se houver um importado no navegador', async () => {
    useProdutosConhecidos().registrar({ codigo: 900, tipo: 'IMPORTADO', preco: 150 })
    consultarReajuste.mockReset().mockResolvedValue([])
    const tela = await abrir()

    expect(tela.text()).toContain('Nenhum produto importado cadastrado.')
    expect(tela.get('button[type="submit"]').attributes('disabled')).toBeDefined()
    await revisar(tela)
    expect(consultarReajuste).toHaveBeenCalledTimes(1)
    expect(reajustarImportados).not.toHaveBeenCalled()
  })

  it.each(['', '0', '-10,5', '10%'])('mostra erro de campo e evita a prévia com taxa %j', async (taxa) => {
    const tela = await abrir()
    expect(tela.find('table').exists()).toBe(false)
    await revisar(tela, taxa)

    expect(tela.get('input').attributes('aria-invalid')).toBe('true')
    expect(tela.get('[role="alert"]').text()).toBe('Informe uma taxa maior que zero.')
    expect(consultarReajuste).toHaveBeenCalledTimes(1)
    expect(reajustarImportados).not.toHaveBeenCalled()
  })

  it('inclui todos os importados da API e invalida a revisão ao editar ou cancelar', async () => {
    const tela = await abrir()
    await revisar(tela)

    expect(consultarReajuste).toHaveBeenLastCalledWith(10.5)
    expect(tela.findAll('tbody th').map(celula => celula.text())).toEqual(['321', '654'])
    expect(tela.get('table').text()).toMatch(/R\$\s*200,00.*R\$\s*221,00/)
    expect(tela.get('.atencao').text()).toContain('2 produtos importados')
    expect(reajustarImportados).not.toHaveBeenCalled()

    await tela.get('input').setValue('11.5')
    expect(tela.find('table').exists()).toBe(false)
    await tela.get('form').trigger('submit')
    await flushPromises()
    expect(consultarReajuste).toHaveBeenLastCalledWith(11.5)

    await tela.get('.acoes button:last-child').trigger('click')
    expect(tela.find('table').exists()).toBe(false)
    expect(tela.get('input').element.value).toBe('11.5')
    expect(reajustarImportados).not.toHaveBeenCalled()
  })

  it('envia uma vez, usa o resultado efetivo e preserva o estoque conhecido', async () => {
    useProdutosConhecidos().registrar({ codigo: 321, tipo: 'IMPORTADO', preco: 200, estoque: 7 })
    let concluir!: (itens: ProdutoReajustado[]) => void
    reajustarImportados.mockReturnValue(new Promise<ProdutoReajustado[]>((resolve) => {
      concluir = resolve
    }))
    const tela = await abrir()
    await revisar(tela)

    const aplicar = tela.get('.acoes button')
    expect(aplicar.text()).toBe('Aplicar reajuste de 10,5%')
    await aplicar.trigger('click')
    expect(aplicar.attributes('disabled')).toBeDefined()
    await aplicar.trigger('click')
    expect(reajustarImportados).toHaveBeenCalledExactlyOnceWith(10.5)

    concluir([{ codigo: 321, precoAnterior: 221, preco: 244.21 }, previa[1]!])
    await flushPromises()

    expect(tela.get('.sucesso').text()).toBe('Reajuste de 10,5% aplicado a 2 produtos importados.')
    expect(tela.get('table').text()).toMatch(/Preço anterior.*R\$\s*221,00.*R\$\s*244,21/)
    expect(tela.get('input').element.value).toBe('')
    expect(useProdutosConhecidos().produtos.value).toEqual(expect.arrayContaining([
      expect.objectContaining({ codigo: 321, preco: 244.21, estoque: 7 }),
      expect.objectContaining({ codigo: 654, preco: 50.72, tipo: 'IMPORTADO' }),
    ]))
  })

  it('exige uma nova revisão depois de uma falha de rede ao aplicar', async () => {
    reajustarImportados.mockRejectedValue({ status: 0 })
    const tela = await abrir()
    await revisar(tela)
    await tela.get('.acoes button').trigger('click')
    await flushPromises()

    expect(tela.get('[role="alert"]').text()).toContain('Não foi possível confirmar a aplicação')
    expect(tela.find('.acoes').exists()).toBe(false)
    expect(useProdutosConhecidos().produtos.value).toEqual([])
    await tela.get('form').trigger('submit')
    await flushPromises()

    expect(consultarReajuste).toHaveBeenCalledTimes(3)
    expect(reajustarImportados).toHaveBeenCalledTimes(1)
    expect(tela.find('.acoes button').exists()).toBe(true)
  })
})
