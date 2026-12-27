<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import BarrePagination from '@/components/BarrePagination.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { planActionService } from '@/services/planActionService'
import type { ListePlansAction } from '@/types/planAction'
import { formaterDate } from '@/utils/activite'

const liste = ref<ListePlansAction | null>(null)
const rechercheSaisie = ref('')
const recherche = ref('')
const statut = ref('')
const page = ref(0)
const chargement = ref(true)
const erreur = ref('')
let dernierAppel = 0

async function charger() {
  const appel = ++dernierAppel
  chargement.value = true
  erreur.value = ''
  try {
    const resultat = await planActionService.lister(recherche.value, statut.value, page.value)
    if (appel === dernierAppel) liste.value = resultat
  } catch (e) {
    if (appel === dernierAppel) erreur.value = messageErreur(e)
  } finally {
    if (appel === dernierAppel) chargement.value = false
  }
}

function rechercher() {
  const terme = rechercheSaisie.value.trim()
  if (recherche.value === terme && page.value === 0) {
    void charger()
    return
  }
  recherche.value = terme
  page.value = 0
  statut.value = ''
}

function choisirStatut(code: string) {
  const prochain = statut.value === code ? '' : code
  if (prochain === statut.value && page.value === 0) return
  statut.value = prochain
  page.value = 0
}

watch([recherche, statut, page], () => void charger())
onMounted(() => void charger())
</script>

<template>
  <EspaceLayout espace="pro">
    <header class="entete">
      <div>
        <h1>Plans d’action</h1>
        <p>Consultez les plans et les origines qui leur sont rattachées.</p>
      </div>
      <RouterLink class="valider" :to="{ name: 'pro-plan-action-creation' }">
        Créer un plan d’action
      </RouterLink>
    </header>

    <div v-if="liste" class="compteurs" role="group" aria-label="Filtrer par statut">
      <button
        type="button"
        class="compteur"
        :aria-pressed="!statut"
        @click="choisirStatut('')"
      >
        <strong>{{ liste.totalGeneral }}</strong>
        <span>Total</span>
      </button>
      <button
        v-for="compteur in liste.statuts"
        :key="compteur.code"
        type="button"
        class="compteur"
        :aria-pressed="statut === compteur.code"
        @click="choisirStatut(compteur.code)"
      >
        <strong>{{ compteur.nombre }}</strong>
        <span>{{ compteur.libelle }}</span>
      </button>
    </div>

    <form class="recherche" role="search" @submit.prevent="rechercher">
      <label class="champ" for="recherche-plan-action">Rechercher par code ou désignation</label>
      <div class="actions-recherche">
        <input
          id="recherche-plan-action"
          v-model="rechercheSaisie"
          type="search"
          autocomplete="off"
        />
        <button type="submit" class="valider">Rechercher</button>
      </div>
    </form>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="chargement" aria-live="polite">Chargement des plans d’action…</p>

    <template v-else-if="liste">
      <p>{{ liste.total }} plan(s) d’action</p>
      <div v-if="liste.plansAction.length" class="tableau">
        <table>
          <thead>
            <tr>
              <th scope="col">Code</th>
              <th scope="col">Désignation</th>
              <th scope="col">Début prévu</th>
              <th scope="col">Fin prévue</th>
              <th scope="col">Détail</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="plan in liste.plansAction" :key="plan.id">
              <td>{{ plan.code }}</td>
              <td>{{ plan.designation }}</td>
              <td>{{ formaterDate(plan.dateDebutPrevue) }}</td>
              <td>{{ formaterDate(plan.dateFinPrevue) }}</td>
              <td>
                <RouterLink :to="{ name: 'pro-plan-action-detail', params: { id: plan.id } }">
                  Consulter
                </RouterLink>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else>Aucun plan d’action ne correspond à cette recherche.</p>

      <BarrePagination v-model="page" :pages="liste.pages" libelle="Pages des plans d’action" />
    </template>
  </EspaceLayout>
</template>

<style scoped>
.entete,
.actions-recherche {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem 1rem;
}

.entete {
  margin-bottom: 1.5rem;
}

.entete h1 {
  margin-block: 0.25rem;
}

.recherche {
  max-width: 700px;
  margin-bottom: 1.5rem;
}

.compteurs {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(125px, 1fr));
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.compteur {
  display: flex;
  flex-direction: column;
  padding: 0.75rem 1rem;
  text-align: left;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.compteur strong {
  font-size: 1.5rem;
  line-height: 1.3;
}

.compteur:hover {
  border-color: var(--color-primary);
}

.compteur[aria-pressed='true'] {
  color: #fff;
  background: var(--color-primary);
  border-color: var(--color-primary);
}

.champ {
  display: block;
  margin-bottom: 0.4rem;
}

.actions-recherche input {
  flex: 1 1 16rem;
}

.tableau {
  overflow-x: auto;
  margin-bottom: 1.5rem;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
}

th,
td {
  padding: 0.75rem;
  text-align: left;
  border-bottom: 1px solid var(--color-border);
}

th {
  background: var(--color-background);
}
</style>
