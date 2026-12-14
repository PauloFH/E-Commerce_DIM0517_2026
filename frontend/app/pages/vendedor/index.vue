<script setup lang="ts">
definePageMeta({ layout: 'vendedor' })

const { t, locale } = useI18n()
const { produtos } = useProdutosConhecidos()

useHead({ title: () => `${t('painelProdutos.seo')} · kompraki` })

const rotuloSelo = (estoque?: number) => {
  const selo = seloEstoque(estoque)
  if (selo === 'em-estoque') return t('selo.emEstoque')
  if (selo === 'ultimas') return t('selo.ultimas', estoque!)
  return t('selo.esgotado')
}
</script>

<template>
  <div class="pagina">
    <KBreadcrumb
      :itens="[
        { texto: t('vendedor.titulo'), to: '/vendedor' },
        { texto: t('painelProdutos.titulo') },
      ]"
    />

    <div class="titulo-linha">
      <h1 class="heading-lg">
        {{ t('painelProdutos.titulo') }}
      </h1>
      <div class="acoes-topo">
        <KButton
          variante="secundario"
          to="/vendedor/estoque"
        >
          {{ t('vendedor.gerenciarEstoque') }}
        </KButton>
        <KButton
          variante="primario"
          to="/vendedor/produtos/novo"
        >
          {{ t('vendedor.novoProduto') }}
        </KButton>
      </div>
    </div>

    <KAlert tipo="info">
      <span class="aviso-tabela">{{ t('painelProdutos.aviso') }}</span>
      <span class="aviso-cards">{{ t('painelProdutos.avisoCelular') }}</span>
    </KAlert>

    <div class="tabela-caixa">
      <table role="table">
        <caption class="visually-hidden">
          {{ t('painelProdutos.tabela') }}
        </caption>
        <thead role="rowgroup">
          <tr role="row">
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.codigo') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.preco') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.estoque') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.tipo') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.pontos') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.situacao') }}
            </th>
            <th
              scope="col"
              role="columnheader"
              class="label"
            >
              {{ t('painelProdutos.acoes') }}
            </th>
          </tr>
        </thead>
        <tbody role="rowgroup">
          <tr
            v-if="!produtos.length"
            role="row"
          >
            <td
              colspan="7"
              role="cell"
              class="vazio body"
            >
              {{ t('painelProdutos.vazio') }}
            </td>
          </tr>
          <tr
            v-for="p in produtos"
            :key="p.codigo"
            role="row"
          >
            <th
              scope="row"
              role="rowheader"
              class="body codigo"
              :data-rotulo="t('painelProdutos.codigo')"
            >
              {{ p.codigo }}
            </th>
            <td
              class="body numero preco"
              role="cell"
              :data-rotulo="t('painelProdutos.preco')"
            >
              {{ p.preco !== undefined ? formatarPreco(p.preco, locale) : t('painelProdutos.desconhecido') }}
            </td>
            <td
              class="body numero estoque"
              role="cell"
              :data-rotulo="t('painelProdutos.estoque')"
            >
              {{ p.estoque ?? t('painelProdutos.desconhecido') }}
            </td>
            <td
              class="tipo"
              :class="{ 'com-selo-tipo': p.tipo === 'DESTAQUE' || p.tipo === 'IMPORTADO' }"
              role="cell"
              :data-rotulo="t('painelProdutos.tipo')"
            >
              <KBadge
                v-if="p.tipo === 'DESTAQUE'"
                tipo="destaque"
              >
                {{ t('selo.destaque') }}
              </KBadge>
              <KBadge
                v-else-if="p.tipo === 'IMPORTADO'"
                tipo="importado"
              >
                {{ t('selo.importado') }}
              </KBadge>
              <span
                v-else
                class="secundario"
              >{{ p.tipo === 'NORMAL' ? t('painelProdutos.tipoNormal') : t('painelProdutos.desconhecido') }}</span>
              <!-- só no card do celular, no lugar das colunas Tipo e Pontos -->
              <span
                v-if="p.tipo === 'DESTAQUE' && p.pontuacao !== undefined"
                class="pontos-card"
              >
                <strong>{{ t('painelProdutos.pontosValor', p.pontuacao) }}</strong>
                <span class="caption secundario">{{ t('painelProdutos.pontosLegenda') }}</span>
              </span>
            </td>
            <td
              class="body numero pontos"
              :class="{ secundario: p.tipo !== 'DESTAQUE' || p.pontuacao === undefined }"
              role="cell"
              :data-rotulo="t('painelProdutos.pontos')"
            >
              {{ p.tipo === 'DESTAQUE' ? (p.pontuacao ?? t('painelProdutos.desconhecido')) : t('painelProdutos.desconhecido') }}
            </td>
            <td
              class="situacao"
              role="cell"
            >
              <KBadge
                v-if="seloEstoque(p.estoque)"
                :tipo="seloEstoque(p.estoque)!"
              >
                {{ rotuloSelo(p.estoque) }}
              </KBadge>
              <span
                v-else
                class="caption"
              >{{ t('painelProdutos.situacaoDesconhecida') }}</span>
            </td>
            <td
              class="acoes"
              role="cell"
            >
              <KButton
                variante="texto"
                :to="`/vendedor/estoque?codigo=${p.codigo}`"
                :aria-label="t('painelProdutos.reporProduto', { codigo: p.codigo })"
              >
                {{ t('painelProdutos.repor') }}
              </KButton>
              <KButton
                variante="texto"
                :to="`/vendedor/estoque?codigo=${p.codigo}&aba=baixa`"
                :aria-label="t('painelProdutos.baixaProduto', { codigo: p.codigo })"
              >
                {{ t('painelProdutos.baixa') }}
              </KButton>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <PainelReajusteImportados />
  </div>
</template>

<style scoped>
.pagina { display: flex; flex-direction: column; gap: var(--spacing-4); }

.titulo-linha {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-4);
}

.acoes-topo { display: flex; flex-wrap: wrap; gap: var(--spacing-3); }

.tabela-caixa {
  overflow-x: auto;
  border: 1px solid var(--color-border-default);
  border-radius: var(--radius-sm);
  background: var(--color-bg-surface);
}

table { width: 100%; border-collapse: collapse; }

th,
td {
  padding: var(--spacing-3) var(--spacing-4);
  border-bottom: 1px solid var(--color-border-default);
  text-align: left;
  vertical-align: middle;
}

tbody tr:last-child > * { border-bottom: 0; }
thead th { background: var(--color-bg-page); }
.numero { font-variant-numeric: tabular-nums; }
.secundario { color: var(--color-text-secondary); }
.pontos-card,
.aviso-cards { display: none; }
.acoes { white-space: nowrap; }
.vazio { padding: var(--spacing-8) var(--spacing-4); text-align: center; color: var(--color-text-secondary); }

/* no celular cada linha da tabela vira um card, sem repetir o markup */
@media (max-width: 767px) {
  .aviso-tabela { display: none; }
  .aviso-cards { display: inline; }

  .tabela-caixa {
    overflow: visible;
    border: 0;
    background: none;
  }

  table,
  tbody { display: block; }
  /* some da tela, mas os cabeçalhos continuam para o leitor de tela */
  thead {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
  }
  tbody { display: flex; flex-direction: column; gap: var(--spacing-3); }

  tr {
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: center;
    row-gap: var(--spacing-4);
    padding: var(--spacing-4) var(--spacing-4) 0;
    overflow: hidden;
    border: 1px solid var(--color-border-default);
    border-radius: var(--radius-sm);
    background: var(--color-bg-surface);
  }

  th,
  td { display: block; padding: 0; border: 0; }

  /* Os cards só reservam a linha do tipo para produtos com selo. */
  .codigo { order: 1; }
  .situacao { order: 2; }
  .tipo { order: 3; }
  .preco { order: 4; }
  .estoque { order: 5; }
  .acoes { order: 6; }
  .pontos { display: none; }
  .tipo:not(.com-selo-tipo) { display: none; }
  .tipo.com-selo-tipo {
    display: flex;
    grid-column: 1 / -1;
    align-items: center;
    gap: var(--spacing-3);
  }
  .pontos-card { display: inline-flex; align-items: baseline; gap: var(--spacing-2); }

  .codigo,
  .preco,
  .estoque {
    font-size: 16px;
    line-height: 24px;
    font-weight: 600;
  }

  .codigo { font-size: 19px; line-height: 26px; font-weight: 700; }

  .codigo::before,
  .preco::before,
  .estoque::before {
    display: block;
    color: var(--color-text-secondary);
    font-size: 13px;
    line-height: 18px;
    font-weight: 500;
    content: attr(data-rotulo);
  }

  .situacao { justify-self: end; }

  .acoes {
    display: flex;
    grid-column: 1 / -1;
    margin-inline: calc(-1 * var(--spacing-4));
    border-top: 1px solid var(--color-border-default);
  }

  .acoes :deep(.botao) { flex: 1; min-width: 0; }
  /* o card recorta o que passa da borda: o anel de foco fica por dentro */
  .acoes :deep(.botao:focus-visible) { outline-offset: -3px; }
  .vazio { grid-column: 1 / -1; padding: var(--spacing-8) 0; }
}
</style>
