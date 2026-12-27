<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import BarrePagination from '@/components/BarrePagination.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { signalementService } from '@/services/signalementService'
import { messageErreur } from '@/services/http'
import type { ListeSignalements } from '@/types/signalement'

const liste = ref<ListeSignalements | null>(null)
const rechercheSaisie = ref('')
const recherche = ref('')
const page = ref(0)
const chargement = ref(true)
const erreur = ref('')
let dernierAppel = 0

async function charger() {
  const appel = ++dernierAppel
  chargement.value = true
  erreur.value = ''
  try {
    const resultat = await signalementService.lister(recherche.value, page.value)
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
}

watch([recherche, page], () => void charger())
onMounted(() => void charger())
</script>

<template>
  <EspaceLayout espace="pro">
    <header class="entete">
      <div>
        <h1>Liste des signalements</h1>
        <p>Consultez les signalements et les activités qui leur sont rattachées.</p>
      </div>
      <RouterLink class="valider" :to="{ name: 'pro-signalement' }">
        Déclarer un signalement
      </RouterLink>
    </header>

    <form class="recherche" role="search" @submit.prevent="rechercher">
      <label class="champ" for="recherche-signalement">Rechercher par code ou désignation</label>
      <div class="actions-recherche">
        <input
          id="recherche-signalement"
          v-model="rechercheSaisie"
          type="search"
          autocomplete="off"
        />
        <button type="submit" class="valider">Rechercher</button>
      </div>
    </form>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="chargement" aria-live="polite">Chargement des signalements…</p>

    <template v-else-if="liste">
      <p>{{ liste.total }} signalement(s)</p>
      <div v-if="liste.signalements.length" class="tableau">
        <table>
          <thead>
            <tr>
              <th scope="col">Code</th>
              <th scope="col">Type</th>
              <th scope="col">Désignation</th>
              <th scope="col">Détail</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="signalement in liste.signalements" :key="signalement.id">
              <td>{{ signalement.code }}</td>
              <td>{{ signalement.type }}</td>
              <td>{{ signalement.designation }}</td>
              <td>
                <RouterLink
                  :to="{ name: 'pro-signalement-detail', params: { id: signalement.id } }"
                >
                  Consulter
                </RouterLink>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else>Aucun signalement ne correspond à cette recherche.</p>

      <BarrePagination v-model="page" :pages="liste.pages" libelle="Pages des signalements" />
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
