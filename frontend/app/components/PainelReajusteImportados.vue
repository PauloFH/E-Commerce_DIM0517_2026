<script setup lang="ts">
import type { ProblemDetail, ProdutoReajustado } from '~/utils/api'

interface Lote {
  taxa: number
  itens: ProdutoReajustado[]
}

const { t, locale } = useI18n()
const { consultarReajuste, reajustarImportados } = useLoja()
const { registrar } = useProdutosConhecidos()

const tituloId = useId()
const formulario = ref<HTMLFormElement>()
const precos = ref<HTMLElement>()
const taxaTexto = ref('')
const temImportados = ref<boolean>()
const revisao = ref<Lote>()
const resultado = ref<Lote>()
const pendencia = ref<'consulta' | 'revisao' | 'aplicacao'>()
const erroTaxa = ref<string>()
const erroGeral = ref<string>()
const loteExibido = computed(() => revisao.value ?? resultado.value)

watch(taxaTexto, () => {
  revisao.value = undefined
  erroTaxa.value = undefined
})

function formatarTaxa(taxa: number) {
  return new Intl.NumberFormat(locale.value, { style: 'percent', maximumFractionDigits: 20 }).format(taxa / 100)
}

function mostrarErro(erro: unknown, aplicando = false) {
  const problema = erro as ProblemDetail
  if (problema.codigoErro === 'produto.reajuste.preco.limite.excedido') {
    erroTaxa.value = 'reajusteImportados.limitePreco'
  }
  else if (problema.status === 400 && problema.erros?.some(item => item.campo === 'taxa')) {
    erroTaxa.value = 'reajusteImportados.taxaInvalida'
  }
  else if (aplicando && (problema.status === 0 || problema.status >= 500)) {
    erroGeral.value = 'reajusteImportados.aplicacaoIncerta'
  }
  else {
    erroGeral.value = problema.status === 0 ? 'erros.rede' : 'erros.generico'
  }
}

async function consultar() {
  if (pendencia.value) return
  erroGeral.value = undefined
  pendencia.value = 'consulta'

  try {
    temImportados.value = (await consultarReajuste()).length > 0
  }
  catch (erro) {
    mostrarErro(erro)
  }
  finally {
    pendencia.value = undefined
  }
}

async function revisar() {
  if (pendencia.value || !temImportados.value || revisao.value) return

  const texto = taxaTexto.value.trim()
  const taxa = Number(texto.replace(',', '.'))
  erroGeral.value = undefined
  if (!/^(?:\d+(?:[.,]\d+)?|[.,]\d+)$/.test(texto) || !Number.isFinite(taxa) || taxa <= 0) {
    erroTaxa.value = 'reajusteImportados.taxaInvalida'
    formulario.value?.querySelector('input')?.focus()
    return
  }

  resultado.value = undefined
  pendencia.value = 'revisao'
  try {
    const itens = await consultarReajuste(taxa)
    temImportados.value = itens.length > 0
    if (itens.length) revisao.value = { taxa, itens }
  }
  catch (erro) {
    mostrarErro(erro)
  }
  finally {
    pendencia.value = undefined
  }

  if (revisao.value) {
    await nextTick()
    precos.value?.focus()
  }
}

function cancelar() {
  revisao.value = undefined
  formulario.value?.querySelector('input')?.focus()
}

async function aplicar() {
  const lote = revisao.value
  if (pendencia.value || !lote) return
  pendencia.value = 'aplicacao'

  try {
    const itens = await reajustarImportados(lote.taxa)
    temImportados.value = itens.length > 0
    if (itens.length) resultado.value = { taxa: lote.taxa, itens }

    for (const { codigo, preco } of itens) {
      registrar({ codigo, preco, tipo: 'IMPORTADO', pontuacao: null })
    }
    taxaTexto.value = ''
  }
  catch (erro) {
    mostrarErro(erro, true)
  }
  finally {
    revisao.value = undefined
    pendencia.value = undefined
  }

  if (resultado.value) {
    await nextTick()
    precos.value?.focus()
  }
}

onMounted(consultar)
</script>

<template>
  <section
    class="painel"
    :aria-labelledby="tituloId"
  >
    <h2
      :id="tituloId"
      class="heading-sm"
    >
      {{ t('reajusteImportados.titulo') }}
    </h2>
    <p class="body descricao">
      {{ t('reajusteImportados.descricao') }}
    </p>
    <KAlert
      v-if="erroGeral"
      tipo="erro"
    >
      {{ t(erroGeral) }}
    </KAlert>
    <KAlert
      v-if="temImportados === false"
      tipo="info"
    >
      {{ t('reajusteImportados.vazio') }}
    </KAlert>
    <KAlert
      v-if="resultado"
      tipo="sucesso"
    >
      {{ t('reajusteImportados.sucesso', { taxa: formatarTaxa(resultado.taxa), n: resultado.itens.length }, resultado.itens.length) }}
    </KAlert>

    <form
      ref="formulario"
      class="formulario"
      novalidate
      @submit.prevent="revisar"
    >
      <div class="taxa">
        <KInput
          v-model="taxaTexto"
          :label="t('reajusteImportados.taxa')"
          :placeholder="t('reajusteImportados.exemplo')"
          :erro="erroTaxa ? t(erroTaxa) : undefined"
          :disabled="!!pendencia"
          inputmode="decimal"
          autocomplete="off"
        />
        <KButton
          v-if="temImportados === undefined && erroGeral"
          @click="consultar"
        >
          {{ t('reajusteImportados.tentarNovamente') }}
        </KButton>
        <KButton
          v-else-if="!revisao"
          type="submit"
          :disabled="temImportados !== true"
          :carregando="pendencia === 'consulta' || pendencia === 'revisao'"
        >
          {{ t('reajusteImportados.revisar') }}
        </KButton>
      </div>

      <div
        v-if="loteExibido"
        ref="precos"
        class="precos"
        :class="{ resultado: !!resultado }"
        tabindex="-1"
      >
        <table>
          <caption class="visually-hidden">
            {{ t('reajusteImportados.titulo') }}
          </caption>
          <thead>
            <tr>
              <th scope="col">
                {{ t('reajusteImportados.codigo') }}
              </th>
              <th scope="col">
                {{ t(resultado ? 'reajusteImportados.precoAnterior' : 'reajusteImportados.precoAtual') }}
              </th>
              <th scope="col">
                {{ t('reajusteImportados.novoPreco') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="item in loteExibido.itens"
              :key="item.codigo"
            >
              <th scope="row">
                {{ item.codigo }}
              </th>
              <td>{{ formatarPreco(item.precoAnterior, locale) }}</td>
              <td class="preco-novo">
                {{ formatarPreco(item.preco, locale) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <template v-if="revisao">
        <KAlert tipo="atencao">
          {{ t('reajusteImportados.atencao', { taxa: formatarTaxa(revisao.taxa), n: revisao.itens.length }, revisao.itens.length) }}
        </KAlert>
        <div class="acoes">
          <KButton
            :carregando="pendencia === 'aplicacao'"
            @click="aplicar"
          >
            {{ t('reajusteImportados.aplicar', { taxa: formatarTaxa(revisao.taxa) }) }}
          </KButton>
          <KButton
            variante="secundario"
            :disabled="!!pendencia"
            @click="cancelar"
          >
            {{ t('reajusteImportados.cancelar') }}
          </KButton>
        </div>
      </template>
    </form>
  </section>
</template>

<style scoped>
.painel,
.formulario {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-4);
}

.painel {
  padding: var(--spacing-6);
  border: 1px solid var(--color-border-default);
  border-radius: var(--spacing-3);
  background: var(--color-bg-surface);
}

.descricao { color: var(--color-text-secondary); }
.taxa, .acoes { display: flex; flex-wrap: wrap; gap: var(--spacing-3); }
.taxa { align-items: end; gap: var(--spacing-4); }
.taxa :deep(.campo) { width: min(100%, 260px); }
.precos {
  overflow-x: auto;
  border: 1px solid var(--color-border-default);
  border-radius: var(--spacing-3);
}
.resultado { order: -1; }

table { width: 100%; table-layout: auto; border-collapse: collapse; }
th, td { width: 33.33%; padding: var(--spacing-3) var(--spacing-4); text-align: start; }
thead th { background: var(--color-bg-page); color: var(--color-text-secondary); font-weight: 600; }
tbody th { font-weight: 400; }
td { white-space: nowrap; }
.preco-novo { color: var(--color-text-brand); font-weight: 600; }

@media (max-width: 767px) {
  .painel { padding: var(--spacing-4); }
  .taxa, .acoes { flex-direction: column; align-items: stretch; }
  .taxa :deep(.campo) { width: 100%; }
  th, td { padding: var(--spacing-2); }
}
</style>
