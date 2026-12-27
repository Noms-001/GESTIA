<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef, watch } from 'vue'

export interface Suggestion {
  id: number
  code: string
  designation: string
}

const props = defineProps<{
  id: string
  options: Suggestion[]
  /** Nom de l'élément proposé à la création, par exemple « l'objectif ». */
  libelleAjout: string
  placeholder?: string
  disabled?: boolean
  invalide?: boolean
  decritPar?: string
}>()
const emit = defineEmits<{ ajouter: [texte: string] }>()
const selection = defineModel<number | null>({ required: true })

const champ = useTemplateRef<HTMLInputElement>('champ')
const liste = useTemplateRef<HTMLUListElement>('liste')
const texte = ref('')
const ouvert = ref(false)
const actif = ref(0)

const optionChoisie = computed(() => props.options.find((o) => o.id === selection.value))
const libelle = (option: Suggestion) => `${option.code} – ${option.designation}`

watch(
  optionChoisie,
  (option) => {
    texte.value = option ? libelle(option) : ''
  },
  { immediate: true },
)

const normaliser = (valeur: string) =>
  valeur
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()

/** Le libellé de l'élément déjà choisi ne filtre pas la liste. */
const recherche = computed(() =>
  optionChoisie.value && texte.value === libelle(optionChoisie.value) ? '' : texte.value.trim(),
)
const resultats = computed(() => {
  const mots = normaliser(recherche.value).split(/\s+/)
  return props.options.filter((option) => {
    const contenu = normaliser(libelle(option))
    return mots.every((mot) => contenu.includes(mot))
  })
})

watch(actif, async () => {
  await nextTick()
  liste.value?.children[actif.value]?.scrollIntoView({ block: 'nearest' })
})

function ouvrir() {
  if (ouvert.value) return
  ouvert.value = true
  actif.value = Math.max(
    0,
    resultats.value.findIndex((o) => o.id === selection.value),
  )
}

function saisir() {
  ouvert.value = true
  actif.value = 0
}

/** Sans choix, le champ reprend l'élément sélectionné ; vidé, il annule la sélection. */
function fermer() {
  ouvert.value = false
  if (!texte.value.trim()) selection.value = null
  texte.value = optionChoisie.value ? libelle(optionChoisie.value) : ''
}

function choisir(index: number) {
  const option = resultats.value[index]
  if (option) {
    selection.value = option.id
    texte.value = libelle(option)
  } else {
    const saisie = recherche.value
    texte.value = optionChoisie.value ? libelle(optionChoisie.value) : ''
    emit('ajouter', saisie)
  }
  ouvert.value = false
}

function clavier(evenement: KeyboardEvent) {
  const { key } = evenement
  if (key === 'ArrowDown' || key === 'ArrowUp') {
    evenement.preventDefault()
    if (!ouvert.value) return ouvrir()
    // La dernière ligne de la liste est l'ajout d'un nouvel élément.
    const total = resultats.value.length + 1
    actif.value = (actif.value + (key === 'ArrowDown' ? 1 : -1) + total) % total
  } else if (key === 'Enter') {
    evenement.preventDefault()
    if (ouvert.value) choisir(actif.value)
    else ouvrir()
  } else if (key === 'Escape' && ouvert.value) {
    evenement.preventDefault()
    fermer()
  }
}

defineExpose({ focus: () => champ.value?.focus() })
</script>

<template>
  <div class="recherche">
    <input
      :id="id"
      ref="champ"
      v-model="texte"
      type="text"
      role="combobox"
      autocomplete="off"
      aria-autocomplete="list"
      :aria-expanded="ouvert"
      :aria-controls="`${id}-liste`"
      :aria-activedescendant="ouvert ? `${id}-option-${actif}` : undefined"
      :aria-invalid="invalide"
      :aria-describedby="decritPar"
      :placeholder="placeholder"
      :disabled="disabled"
      @focus="champ?.select()"
      @click="ouvrir"
      @input="saisir"
      @keydown="clavier"
      @blur="fermer"
    />
    <!-- mousedown.prevent garde le focus dans le champ pendant le clic. -->
    <ul v-show="ouvert" :id="`${id}-liste`" ref="liste" role="listbox" @mousedown.prevent>
      <li
        v-for="(option, index) in resultats"
        :id="`${id}-option-${index}`"
        :key="option.id"
        role="option"
        :aria-selected="index === actif"
        @click="choisir(index)"
        @mousemove="actif = index"
      >
        <strong>{{ option.code }}</strong> {{ option.designation }}
      </li>
      <li
        :id="`${id}-option-${resultats.length}`"
        class="ajout"
        role="option"
        :aria-selected="actif === resultats.length"
        @click="choisir(resultats.length)"
        @mousemove="actif = resultats.length"
      >
        + Créer {{ libelleAjout }}<template v-if="recherche"> « {{ recherche }} »</template>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.recherche {
  position: relative;
  flex: 1;
  min-width: 0;
}

ul {
  position: absolute;
  z-index: 10;
  top: calc(100% + 4px);
  right: 0;
  left: 0;
  max-height: 260px;
  padding: 0.25rem;
  overflow-y: auto;
  list-style: none;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius);
  box-shadow: 0 8px 24px rgb(4 30 79 / 15%);
}

li {
  padding: 0.5rem 0.625rem;
  border-radius: 6px;
  cursor: pointer;
}

li[aria-selected='true'] {
  background: var(--color-border);
}

.ajout {
  color: var(--color-primary);
  font-weight: 600;
}
</style>
