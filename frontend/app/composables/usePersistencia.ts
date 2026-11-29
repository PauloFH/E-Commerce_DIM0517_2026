import type { Ref } from 'vue'

// Carrega o estado do localStorage só depois da hidratação (evita divergência com o SSR)
// e passa a gravar cada mudança. Mudanças vindas de outra aba (evento storage) atualizam o estado
// sem serem regravadas. O listener fica ligado enquanto a página viver, como o próprio useState. No servidor não faz nada.
export function persistirNoCliente<T>(chave: string, estado: Ref<T>, ler: (json: string | null) => T) {
  const ligado = useState(`persistencia:${chave}`, () => false)
  if (!import.meta.client || ligado.value) return
  ligado.value = true
  onNuxtReady(() => {
    try {
      estado.value = ler(localStorage.getItem(chave))
    }
    catch { /* storage indisponível: segue só em memória */ }
    let ultimo = JSON.stringify(estado.value)
    watch(estado, (valor) => {
      try {
        const json = JSON.stringify(valor)
        if (json === ultimo) return
        localStorage.setItem(chave, json)
        ultimo = json
      }
      catch { /* estado não serializável, storage cheio ou bloqueado: tenta de novo na próxima mudança */ }
    }, { deep: true })
    window.addEventListener('storage', (evento) => {
      if (evento.key !== null && evento.key !== chave) return
      try {
        // o valor atual, não o do evento: um evento atrasado não traz de volta um estado antigo
        const novo = ler(localStorage.getItem(chave))
        ultimo = JSON.stringify(novo)
        estado.value = novo
      }
      catch { /* valor ilegível: mantém o estado atual */ }
    })
  })
}
