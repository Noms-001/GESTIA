<script setup lang="ts">
/** Page affichée, à partir de 0. */
const page = defineModel<number>({ required: true })
defineProps<{ pages: number; libelle: string }>()
</script>

<template>
  <nav v-if="pages > 1" class="pagination" :aria-label="libelle">
    <button type="button" class="secondaire" :disabled="page === 0" @click="page--">
      Précédent
    </button>
    <span aria-live="polite">Page {{ page + 1 }} sur {{ pages }}</span>
    <button type="button" class="secondaire" :disabled="page >= pages - 1" @click="page++">
      Suivant
    </button>
  </nav>
</template>

<style scoped>
.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 0.75rem;
}
</style>
