<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import type { ActiviteResume } from '@/types/activite'
import { formaterDate } from '@/utils/activite'

const activites = ref<ActiviteResume[]>([])
const recherche = ref('')
const chargement = ref(true)
const idEnCours = ref<number | null>(null)
const erreur = ref('')
const succes = ref((history.state as { message?: string } | null)?.message ?? '')

const filtrees = computed(() => {
  const texte = recherche.value.trim().toLowerCase()
  return activites.value.filter((a) =>
    [a.code, a.reference, a.designation, a.type, a.service].some((valeur) =>
      valeur?.toLowerCase().includes(texte),
    ),
  )
})

onMounted(async () => {
  try {
    activites.value = await activiteService.listerBrouillons()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
})

async function supprimer(activite: ActiviteResume) {
  const question = `Supprimer définitivement ${activite.code} « ${activite.designation} » et ses sous-activités ?`
  if (!window.confirm(question)) return
  erreur.value = ''
  succes.value = ''
  idEnCours.value = activite.id
  try {
    await activiteService.supprimer(activite.id)
    activites.value = activites.value.filter((a) => a.id !== activite.id)
    succes.value = `L'activité ${activite.code} est supprimée.`
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    idEnCours.value = null
  }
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
              <th scope="col">Type</th>
              <th scope="col">Service</th>
              <th scope="col">Dates prévues</th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="activite in filtrees" :key="activite.id">
              <td class="insecable">
                <strong>{{ activite.code }}</strong>
                <div>{{ activite.pta ? activite.reference : 'Hors PTA' }}</div>
              </td>
              <td>
                <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                  {{ activite.designation }}
                </RouterLink>
              </td>
              <td>{{ activite.type ?? '–' }}</td>
              <td>{{ activite.service }}</td>
              <td class="insecable">
                <template v-if="activite.dateDebutPrevue">
                  {{ formaterDate(activite.dateDebutPrevue) }}<br />
                  {{ formaterDate(activite.dateFinPrevue) }}
                </template>
                <template v-else>À définir</template>
              </td>
              <td>
                <div class="actions">
                  <RouterLink
                    class="secondaire"
                    :to="{ name: 'pro-activite-modification', params: { id: activite.id } }"
                    :aria-label="`Modifier ${activite.code}`"
                  >
                    Modifier
                  </RouterLink>
                  <button
                    type="button"
                    class="secondaire danger"
                    :aria-label="`Supprimer ${activite.code}`"
                    :disabled="idEnCours !== null"
                    @click="supprimer(activite)"
                  >
                    {{ idEnCours === activite.id ? 'Suppression…' : 'Supprimer' }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else>Aucun brouillon ne correspond à cette recherche.</p>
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

.actions {
  display: flex;
  gap: 0.5rem;
}
</style>
