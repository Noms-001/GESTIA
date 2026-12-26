<script setup lang="ts">
import { nextTick, useTemplateRef } from 'vue'
import type { SousActivite } from '@/types/activite'

const props = defineProps<{
  /** Code de l'activité, pour proposer celui des nouvelles lignes pendant sa création. */
  codeActivite?: string
  decritPar?: string
}>()
const lignes = defineModel<SousActivite[]>({ required: true })

const corps = useTemplateRef<HTMLTableSectionElement>('corps')

function codeAffiche(ligne: SousActivite, index: number) {
  if (ligne.code) return ligne.code
  if (!props.codeActivite) return 'Nouveau'
  return `S${props.codeActivite}-${String(index + 1).padStart(3, '0')}`
}

function champs(index: number) {
  return corps.value?.rows[index]?.querySelectorAll('input')
}

/** Le début reprend la fin de la ligne précédente. */
async function ajouter() {
  lignes.value.push({
    id: null,
    code: null,
    designation: '',
    dateDebutPrevue: lignes.value.at(-1)?.dateFinPrevue ?? '',
    dateFinPrevue: '',
  })
  await nextTick()
  champs(lignes.value.length - 1)?.[0]?.focus()
}

async function retirer(index: number) {
  lignes.value.splice(index, 1)
  await nextTick()
  const voisine = champs(Math.min(index, lignes.value.length - 1))?.[0]
  if (voisine) voisine.focus()
  else document.getElementById('ajouter-sous-activite')?.focus()
}

/** Entrée passe au champ suivant, puis à la ligne suivante, créée si besoin. */
function suivant(ligne: number, colonne: number) {
  if (colonne < 2) champs(ligne)?.[colonne + 1]?.focus()
  else if (ligne < lignes.value.length - 1) champs(ligne + 1)?.[0]?.focus()
  else void ajouter()
}

defineExpose({ ajouter })
</script>

<template>
  <div class="editeur">
    <div v-if="lignes.length" class="defilement">
      <table>
        <thead>
          <tr>
            <th scope="col">Code</th>
            <th scope="col" class="large">Désignation *</th>
            <th scope="col">Début prévu *</th>
            <th scope="col">Fin prévue *</th>
            <th scope="col"><span class="masque">Action</span></th>
          </tr>
        </thead>
        <tbody ref="corps">
          <tr v-for="(ligne, index) in lignes" :key="index">
            <td class="code">{{ codeAffiche(ligne, index) }}</td>
            <td class="champ">
              <input
                v-model="ligne.designation"
                maxlength="255"
                autocomplete="off"
                :aria-label="`Désignation de la sous-activité ${index + 1}`"
                :aria-describedby="decritPar"
                @keydown.enter.prevent="suivant(index, 0)"
              />
            </td>
            <td>
              <span class="champ">
                <input
                  v-model="ligne.dateDebutPrevue"
                  type="date"
                  :aria-label="`Date de début prévue de la sous-activité ${index + 1}`"
                  @keydown.enter.prevent="suivant(index, 1)"
                />
              </span>
            </td>
            <td>
              <span class="champ">
                <input
                  v-model="ligne.dateFinPrevue"
                  type="date"
                  :min="ligne.dateDebutPrevue || undefined"
                  :aria-label="`Date de fin prévue de la sous-activité ${index + 1}`"
                  @keydown.enter.prevent="suivant(index, 2)"
                />
              </span>
            </td>
            <td>
              <button
                type="button"
                class="retirer"
                :aria-label="`Supprimer la sous-activité ${index + 1}`"
                title="Supprimer"
                @click="retirer(index)"
              >
                ×
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <button id="ajouter-sous-activite" type="button" class="secondaire" @click="ajouter">
      + Ajouter une sous-activité
    </button>
  </div>
</template>

<style scoped>
.editeur {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.75rem;
}

.defilement {
  width: 100%;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 0.25rem 0.5rem 0.25rem 0;
  text-align: left;
}

td.champ {
  display: table-cell;
}

.large {
  width: 55%;
  min-width: 220px;
}

.code {
  white-space: nowrap;
}
</style>
