<script setup lang="ts">
defineProps<{ tipo: 'em-estoque' | 'ultimas' | 'esgotado' | 'novo' | 'destaque' | 'importado' }>()
</script>

<template>
  <span
    class="selo"
    :class="tipo"
  ><slot /></span>
</template>

<style scoped>
.selo {
  display: inline-flex;
  align-items: center;
  align-self: flex-start;
  padding: 2px 10px;
  border-radius: var(--radius-full);
  font-size: 13px;
  line-height: 18px;
  font-weight: 700;
  white-space: nowrap;
}

.em-estoque { background: var(--color-bg-success); color: var(--color-text-success); }
.ultimas { background: var(--color-bg-warning); color: var(--color-text-warning); }
.esgotado { background: var(--color-bg-danger); color: var(--color-text-danger-strong); }
.destaque { background: var(--color-bg-info); color: var(--color-text-brand); }
.importado {
  padding: 4px 12px;
  background: var(--color-bg-inverse);
  color: var(--color-text-on-brand);
}
.novo { background: var(--color-bg-accent); color: var(--color-text-on-accent); }
</style>
