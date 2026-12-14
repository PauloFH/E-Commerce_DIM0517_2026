import { listar, registrar, lerProdutosDoStorage } from '~/utils/produtosConhecidos'
import type { MapaProdutos, ProdutoParcial } from '~/utils/produtosConhecidos'

export function useProdutosConhecidos() {
  const mapa = useState<MapaProdutos>('produtos-conhecidos', () => ({}))
  persistirNoCliente('kompraki:produtos', mapa, lerProdutosDoStorage)

  return {
    produtos: computed(() => listar(mapa.value)),
    registrar: (parcial: ProdutoParcial) => {
      mapa.value = registrar(mapa.value, parcial)
    },
  }
}
