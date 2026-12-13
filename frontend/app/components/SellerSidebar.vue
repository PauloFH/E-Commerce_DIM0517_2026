<script setup lang="ts">
const { t } = useI18n()

const itens = [
  { to: '/vendedor', icone: 'inicio', chave: 'visaoGeral' },
  { to: '/vendedor/produtos/novo', icone: 'mais', chave: 'novoProduto' },
  { to: '/vendedor/estoque', icone: 'estoque', chave: 'gerenciarEstoque', curto: 'estoqueCurto' },
] as const
</script>

<template>
  <nav
    class="menu"
    :aria-label="t('vendedor.menu')"
  >
    <div class="cabecalho">
      <p class="heading-sm">
        {{ t('vendedor.titulo') }}
      </p>
      <p class="caption legenda">
        {{ t('vendedor.legenda') }}
      </p>
    </div>

    <ul>
      <li
        v-for="item in itens"
        :key="item.to"
      >
        <NuxtLink
          :to="item.to"
          class="item"
          :aria-label="'curto' in item ? t(`vendedor.${item.chave}`) : undefined"
        >
          <KIcon
            :nome="item.icone"
            :tamanho="20"
          />
          <template v-if="'curto' in item">
            <span class="so-desktop">{{ t(`vendedor.${item.chave}`) }}</span>
            <span class="so-celular">{{ t(`vendedor.${item.curto}`) }}</span>
          </template>
          <template v-else>
            {{ t(`vendedor.${item.chave}`) }}
          </template>
        </NuxtLink>
      </li>
    </ul>

    <hr>
    <NuxtLink
      to="/"
      class="item voltar"
    >
      <KIcon
        nome="loja"
        :tamanho="20"
      />
      {{ t('vendedor.voltarLoja') }}
    </NuxtLink>
  </nav>
</template>

<style scoped>
.menu {
  width: 264px;
  flex: none;
  padding: 16px 12px;
  border: 1px solid var(--color-border-default);
  border-radius: var(--radius-sm);
  background: var(--color-bg-surface);
}

.cabecalho { padding: 0 var(--spacing-3) var(--spacing-3); }
.legenda { color: var(--color-text-secondary); }

.item {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  min-height: 44px;
  padding: 0 var(--spacing-3);
  border-radius: var(--radius-sm);
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
}

.item:hover { background: var(--color-bg-info); }
.item[aria-current='page'] { background: var(--color-bg-info); color: var(--color-text-info); }

hr {
  margin: var(--spacing-2) var(--spacing-3);
  border: 0;
  border-top: 1px solid var(--color-border-default);
}

.so-celular { display: none; }

/* no celular a barra lateral vira uma barra horizontal rente ao cabeçalho */
@media (max-width: 767px) {
  .menu {
    width: auto;
    margin-inline: calc(-1 * var(--spacing-4));
    padding: 0 var(--spacing-3);
    border-width: 0 0 1px;
    border-radius: 0;
  }

  .cabecalho,
  hr,
  .voltar { display: none; }

  ul { display: flex; overflow-x: auto; }

  .item {
    flex: none;
    gap: var(--spacing-2);
    min-height: 48px;
    padding: 0 var(--spacing-2);
    border-bottom: 3px solid transparent;
    border-radius: 0;
    white-space: nowrap;
  }

  .item:hover { background: none; }

  .item[aria-current='page'] {
    background: none;
    border-bottom-color: var(--color-border-brand);
    color: var(--color-text-brand);
  }

  .item:focus-visible { outline-offset: -3px; }
  .so-desktop { display: none; }
  .so-celular { display: inline; }
}
</style>
