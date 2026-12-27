<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import { LIBELLES_TYPE_INDICATEUR, type Indicateur, type TypeIndicateur } from '@/types/activite'

/** Une liste déroulante par indicateur choisi, suivie d'une liste vide pour en choisir un autre. */
const choisis = defineModel<Indicateur[]>({ required: true })

const editeur = useTemplateRef<HTMLElement>('editeur')
const indicateurs = ref<Indicateur[]>([])
const erreur = ref('')

onMounted(async () => {
  try {
    indicateurs.value = await activiteService.listerIndicateurs()
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

/** Indicateurs du type demandé, sans ceux déjà choisis dans les autres listes. */
function options(type: TypeIndicateur, index: number) {
  const actuel = choisis.value[index]
  const disponibles = indicateurs.value.filter(
    (i) => i.id !== actuel?.id && !choisis.value.some((choisi) => choisi.id === i.id),
  )
  return [...(actuel ? [actuel] : []), ...disponibles]
    .filter((i) => i.type === type)
    .sort((a, b) => a.code.localeCompare(b.code))
}

function choisir(index: number, evenement: Event) {
  const id = Number((evenement.target as HTMLSelectElement).value)
  const indicateur = indicateurs.value.find((i) => i.id === id)
  if (indicateur) choisis.value.splice(index, 1, indicateur)
  else choisis.value.splice(index, 1)
}

function focus() {
  const listes = editeur.value?.querySelectorAll('select')
  listes?.[listes.length - 1]?.focus()
}

async function retirer(index: number) {
  choisis.value.splice(index, 1)
  await nextTick()
  focus()
}

defineExpose({ focus })
</script>

<template>
  <div ref="editeur" class="editeur">
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <ul class="elements">
      <li v-for="(indicateur, index) in [...choisis, null]" :key="index" class="champ">
        <select
          :value="indicateur?.id ?? ''"
          :aria-label="`Indicateur ${index + 1}`"
          @change="choisir(index, $event)"
        >
          <option value="">Choisir un indicateur</option>
          <optgroup
            v-for="(libelle, type) in LIBELLES_TYPE_INDICATEUR"
            :key="type"
            :label="libelle"
          >
            <option v-for="option in options(type, index)" :key="option.id" :value="option.id">
              {{ option.code }} – {{ option.designation }}
            </option>
          </optgroup>
        </select>
        <button
          v-if="indicateur"
          type="button"
          class="retirer"
          :aria-label="`Retirer l'indicateur ${indicateur.code}`"
          @click="retirer(index)"
        >
          ×
        </button>
      </li>
    </ul>
  </div>
</template>
