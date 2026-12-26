<script setup lang="ts">
import { computed, nextTick, onMounted, ref, useTemplateRef, watch } from 'vue'
import { useRouter } from 'vue-router'
import BarrePagination from '@/components/BarrePagination.vue'
import EditeurIndicateurs from '@/components/EditeurIndicateurs.vue'
import EditeurResultats from '@/components/EditeurResultats.vue'
import EditeurSousActivites from '@/components/EditeurSousActivites.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import {
  LIBELLES_TYPE_INDICATEUR,
  type Activite,
  type EnregistrementActivite,
  type Indicateur,
  type Resultat,
  type SousActivite,
} from '@/types/activite'
import {
  erreurResultats,
  erreurSousActivites,
  formaterDate,
  resultatsRemplis,
  sousActivitesRemplies,
  versEnregistrement,
} from '@/utils/activite'

type Section = 'sousActivites' | 'resultats' | 'indicateurs'

const props = defineProps<{ id: number }>()
const router = useRouter()

const activite = ref<Activite>()
const chargement = ref(false)
const erreur = ref('')
const erreurSection = ref('')
const succes = ref((history.state as { message?: string } | null)?.message ?? '')

/** Une seule section est modifiée à la fois, sur une copie. */
const section = ref<Section | null>(null)
const sousActivites = ref<SousActivite[]>([])
const resultats = ref<Resultat[]>([])
const indicateurs = ref<Indicateur[]>([])
const editeurSousActivites = useTemplateRef('editeurSousActivites')
const editeurResultats = useTemplateRef('editeurResultats')
const editeurIndicateurs = useTemplateRef('editeurIndicateurs')

const SOUS_ACTIVITES_PAR_PAGE = 10
const page = ref(0)
const pages = computed(() =>
  Math.ceil((activite.value?.sousActivites.length ?? 0) / SOUS_ACTIVITES_PAR_PAGE),
)
const sousActivitesAffichees = computed(() => {
  const debut = page.value * SOUS_ACTIVITES_PAR_PAGE
  return activite.value?.sousActivites.slice(debut, debut + SOUS_ACTIVITES_PAR_PAGE) ?? []
})
// Après une suppression, la page affichée peut ne plus exister.
watch(pages, (nombre) => {
  page.value = Math.min(page.value, Math.max(0, nombre - 1))
})

const peutModifier = computed(() => !!activite.value?.modifiable && section.value === null)

onMounted(async () => {
  try {
    activite.value = await activiteService.consulter(props.id)
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

/** Repart des données à jour, puis place le curseur sur l'ajout. */
async function ouvrir(choix: Section) {
  succes.value = ''
  erreur.value = ''
  erreurSection.value = ''
  try {
    activite.value = await activiteService.consulter(props.id)
  } catch (e) {
    erreur.value = messageErreur(e)
    return
  }
  sousActivites.value = activite.value.sousActivites.map((s) => ({ ...s }))
  resultats.value = activite.value.resultats.map((r) => ({ ...r }))
  indicateurs.value = [...activite.value.indicateurs]
  section.value = choix
  await nextTick()
  if (choix === 'sousActivites') await editeurSousActivites.value?.ajouter()
  else if (choix === 'resultats') editeurResultats.value?.focus()
  else editeurIndicateurs.value?.focus()
}

async function enregistrer() {
  if (!activite.value || chargement.value) return
  erreurSection.value =
    (section.value === 'sousActivites' && erreurSousActivites(sousActivites.value)) ||
    (section.value === 'resultats' && erreurResultats(resultats.value)) ||
    ''
  if (erreurSection.value) return

  const changements: Record<Section, () => Partial<EnregistrementActivite>> = {
    sousActivites: () => ({ sousActivites: sousActivitesRemplies(sousActivites.value) }),
    resultats: () => ({ resultats: resultatsRemplis(resultats.value) }),
    indicateurs: () => ({ idsIndicateurs: indicateurs.value.map((i) => i.id) }),
  }
  chargement.value = true
  try {
    activite.value = await activiteService.modifier(props.id, {
      ...versEnregistrement(activite.value),
      ...changements[section.value!](),
    })
    section.value = null
    succes.value = 'Modifications enregistrées.'
  } catch (e) {
    erreurSection.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

async function supprimer() {
  if (!activite.value) return
  const { code, designation } = activite.value
  const question = `Supprimer définitivement ${code} « ${designation} » et ses sous-activités ?`
  if (!window.confirm(question)) return
  chargement.value = true
  erreur.value = ''
  try {
    await activiteService.supprimer(props.id)
    await router.replace({
      name: 'pro-brouillons',
      state: { message: `L'activité ${code} est supprimée.` },
    })
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <EspaceLayout espace="pro">
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <template v-if="activite">
      <div class="barre">
        <div>
          <h1>{{ activite.designation }}</h1>
          <p>
            <strong>{{ activite.code }}</strong>
            <template v-if="activite.reference"> · {{ activite.reference }}</template>
            <span class="etiquette statut">{{ activite.statut.libelle }}</span>
          </p>
        </div>
        <div v-if="peutModifier" class="actions">
          <button type="button" class="secondaire danger" :disabled="chargement" @click="supprimer">
            Supprimer
          </button>
          <RouterLink class="valider" :to="{ name: 'pro-activite-modification', params: { id } }">
            Modifier
          </RouterLink>
        </div>
      </div>

      <section class="carte" aria-labelledby="titre-informations">
        <h2 id="titre-informations">Informations générales</h2>
        <dl class="informations">
          <div>
            <dt>Plan de travail annuel</dt>
            <dd>{{ activite.pta ? 'PTA' : 'Hors PTA' }} {{ activite.annee }}</dd>
          </div>
          <div v-if="activite.objectif">
            <dt>Objectif spécifique</dt>
            <dd>{{ activite.objectif.code }} – {{ activite.objectif.designation }}</dd>
          </div>
          <div>
            <dt>Type d'activité</dt>
            <dd>{{ activite.type?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Service</dt>
            <dd>{{ activite.service.nom }}</dd>
          </div>
          <div>
            <dt>Site</dt>
            <dd>{{ activite.site?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Priorité</dt>
            <dd>{{ activite.priorite?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Dates prévues</dt>
            <dd v-if="activite.dateDebutPrevue">
              {{ formaterDate(activite.dateDebutPrevue) }} →
              {{ formaterDate(activite.dateFinPrevue) }}
            </dd>
            <dd v-else>À définir par les sous-activités</dd>
          </div>
          <div>
            <dt>Créée par</dt>
            <dd>{{ activite.creePar }}, le {{ formaterDate(activite.dateCreation) }}</dd>
          </div>
        </dl>
      </section>

      <section class="carte" aria-labelledby="titre-sous-activites">
        <div class="barre">
          <h2 id="titre-sous-activites">Sous-activités</h2>
          <button
            v-if="peutModifier"
            type="button"
            class="secondaire"
            @click="ouvrir('sousActivites')"
          >
            Ajouter ou modifier
          </button>
        </div>
        <form v-if="section === 'sousActivites'" novalidate @submit.prevent="enregistrer">
          <EditeurSousActivites ref="editeurSousActivites" v-model="sousActivites" />
          <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
          <div class="actions">
            <button type="button" class="secondaire" @click="section = null">Annuler</button>
            <button type="submit" class="valider" :disabled="chargement">Enregistrer</button>
          </div>
        </form>
        <div v-else-if="activite.sousActivites.length" class="tableau">
          <table>
            <thead>
              <tr>
                <th scope="col">Code</th>
                <th scope="col">Désignation</th>
                <th scope="col">Début prévu</th>
                <th scope="col">Fin prévue</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="sousActivite in sousActivitesAffichees" :key="sousActivite.id!">
                <td class="insecable">{{ sousActivite.code }}</td>
                <td>{{ sousActivite.designation }}</td>
                <td>{{ formaterDate(sousActivite.dateDebutPrevue) }}</td>
                <td>{{ formaterDate(sousActivite.dateFinPrevue) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else>Aucune sous-activité.</p>
        <BarrePagination
          v-if="section !== 'sousActivites'"
          v-model="page"
          :pages="pages"
          libelle="Pages des sous-activités"
        />
      </section>

      <div class="deux-colonnes">
        <section class="carte" aria-labelledby="titre-resultats">
          <div class="barre">
            <h2 id="titre-resultats">Résultats intermédiaires</h2>
            <button
              v-if="peutModifier"
              type="button"
              class="secondaire"
              @click="ouvrir('resultats')"
            >
              Ajouter ou modifier
            </button>
          </div>
          <form v-if="section === 'resultats'" novalidate @submit.prevent="enregistrer">
            <EditeurResultats ref="editeurResultats" v-model="resultats" />
            <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
            <div class="actions">
              <button type="button" class="secondaire" @click="section = null">Annuler</button>
              <button type="submit" class="valider" :disabled="chargement">Enregistrer</button>
            </div>
          </form>
          <ul v-else-if="activite.resultats.length" class="puces">
            <li v-for="resultat in activite.resultats" :key="resultat.id!">
              {{ resultat.designation }}
            </li>
          </ul>
          <p v-else>Aucun résultat intermédiaire.</p>
        </section>

        <section class="carte" aria-labelledby="titre-indicateurs">
          <div class="barre">
            <h2 id="titre-indicateurs">Indicateurs</h2>
            <button
              v-if="peutModifier"
              type="button"
              class="secondaire"
              @click="ouvrir('indicateurs')"
            >
              Ajouter ou modifier
            </button>
          </div>
          <form v-if="section === 'indicateurs'" novalidate @submit.prevent="enregistrer">
            <EditeurIndicateurs ref="editeurIndicateurs" v-model="indicateurs" />
            <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
            <div class="actions">
              <button type="button" class="secondaire" @click="section = null">Annuler</button>
              <button type="submit" class="valider" :disabled="chargement">Enregistrer</button>
            </div>
          </form>
          <ul v-else-if="activite.indicateurs.length" class="puces">
            <li v-for="indicateur in activite.indicateurs" :key="indicateur.id">
              <strong>{{ indicateur.code }}</strong> {{ indicateur.designation }}
              <span class="etiquette" :class="indicateur.type.toLowerCase()">
                {{ LIBELLES_TYPE_INDICATEUR[indicateur.type] }}
              </span>
            </li>
          </ul>
          <p v-else>Aucun indicateur.</p>
        </section>
      </div>
    </template>
    <p v-else-if="!erreur">Chargement…</p>
  </EspaceLayout>
</template>

<style scoped>
.barre {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem 1rem;
}

.statut {
  margin-left: 0.75rem;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
}

.informations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 1rem;
}

.informations dt {
  font-weight: 600;
}

.informations dd {
  margin: 0;
}

.insecable {
  white-space: nowrap;
}

.puces {
  padding-left: 1.25rem;
}

form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.deux-colonnes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 1.25rem;
  align-items: start;
}
</style>
