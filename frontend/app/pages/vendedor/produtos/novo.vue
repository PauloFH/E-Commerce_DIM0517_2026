<script setup lang="ts">
import type { ProblemDetail, TipoProduto } from '~/utils/api'
import { centavosDe, validarCodigo, validarPreco } from '~/utils/formularioProduto'

definePageMeta({ layout: 'vendedor' })

const { t, locale } = useI18n()
const { cadastrarProduto } = useLoja()
const { registrar } = useProdutosConhecidos()
useHead({ title: () => `${t('paginas.novoProduto.titulo')} · kompraki` })

interface Mensagem { chave: string, parametros?: Record<string, unknown> }

const codigoTexto = ref('')
const centavos = ref(0)
const erroCodigo = ref<Mensagem | null>(null)
const erroPreco = ref<Mensagem | null>(null)
const erroGeral = ref<Mensagem | null>(null)
const tipo = ref<TipoProduto>('NORMAL')
const criado = ref<{ codigo: number, pontos: number | null } | null>(null)
const enviando = ref(false)

const tipoId = useId()
const opcoesTipo: { valor: TipoProduto, chave: 'tipoNormal' | 'tipoDestaque' }[] = [
  { valor: 'NORMAL', chave: 'tipoNormal' },
  { valor: 'DESTAQUE', chave: 'tipoDestaque' },
]

const precoTexto = computed(() => (centavos.value ? formatarPreco(centavos.value / 100, locale.value) : ''))

// formata direto no campo: se o valor formatado não muda (ex.: digitou uma letra), o Vue não redesenha
function mascararPreco(evento: Event) {
  const campo = evento.target as HTMLInputElement
  centavos.value = centavosDe(campo.value)
  campo.value = precoTexto.value
  erroPreco.value = null
}

watch(codigoTexto, () => {
  erroCodigo.value = null
})

const codigoPrevia = computed(() => (validarCodigo(codigoTexto.value) ? null : Number(codigoTexto.value)))

// o detail da API ainda vem como chave
function mostrarErroDaApi(problema: ProblemDetail, codigo: number) {
  if (problema.status === 409) {
    erroCodigo.value = { chave: 'paginas.novoProduto.erros.codigoDuplicado', parametros: { codigo } }
    return
  }
  // no 400 o campo vem como caminho (ex.: dados.preco); vale o último trecho
  const campos = new Set(problema.erros?.map(e => e.campo.split('.').pop()))
  if (problema.status === 400 && (campos.has('codigo') || campos.has('preco'))) {
    if (campos.has('codigo')) erroCodigo.value = { chave: 'paginas.novoProduto.erros.codigoInvalido' }
    if (campos.has('preco')) erroPreco.value = { chave: 'paginas.novoProduto.erros.precoObrigatorio' }
    return
  }
  erroGeral.value = { chave: problema.status === 0 ? 'erros.rede' : 'erros.generico' }
}

// guarda a chave, e não o texto, para a mensagem acompanhar a troca de idioma
const traduzir = (m: Mensagem | null) => (m ? t(m.chave, m.parametros ?? {}) : undefined)

function validar(): boolean {
  const codigo = validarCodigo(codigoTexto.value)
  erroCodigo.value = codigo === 'obrigatorio'
    ? { chave: 'paginas.novoProduto.erros.codigoObrigatorio' }
    : codigo === 'invalido' ? { chave: 'paginas.novoProduto.erros.codigoInvalido' } : null
  const preco = validarPreco(centavos.value)
  erroPreco.value = preco === 'obrigatorio'
    ? { chave: 'paginas.novoProduto.erros.precoObrigatorio' }
    : preco === 'acimaDoLimite' ? { chave: 'paginas.novoProduto.erros.precoAcimaDoLimite', parametros: { maximo: formatarPreco(9_999_999_999.99, locale.value) } } : null
  return !erroCodigo.value && !erroPreco.value
}

async function cadastrar() {
  criado.value = null
  erroGeral.value = null
  if (!validar() || enviando.value) return
  const enviado = { texto: codigoTexto.value, centavos: centavos.value, tipo: tipo.value }
  const codigo = Number(enviado.texto.trim())
  enviando.value = true
  try {
    const produto = await cadastrarProduto(codigo, enviado.centavos / 100, enviado.tipo)
    registrar(produto)
    criado.value = { codigo: produto.codigo, pontos: produto.tipo === 'DESTAQUE' ? produto.pontuacao : null }
    // só limpa se o vendedor não começou a digitar o próximo produto durante o envio
    if (codigoTexto.value === enviado.texto && centavos.value === enviado.centavos && tipo.value === enviado.tipo) {
      codigoTexto.value = ''
      centavos.value = 0
      tipo.value = 'NORMAL'
    }
  }
  catch (erro) {
    mostrarErroDaApi(erro as ProblemDetail, codigo)
  }
  finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="pagina">
    <KBreadcrumb
      :itens="[
        { texto: t('vendedor.titulo'), to: '/vendedor' },
        { texto: t('paginas.novoProduto.titulo') },
      ]"
    />
    <h1 class="heading-lg">
      {{ t('paginas.novoProduto.titulo') }}
    </h1>
    <p class="body texto">
      {{ t('paginas.novoProduto.texto') }}
    </p>

    <div class="conteudo">
      <div class="coluna">
        <KAlert
          v-if="criado !== null"
          tipo="sucesso"
          class="aviso"
        >
          <span>{{ criado.pontos !== null ? t('paginas.novoProduto.sucessoDestaque', { codigo: criado.codigo, pontos: criado.pontos }) : t('paginas.novoProduto.sucesso', { codigo: criado.codigo }) }}</span>
          <KButton
            variante="secundario"
            :to="`/vendedor/estoque?codigo=${criado.codigo}`"
          >
            {{ t('paginas.novoProduto.reporEstoque') }}
          </KButton>
        </KAlert>
        <KAlert
          v-if="erroGeral"
          tipo="erro"
        >
          {{ traduzir(erroGeral) }}
        </KAlert>

        <form
          class="formulario"
          novalidate
          @submit.prevent="cadastrar"
        >
          <KInput
            v-model="codigoTexto"
            :label="t('paginas.novoProduto.codigo')"
            :erro="traduzir(erroCodigo)"
            :placeholder="t('paginas.novoProduto.codigoExemplo')"
            inputmode="numeric"
            autocomplete="off"
          />
          <KInput
            :model-value="precoTexto"
            :label="t('paginas.novoProduto.preco')"
            :erro="traduzir(erroPreco)"
            :placeholder="formatarPreco(0, locale)"
            inputmode="numeric"
            autocomplete="off"
            @input="mascararPreco"
          />
          <div
            class="tipo"
            role="radiogroup"
            :aria-labelledby="tipoId"
          >
            <span
              :id="tipoId"
              class="rotulo"
            >{{ t('paginas.novoProduto.tipo') }}</span>
            <div class="opcoes">
              <label
                v-for="opcao in opcoesTipo"
                :key="opcao.valor"
                class="opcao"
                :class="{ marcada: tipo === opcao.valor }"
              >
                <input
                  v-model="tipo"
                  type="radio"
                  name="tipo-produto"
                  :value="opcao.valor"
                >
                <span class="opcao-texto">
                  <span class="opcao-titulo">{{ t(`paginas.novoProduto.${opcao.chave}`) }}</span>
                  <span class="caption opcao-descricao">{{ t(`paginas.novoProduto.${opcao.chave}Texto`) }}</span>
                </span>
              </label>
            </div>
          </div>
          <KButton
            type="submit"
            :disabled="enviando"
            class="enviar"
          >
            {{ t('paginas.novoProduto.cadastrar') }}
          </KButton>
        </form>
      </div>

      <section
        v-if="codigoPrevia !== null"
        class="previa"
        :aria-label="t('paginas.novoProduto.previa')"
      >
        <h2 class="label">
          {{ t('paginas.novoProduto.previa') }}
        </h2>
        <p class="caption texto">
          {{ t('paginas.novoProduto.previaTexto') }}
        </p>
        <!-- só ilustração: o produto ainda não existe, então link e botão do card ficam inativos -->
        <div
          inert
          class="cartao"
        >
          <ProductCard
            :codigo="codigoPrevia"
            :preco="centavos / 100"
            :estoque="0"
          />
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.pagina { display: flex; flex-direction: column; gap: var(--spacing-4); }
.texto { color: var(--color-text-secondary); }

.conteudo {
  display: grid;
  grid-template-columns: minmax(0, 480px) 232px;
  align-items: start;
  gap: var(--spacing-12);
}

.coluna { display: flex; flex-direction: column; gap: var(--spacing-4); }

.aviso {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-4);
}

.formulario {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-5);
  padding: var(--spacing-6);
  border: 1px solid var(--color-border-default);
  border-radius: var(--radius-sm);
  background: var(--color-bg-surface);
}

.enviar { align-self: flex-start; }

.tipo { display: flex; flex-direction: column; gap: var(--spacing-2); }
.rotulo { font-size: 14px; line-height: 20px; font-weight: 600; }
.opcoes { display: grid; grid-template-columns: 1fr 1fr; gap: var(--spacing-3); }

.opcao {
  display: flex;
  align-items: flex-start;
  gap: var(--spacing-2);
  padding: var(--spacing-3);
  border: 1px solid var(--color-border-field);
  border-radius: var(--radius-sm);
  background: var(--color-bg-surface);
  cursor: pointer;
}

/* a borda de 2px vem do anel, para o cartão não mudar de tamanho ao marcar */
.opcao.marcada {
  border-color: var(--color-border-brand);
  background: var(--color-bg-info);
  box-shadow: 0 0 0 1px var(--color-border-brand);
}
.opcao:has(:focus-visible) { outline: 3px solid var(--color-border-focus); outline-offset: 2px; }

.opcao input {
  flex: none;
  width: 16px;
  height: 16px;
  margin: 3px 0 0;
  appearance: none;
  border: 1px solid var(--color-border-field);
  border-radius: var(--radius-full);
  background: var(--color-bg-surface);
  cursor: pointer;
}
.opcao input:checked {
  border: 5px solid var(--color-bg-brand);
  background: var(--color-bg-surface);
}
.opcao input:focus-visible { outline: none; }

.opcao-texto { display: flex; flex-direction: column; gap: var(--spacing-1); min-width: 0; }
.opcao-titulo { font-weight: 600; }
.opcao-descricao { color: var(--color-text-secondary); }

.previa { display: flex; flex-direction: column; gap: var(--spacing-2); }
.cartao { margin-top: var(--spacing-2); }

@media (max-width: 767px) {
  .conteudo { grid-template-columns: 1fr; gap: var(--spacing-8); }
  .enviar { align-self: stretch; }
  .opcoes { grid-template-columns: 1fr; }
  .aviso { flex-direction: column; align-items: flex-start; }
}
</style>
