<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import ActionsValidation from '@/components/ActionsValidation.vue'
import BarrePagination from '@/components/BarrePagination.vue'
import BoutonSoumettre from '@/components/BoutonSoumettre.vue'
import BoutonSupprimer from '@/components/BoutonSupprimer.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import type { ActiviteResume } from '@/types/activite'
import { formaterDate } from '@/utils/activite'

const activites = ref<ActiviteResume[]>([])
const recherche = ref('')
const chargement = ref(true)
const erreur = ref('')
const succes = ref((history.state as { message?: string } | null)?.message ?? '')

const filtrees = computed(() => {
  const texte = recherche.value.trim().toLowerCase()
  return activites.value.filter((a) =>
    [a.code, a.reference, a.designation, a.type, a.service, a.statut].some((valeur) =>
      valeur?.toLowerCase().includes(texte),
    ),
  )
})

const PAR_PAGE = 10
const page = ref(0)
const pages = computed(() => Math.ceil(filtrees.value.length / PAR_PAGE))
const affichees = computed(() =>
  filtrees.value.slice(page.value * PAR_PAGE, (page.value + 1) * PAR_PAGE),
)
watch(pages, (nombre) => {
  page.value = Math.min(page.value, Math.max(0, nombre - 1))
})

async function charger() {
  try {
    activites.value = await activiteService.listerBrouillons()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
onMounted(charger)

async function apresAction(message: string) {
  erreur.value = ''
  succes.value = message
  await charger()
}
</script>

<template>
  <EspaceLayout espace="pro">
    <div class="barre">
      <h1>Mes brouillons</h1>
      <RouterLink class="valider" :to="{ name: 'pro-activite-creation' }">
        Créer une activité
      </RouterLink>
    </div>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <p v-if="chargement">Chargement…</p>
    <template v-else-if="activites.length">
      <div class="champ recherche">
        <label for="recherche-brouillon">Rechercher</label>
        <input
          id="recherche-brouillon"
          v-model="recherche"
          type="search"
          placeholder="Code, référence, désignation…"
        />
      </div>
      <div v-if="filtrees.length" class="tableau">
        <table>
          <thead>
            <tr>
              <th scope="col">Code</th>
              <th scope="col">Désignation</th>
              <th scope="col">Dates prévues</th>
              <th scope="col">Statut</th>
              <th scope="col">Étape précédente</th>
              <th scope="col">Étape suivante</th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="activite in affichees" :key="activite.id">
              <td class="insecable">
                <strong>{{ activite.code }}</strong>
                <div>{{ activite.pta ? activite.reference : 'Hors PTA' }}</div>
              </td>
              <td>
                <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                  {{ activite.designation }}
                </RouterLink>
                <div>{{ activite.type ?? '–' }} · {{ activite.service }}</div>
              </td>
              <td class="insecable">
                <template v-if="activite.dateDebutPrevue">
                  {{ formaterDate(activite.dateDebutPrevue) }}<br />
                  {{ formaterDate(activite.dateFinPrevue) }}
                </template>
                <template v-else>À définir</template>
              </td>
              <td>
                <span class="etiquette" :class="{ risque: activite.motif }">
                  {{ activite.statut }}
                </span>
                <div v-if="activite.etapes.actuelle">Étape : {{ activite.etapes.actuelle }}</div>
                <div v-if="activite.motif">Motif : {{ activite.motif }}</div>
              </td>
              <td>{{ activite.etapes.precedente ?? '–' }}</td>
              <td>{{ activite.etapes.suivante ?? '–' }}</td>
              <td>
                <div class="actions">
                  <BoutonSoumettre
                    v-if="activite.soumissible"
                    :activite="activite"
                    @soumise="apresAction"
                  />
                  <ActionsValidation
                    v-if="activite.demande"
                    :activite="activite"
                    :demande="activite.demande"
                    @decidee="apresAction"
                  />
                  <RouterLink
                    v-if="activite.modifiable && activite.codeStatut !== 'EN_ATTENTE_VALIDATION'"
                    class="secondaire"
                    :to="{ name: 'pro-activite-modification', params: { id: activite.id } }"
                    :aria-label="`Modifier ${activite.code}`"
                  >
                    Modifier
                  </RouterLink>
                  <BoutonSupprimer
                    v-if="activite.supprimable"
                    :activite="activite"
                    @supprimee="apresAction"
                  />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else>Aucun brouillon ne correspond à cette recherche.</p>
      <BarrePagination v-model="page" :pages="pages" libelle="Pages des brouillons" />
    </template>
    <p v-else-if="!erreur">Vous n'avez aucun brouillon.</p>
  </EspaceLayout>
</template>

<style scoped>
.barre {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.recherche {
  max-width: 380px;
}

.insecable {
  white-space: nowrap;
}

.actions .valider {
  min-height: 40px;
  padding: 0 1rem;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}
</style>
