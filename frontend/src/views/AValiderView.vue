<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import ActionsValidation from '@/components/ActionsValidation.vue'
import BarrePagination from '@/components/BarrePagination.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { validationService } from '@/services/validationService'
import type { ActiviteAValider } from '@/types/validation'
import { formaterDateHeure } from '@/utils/activite'

const PAR_PAGE = 10

const activites = ref<ActiviteAValider[]>([])
const chargement = ref(true)
const erreur = ref('')
const succes = ref('')

const page = ref(0)
const pages = computed(() => Math.ceil(activites.value.length / PAR_PAGE))
const affichees = computed(() =>
  activites.value.slice(page.value * PAR_PAGE, (page.value + 1) * PAR_PAGE),
)
watch(pages, (nombre) => {
  page.value = Math.min(page.value, Math.max(0, nombre - 1))
})

async function charger() {
  erreur.value = ''
  try {
    activites.value = await validationService.listerAValider()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
onMounted(charger)

async function apresDecision(message: string) {
  succes.value = message
  await charger()
}
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Activités à valider</h1>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <p v-if="chargement">Chargement…</p>
    <template v-else-if="activites.length">
      <div class="tableau">
        <table>
          <thead>
            <tr>
              <th scope="col">Activité</th>
              <th scope="col">Demande</th>
              <th scope="col">Étape précédente</th>
              <th scope="col">Étape actuelle</th>
              <th scope="col">Étape suivante</th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="activite in affichees" :key="activite.demande.idValidation">
              <td>
                <strong>{{ activite.code }}</strong>
                <span v-if="activite.priorite"> · {{ activite.priorite.nom }}</span>
                <div>
                  <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                    {{ activite.designation }}
                  </RouterLink>
                </div>
                <div>{{ activite.service }}</div>
              </td>
              <td>
                {{ activite.demandeur }}
                <div>{{ formaterDateHeure(activite.dateDemande) }}</div>
                <template v-if="activite.retournee">
                  <span class="etiquette risque">Retournée pour modification</span>
                  <div>{{ activite.commentaire }}</div>
                </template>
              </td>
              <td>{{ activite.etapes.precedente }}</td>
              <td>
                <strong>{{ activite.etapes.actuelle }}</strong>
              </td>
              <td>{{ activite.etapes.suivante }}</td>
              <td>
                <ActionsValidation
                  :activite="activite"
                  :demande="activite.demande"
                  @decidee="apresDecision"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BarrePagination v-model="page" :pages="pages" libelle="Pages des activités à valider" />
    </template>
    <p v-else-if="!erreur">Vous n'avez aucune activité à valider.</p>
  </EspaceLayout>
</template>
