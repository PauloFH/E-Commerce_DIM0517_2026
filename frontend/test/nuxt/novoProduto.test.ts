import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mockNuxtImport, mountSuspended } from '@nuxt/test-utils/runtime'
import NovoProduto from '~/pages/vendedor/produtos/novo.vue'

const { cadastrarProduto } = vi.hoisted(() => ({ cadastrarProduto: vi.fn() }))
mockNuxtImport('useLoja', () => () => ({ cadastrarProduto }))

async function preencher(codigo: string, preco: string) {
  const tela = await mountSuspended(NovoProduto)
  const [campoCodigo, campoPreco] = tela.findAll('input')
  await campoCodigo!.setValue(codigo)
  await campoPreco!.setValue(preco)
  return tela
}

describe('tela Novo produto', () => {
  beforeEach(async () => {
    cadastrarProduto.mockReset()
    await useNuxtApp().$i18n.setLocale('pt-BR')
  })

  it('formata o preço como moeda enquanto digita, ignorando letras', async () => {
    const tela = await preencher('123', '5990a')
    // o Intl separa "R$" do número com espaço não separável
    expect(tela.findAll('input')[1]!.element.value.replace(/\s/g, ' ')).toBe('R$ 59,90')
  })

  it('não chama a API com código ou preço inválido e mostra os erros nos campos', async () => {
    const tela = await preencher('2.5', '')
    await tela.find('form').trigger('submit')

    expect(cadastrarProduto).not.toHaveBeenCalled()
    expect(tela.text()).toContain('Use um número inteiro maior que zero.')
    expect(tela.text()).toContain('Informe o preço.')
  })

  it('exibe preço zero e permite apagar o valor para voltar ao campo vazio', async () => {
    const tela = await preencher('123', '0')
    const campoPreco = tela.findAll('input')[1]!
    expect(campoPreco.element.value.replace(/\s/g, ' ')).toBe('R$ 0,00')

    campoPreco.element.value = 'R$ 0,0'
    campoPreco.element.dispatchEvent(new InputEvent('input', { inputType: 'deleteContentBackward', bubbles: true }))
    await tela.find('form').trigger('submit')

    expect(campoPreco.element.value).toBe('')
    expect(tela.text()).toContain('Informe o preço.')
    expect(cadastrarProduto).not.toHaveBeenCalled()
  })

  it('preserva o sinal digitado e recusa negativos digitados ou colados', async () => {
    const tela = await preencher('123', '-')
    const campoPreco = tela.findAll('input')[1]!
    expect(campoPreco.element.value).toBe('-')

    await campoPreco.setValue(campoPreco.element.value + '5')
    await tela.find('form').trigger('submit')
    expect(tela.text()).toContain('O preço não pode ser negativo.')

    await campoPreco.setValue('R$ −1,00')
    await tela.find('form').trigger('submit')
    expect(tela.text()).toContain('O preço não pode ser negativo.')
    expect(cadastrarProduto).not.toHaveBeenCalled()
  })

  it('código duplicado (409) aparece no campo do código', async () => {
    cadastrarProduto.mockRejectedValue({ status: 409, title: 'Conflict', detail: 'produto.ja.existe' })
    const tela = await preencher('123', '5990')
    await tela.find('form').trigger('submit')

    await vi.waitFor(() => expect(tela.text()).toContain('Já existe um produto com o código 123.'))
    expect(tela.text()).not.toContain('produto.ja.existe')
    expect(tela.findAll('input')[0]!.attributes('aria-invalid')).toBe('true')
  })

  it('corrigir o campo tira o erro antigo', async () => {
    const tela = await preencher('abc', '5990')
    await tela.find('form').trigger('submit')
    expect(tela.text()).toContain('Use um número inteiro maior que zero.')

    await tela.findAll('input')[0]!.setValue('12')
    expect(tela.text()).not.toContain('Use um número inteiro maior que zero.')
  })

  it('preço acima do limite vira erro, sem trocar o valor digitado', async () => {
    const tela = await preencher('123', '1000000000000')
    await tela.find('form').trigger('submit')

    expect(cadastrarProduto).not.toHaveBeenCalled()
    expect(tela.text()).toContain('O preço máximo é')
  })

  it('400 da API com erro de campo aparece no campo', async () => {
    cadastrarProduto.mockRejectedValue({ status: 400, title: 'Bad Request', detail: 'requisicao.dados.invalidos', erros: [{ campo: 'dados.preco', chave: 'produto.preco.nao.negativo' }] })
    const tela = await preencher('123', '5990')
    await tela.find('form').trigger('submit')

    await vi.waitFor(() => expect(tela.text()).toContain('O preço não pode ser negativo.'))
    expect(tela.findAll('input')[1]!.attributes('aria-invalid')).toBe('true')
  })

  it('envia preço zero e limpa o campo após o cadastro', async () => {
    cadastrarProduto.mockResolvedValue({ codigo: 124, preco: 0, estoque: 0 })
    const tela = await preencher('124', '0,00')
    await tela.find('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(124, 0, 'NORMAL', 0)
    await vi.waitFor(() => expect(tela.text()).toContain('Produto 124 criado com estoque 0.'))
    expect(tela.findAll('input')[1]!.element.value).toBe('')
  })

  it('no sucesso guarda o produto, limpa o formulário e oferece repor estoque', async () => {
    cadastrarProduto.mockResolvedValue({ codigo: 321, preco: 59.9, estoque: 0, tipo: 'NORMAL', pontuacao: null })
    const tela = await preencher('321', '5990')
    await tela.find('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(321, 59.9, 'NORMAL', 0)
    await vi.waitFor(() => expect(tela.text()).toContain('Produto 321 criado com estoque 0.'))
    expect(tela.find('a[href="/vendedor/estoque?codigo=321"]').exists()).toBe(true)
    expect(tela.findAll('input')[0]!.element.value).toBe('')
    expect(useProdutosConhecidos().produtos.value.find(p => p.codigo === 321))
      .toMatchObject({ codigo: 321, preco: 59.9, estoque: 0 })
  })

  it('aceita estoque vazio como zero e restaura o valor padrão', async () => {
    cadastrarProduto.mockResolvedValue({ codigo: 325, preco: 59.9, estoque: 0 })
    const tela = await preencher('325', '5990')
    const estoque = tela.get<HTMLInputElement>('input[name="estoque"]')

    expect(estoque.element.value).toBe('0')
    await estoque.setValue('')
    await tela.get('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(325, 59.9, 'NORMAL', 0)
    await vi.waitFor(() => expect(estoque.element.value).toBe('0'))
  })

  it('envia o estoque inicial e confirma o saldo retornado para Destaque', async () => {
    let responder!: (produto: object) => void
    cadastrarProduto.mockReturnValue(new Promise((resolve) => {
      responder = resolve
    }))
    const tela = await preencher('326', '5990')
    const estoque = tela.get<HTMLInputElement>('input[name="estoque"]')
    await tela.get('input[value="DESTAQUE"]').setValue(true)
    await estoque.setValue('20')
    await tela.get('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(326, 59.9, 'DESTAQUE', 20)
    await estoque.setValue('8')
    responder({ codigo: 326, preco: 59.9, tipo: 'DESTAQUE', pontuacao: 10, estoque: 19 })

    await vi.waitFor(() => expect(tela.text()).toContain('Produto 326 criado como Destaque, com estoque 19 e 10 pontos de popularidade.'))
    expect(estoque.element.value).toBe('8')
  })

  it.each(['-1', '2.5', 'abc', '2147483648'])('recusa estoque inicial inválido (%s)', async (valor) => {
    const tela = await preencher('327', '5990')
    const estoque = tela.get('input[name="estoque"]')
    await estoque.setValue(valor)
    await tela.get('form').trigger('submit')

    expect(cadastrarProduto).not.toHaveBeenCalled()
    expect(estoque.attributes('aria-invalid')).toBe('true')
    expect(tela.text()).toContain('Use um número inteiro de 0 a 2.147.483.647.')

    await estoque.setValue('0')
    expect(estoque.attributes('aria-invalid')).toBeUndefined()
  })

  it('mostra a rejeição da API no campo de estoque', async () => {
    cadastrarProduto.mockRejectedValue({
      status: 400,
      erros: [{ campo: 'dados.estoque', chave: 'produto.estoque.inicial.nao.negativo' }],
    })
    const tela = await preencher('328', '5990')
    await tela.get('form').trigger('submit')

    await vi.waitFor(() => expect(tela.get('input[name="estoque"]').attributes('aria-invalid')).toBe('true'))
  })

  it('mostra os três tipos num radiogroup com Normal marcado', async () => {
    const tela = await mountSuspended(NovoProduto)
    const grupo = tela.find('[role="radiogroup"]')

    expect(grupo.text()).toContain('Tipo do produto')
    expect(grupo.text()).toContain('Produto comum, sem pontuação.')
    expect(grupo.text()).toContain('Começa com 10 pontos e ganha 1 a cada 10 unidades vendidas.')
    expect(grupo.text()).toContain('O preço pode ser reajustado por uma taxa percentual.')
    const radios = grupo.findAll('input[type="radio"]')
    expect(radios.map(r => (r.element as HTMLInputElement).checked)).toEqual([true, false, false])
  })

  it('envia e registra o produto Importado sem pontuação', async () => {
    cadastrarProduto.mockResolvedValue({ codigo: 654, preco: 200, estoque: 0, tipo: 'IMPORTADO', pontuacao: null })
    const tela = await preencher('654', '20000')
    await tela.get('input[value="IMPORTADO"]').setValue(true)
    await tela.get('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(654, 200, 'IMPORTADO', 0)
    await vi.waitFor(() => expect(tela.text()).toContain('Produto 654 criado com estoque 0.'))
    expect(useProdutosConhecidos().produtos.value.find(p => p.codigo === 654))
      .toMatchObject({ tipo: 'IMPORTADO', preco: 200, estoque: 0 })
    expect(useProdutosConhecidos().produtos.value.find(p => p.codigo === 654)?.pontuacao).toBeUndefined()
  })

  it('envia o tipo Destaque, avisa os pontos iniciais e volta para Normal', async () => {
    cadastrarProduto.mockResolvedValue({ codigo: 123, preco: 59.9, estoque: 0, tipo: 'DESTAQUE', pontuacao: 10 })
    const tela = await preencher('123', '5990')
    await tela.findAll('input[type="radio"]')[1]!.setValue(true)
    await tela.find('form').trigger('submit')

    expect(cadastrarProduto).toHaveBeenCalledWith(123, 59.9, 'DESTAQUE', 0)
    await vi.waitFor(() => expect(tela.text()).toContain('Produto 123 criado como Destaque, com estoque 0 e 10 pontos de popularidade.'))
    expect((tela.findAll('input[type="radio"]')[0]!.element as HTMLInputElement).checked).toBe(true)
    expect(useProdutosConhecidos().produtos.value.find(p => p.codigo === 123))
      .toMatchObject({ tipo: 'DESTAQUE', pontuacao: 10 })
  })
})
