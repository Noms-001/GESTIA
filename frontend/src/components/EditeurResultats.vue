<script setup lang="ts">
import { ref, useTemplateRef } from 'vue'
import type { Resultat } from '@/types/activite'

const resultats = defineModel<Resultat[]>({ required: true })

const champ = useTemplateRef<HTMLInputElement>('champ')
const texte = ref('')

function ajouter() {
  const designation = texte.value.trim()
  if (designation) resultats.value.push({ id: null, designation })
  texte.value = ''
}

function retirer(index: number) {
  resultats.value.splice(index, 1)
  champ.value?.focus()
}

defineExpose({ focus: () => champ.value?.focus() })
</script>

<template>
  <div class="editeur">
    <ul v-if="resultats.length" class="elements">
      <li v-for="(resultat, index) in resultats" :key="index" class="champ">
        <input
          v-model="resultat.designation"
          maxlength="255"
          autocomplete="off"
          :aria-label="`Résultat intermédiaire ${index + 1}`"
        />
        <button
          type="button"
          class="retirer"
          :aria-label="`Supprimer le résultat ${resultat.designation}`"
          @click="retirer(index)"
        >
          ×
        </button>
      </li>
    </ul>
    <!-- Un texte tapé sans appuyer sur Entrée est ajouté en quittant le champ. -->
    <div class="champ">
      <input
        id="nouveau-resultat"
        ref="champ"
        v-model="texte"
        maxlength="255"
        autocomplete="off"
        aria-label="Nouveau résultat intermédiaire"
        placeholder="Saisir un résultat puis Entrée"
        @keydown.enter.prevent="ajouter"
        @blur="ajouter"
      />
    </div>
  </div>
</template>
