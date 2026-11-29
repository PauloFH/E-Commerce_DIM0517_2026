import { describe, expect, it, vi } from 'vitest'
import { lerCarrinhoDoStorage } from '../../app/utils/carrinho'
import { lerProdutosDoStorage } from '../../app/utils/produtosConhecidos'

// "Recarregar" = um estado novo começando com o que ficou salvo no localStorage.
// Cada teste usa uma chave própria para não depender do estado global dos composables.
describe('persistência ao recarregar', () => {
  it('carrinho: recupera o que estava salvo e grava as mudanças', async () => {
    localStorage.setItem('teste:carrinho', '[{"codigo":7,"quantidade":3}]')
    const itens = ref<{ codigo: number, quantidade: number }[]>([])
    persistirNoCliente('teste:carrinho', itens, lerCarrinhoDoStorage)

    await vi.waitFor(() => expect(itens.value).toEqual([{ codigo: 7, quantidade: 3 }]))

    itens.value = [...itens.value, { codigo: 9, quantidade: 1 }]
    await vi.waitFor(() => expect(lerCarrinhoDoStorage(localStorage.getItem('teste:carrinho')))
      .toEqual([{ codigo: 7, quantidade: 3 }, { codigo: 9, quantidade: 1 }]))
  })

  it('produtos conhecidos: recupera o que estava salvo', async () => {
    localStorage.setItem('teste:produtos', '{"5":{"codigo":5,"preco":10,"vistoEm":1}}')
    const mapa = ref({})
    persistirNoCliente('teste:produtos', mapa, lerProdutosDoStorage)

    await vi.waitFor(() => expect(mapa.value).toEqual({ 5: { codigo: 5, preco: 10, vistoEm: 1 } }))
  })

  it('useCarrinho e useProdutosConhecidos gravam nas chaves que são lidas ao recarregar', async () => {
    const carrinho = useCarrinho()
    const produtos = useProdutosConhecidos()
    // callbacks do onNuxtReady rodam em ordem: quando este roda, a leitura e o watch já estão ligados
    await new Promise<void>(resolve => onNuxtReady(() => resolve()))

    carrinho.esvaziar()
    carrinho.adicionar(4, 2)
    produtos.registrar({ codigo: 4, preco: 25 })

    await vi.waitFor(() => {
      expect(lerCarrinhoDoStorage(localStorage.getItem('kompraki:carrinho'))).toEqual([{ codigo: 4, quantidade: 2 }])
      expect(lerProdutosDoStorage(localStorage.getItem('kompraki:produtos'))[4]).toMatchObject({ codigo: 4, preco: 25 })
    })

    carrinho.esvaziar()
    await vi.waitFor(() => expect(localStorage.getItem('kompraki:carrinho')).toBe('[]'))
  })

  describe('sincronização entre abas', () => {
    // a outra aba grava no storage e o navegador avisa esta; a gravação não passa pelo spy do setItem
    const outraAba = (key: string | null, newValue: string | null) => {
      if (key !== null && newValue !== null) Storage.prototype.setItem.call(localStorage, key, newValue)
      window.dispatchEvent(new StorageEvent('storage', { key, newValue }))
    }

    async function ligar(chave: string) {
      localStorage.removeItem(chave)
      const itens = ref<{ codigo: number, quantidade: number }[]>([])
      persistirNoCliente(chave, itens, lerCarrinhoDoStorage)
      await new Promise<void>(resolve => onNuxtReady(() => resolve()))
      return itens
    }

    it('atualiza o estado quando a mesma chave muda em outra aba', async () => {
      const itens = await ligar('teste:aba1')
      outraAba('teste:aba1', '[{"codigo":123,"quantidade":1}]')
      expect(itens.value).toEqual([{ codigo: 123, quantidade: 1 }])
    })

    it('ignora chave diferente', async () => {
      const itens = await ligar('teste:aba2')
      itens.value = [{ codigo: 9, quantidade: 3 }]
      await nextTick()
      outraAba('teste:outra', '[{"codigo":1,"quantidade":1}]')
      expect(itens.value).toEqual([{ codigo: 9, quantidade: 3 }])
    })

    it('valor inválido cai no ler sem quebrar', async () => {
      const itens = await ligar('teste:aba3')
      itens.value = [{ codigo: 1, quantidade: 1 }]
      outraAba('teste:aba3', '{lixo')
      expect(itens.value).toEqual([])
    })

    it('key nula (localStorage.clear em outra aba) relê o storage', async () => {
      const itens = await ligar('teste:aba4')
      itens.value = [{ codigo: 1, quantidade: 1 }]
      await nextTick()
      localStorage.clear()
      outraAba(null, null)
      expect(itens.value).toEqual([])
    })

    it('a atualização vinda do evento não grava de volta', async () => {
      const itens = await ligar('teste:aba5')
      const setItem = vi.spyOn(localStorage, 'setItem')
      outraAba('teste:aba5', '[{"codigo":456,"quantidade":2}]')
      await nextTick()
      await nextTick()
      expect(itens.value).toEqual([{ codigo: 456, quantidade: 2 }])
      expect(setItem).not.toHaveBeenCalled()
      itens.value = [...itens.value, { codigo: 7, quantidade: 1 }]
      await vi.waitFor(() => expect(setItem).toHaveBeenCalledTimes(1))
      setItem.mockRestore()
    })

    it('evento atrasado não traz de volta um valor antigo', async () => {
      const itens = await ligar('teste:aba6')
      Storage.prototype.setItem.call(localStorage, 'teste:aba6', '[{"codigo":2,"quantidade":5}]')
      window.dispatchEvent(new StorageEvent('storage', { key: 'teste:aba6', newValue: '[{"codigo":1,"quantidade":1}]' }))
      expect(itens.value).toEqual([{ codigo: 2, quantidade: 5 }])
    })

    it('gravação que falhou é tentada de novo com o mesmo valor', async () => {
      const itens = await ligar('teste:aba7')
      const setItem = vi.spyOn(localStorage, 'setItem').mockImplementationOnce(() => {
        throw new Error('QuotaExceededError')
      })
      itens.value = [{ codigo: 3, quantidade: 1 }]
      await nextTick()
      itens.value = [{ codigo: 3, quantidade: 1 }]
      await vi.waitFor(() => expect(setItem).toHaveBeenCalledTimes(2))
      expect(localStorage.getItem('teste:aba7')).toBe('[{"codigo":3,"quantidade":1}]')
      setItem.mockRestore()
    })
  })
})
