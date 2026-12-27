<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import BarrePagination from '@/components/BarrePagination.vue'
import BoutonSoumettre from '@/components/BoutonSoumettre.vue'
import BoutonSupprimer from '@/components/BoutonSupprimer.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { validationService } from '@/services/validationService'
import type { ActiviteRejetee } from '@/types/validation'
import { formaterDateHeure } from '@/utils/activite'

const PAR_PAGE = 10
const activites = ref<ActiviteRejetee[]>([])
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
    activites.value = await validationService.listerRejetees()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
onMounted(charger)

async function apresAction(message: string) {
  succes.value = message
  await charger()
}
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Activités rejetées</h1>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <p v-if="chargement">Chargement…</p>
    <template v-else-if="activites.length">
      <div class="tableau">
        <table>
          <thead>
            <tr>
              <th scope="col">Activité</th>
              <th scope="col">Rejet</th>
              <th scope="col">Motif</th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="activite in affichees" :key="activite.id">
              <td>
                <strong>{{ activite.code }}</strong>
                <span v-if="activite.priorite"> · {{ activite.priorite }}</span>
                <div>
                  <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                    {{ activite.designation }}
                  </RouterLink>
                </div>
                <div>{{ activite.service }}</div>
              </td>
              <td>
                {{ activite.etape }}
                <div>{{ activite.prenomDecideur }} {{ activite.nomDecideur }}</div>
                <div>{{ formaterDateHeure(activite.dateRejet) }}</div>
              </td>
              <td>{{ activite.motif }}</td>
              <td>
                <div class="actions">
                  <RouterLink
                    class="secondaire"
                    :to="{ name: 'pro-activite-modification', params: { id: activite.id } }"
                    :aria-label="`Modifier ${activite.code}`"
                  >
                    Modifier
                  </RouterLink>
                  <BoutonSoumettre
                    :activite="{
                      id: activite.id,
                      code: activite.code,
                      designation: activite.designation,
                      etapes: { precedente: null, actuelle: null, suivante: activite.etape },
                      validationDirecte: false,
                    }"
                    @soumise="apresAction"
                  />
                  <BoutonSupprimer :activite="activite" @supprimee="apresAction" />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BarrePagination v-model="page" :pages="pages" libelle="Pages des activités rejetées" />
    </template>
    <p v-else-if="!erreur">Aucune activité rejetée ne vous est attribuée.</p>
  </EspaceLayout>
</template>

<style scoped>
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.actions .valider {
  min-height: 40px;
  padding: 0 1rem;
}
</style>
