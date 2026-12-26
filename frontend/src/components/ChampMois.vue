<script setup lang="ts">
import { computed } from 'vue'

/**
 * Mois (2026-06) ou trimestre (2026-T2) et son année, en deux listes : le champ mois du
 * navigateur n'existe ni dans Firefox ni dans Safari.
 */
const valeur = defineModel<string>({ required: true })
const props = defineProps<{ id: string; libelle: string; annees: number[]; trimestre?: boolean }>()

const MOIS = Array.from({ length: 12 }, (_, index) => ({
  code: String(index + 1).padStart(2, '0'),
  nom: new Date(2000, index).toLocaleDateString('fr-FR', { month: 'long' }),
}))
const TRIMESTRES = ['T1', 'T2', 'T3', 'T4'].map((code) => ({ code, nom: code }))

const options = computed(() => (props.trimestre ? TRIMESTRES : MOIS))
const annee = computed({
  get: () => valeur.value.split('-')[0] ?? '',
  set: (choix) => (valeur.value = `${choix}-${partie.value}`),
})
const partie = computed({
  get: () => valeur.value.split('-')[1] ?? '',
  set: (choix) => (valeur.value = `${annee.value}-${choix}`),
})
</script>

<template>
  <div class="champ">
    <label :for="id">{{ libelle }}</label>
    <div class="listes">
      <select :id="id" v-model="partie">
        <option v-for="option in options" :key="option.code" :value="option.code">
          {{ option.nom }}
        </option>
      </select>
      <select v-model="annee" :aria-label="`${libelle} : année`">
        <option v-for="a in annees" :key="a" :value="String(a)">{{ a }}</option>
      </select>
    </div>
  </div>
</template>

<style scoped>
.listes {
  display: flex;
  gap: 0.5rem;
}
</style>
