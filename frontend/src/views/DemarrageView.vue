<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { demarrageService } from '@/services/demarrageService'
import { messageErreur } from '@/services/http'
import type { ActiviteDemarrage, SousActiviteDemarrage } from '@/types/demarrage'

interface ActionDemarrage {
  activite: ActiviteDemarrage
  sousActivite?: SousActiviteDemarrage
}

const activites = ref<ActiviteDemarrage[]>([])
const recherche = ref('')
const motsRecherche = computed(() =>
  recherche.value
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLocaleLowerCase('fr')
    .trim()
    .split(/\s+/)
    .filter(Boolean),
)
const activitesAffichees = computed(() =>
  activites.value.filter((activite) => {
    if (activite.codeStatut !== 'VALIDEE') return false

    const contenu = [
      activite.code,
      activite.designation,
      activite.responsable ?? '',
      activite.suppleant ?? '',
      ...activite.participants,
      ...activite.sousActivites.flatMap((sousActivite) => [
        sousActivite.code,
        sousActivite.designation,
        ...sousActivite.participants,
      ]),
    ]
      .join(' ')
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '')
      .toLocaleLowerCase('fr')
    return motsRecherche.value.every((mot) => contenu.includes(mot))
  }),
)
const chargement = ref(true)
const erreur = ref('')
const actionDemarrage = ref<ActionDemarrage | null>(null)
const router = useRouter()

async function charger() {
  chargement.value = true
  erreur.value = ''
  try {
    const reponse = await demarrageService.lister()
    if (!Array.isArray(reponse?.activites)) {
      activites.value = []
      erreur.value = "Le serveur n'a pas renvoyé la liste des activités affectées."
      return
    }
    activites.value = reponse.activites.map((activite) => ({
      ...activite,
      participants: Array.isArray(activite.participants) ? activite.participants : [],
      sousActivites: Array.isArray(activite.sousActivites) ? activite.sousActivites : [],
    }))
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

async function confirmerDemarrage() {
  const action = actionDemarrage.value
  if (!action) return

  let message: string
  if (action.sousActivite) {
    await demarrageService.demarrerSousActivite(action.activite.id, action.sousActivite.id)
    message = `La sous-activité « ${action.sousActivite.designation} » a été démarrée.`
  } else {
    await demarrageService.demarrer(action.activite.id)
    message = `L'activité « ${action.activite.designation} » a été démarrée.`
  }
  await router.push({
    name: 'pro-activite',
    params: { id: action.activite.id },
    state: { message },
  })
}

function formaterDate(date: string | null) {
  if (!date) return 'Non définie'
  const [annee, mois, jour] = date.split('-').map(Number)
  if (!annee || !mois || !jour) return date
  return new Date(annee, mois - 1, jour).toLocaleDateString('fr-FR')
}

onMounted(charger)
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Démarrage des activités affectées</h1>
    <p>
      Le responsable ou son suppléant démarre l'activité après l'affectation de chaque
      sous-activité. Les participants démarrent ensuite leurs sous-activités.
    </p>
    <div class="champ">
      <label for="recherche-demarrage">Rechercher une activité</label>
      <input
        id="recherche-demarrage"
        v-model="recherche"
        type="search"
        placeholder="Code, désignation, responsable, participant…"
      />
    </div>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="chargement">Chargement…</p>

    <template v-else-if="activitesAffichees.length">
      <article v-for="activite in activitesAffichees" :key="activite.id" class="carte-activite">
        <header class="entete-activite">
          <div>
            <h2>
              <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                {{ activite.code }} — {{ activite.designation }}
              </RouterLink>
            </h2>
            <p>
              Statut : <strong>{{ activite.statut }}</strong>
              <span v-if="activite.dateDebutReelle">
                · Début réel : {{ formaterDate(activite.dateDebutReelle) }}
              </span>
            </p>
          </div>
          <button
            v-if="activite.peutGerer && activite.codeStatut === 'VALIDEE'"
            type="button"
            class="valider"
            :disabled="!activite.peutDemarrer"
            @click="actionDemarrage = { activite }"
          >
            Démarrer l'activité
          </button>
        </header>

        <p v-if="activite.peutGerer" class="equipe">
          Responsable : {{ activite.responsable ?? 'Non affecté' }} · Suppléant :
          {{ activite.suppleant ?? 'Non affecté' }}
          · Participants :
          {{ activite.participants.length ? activite.participants.join(', ') : 'Aucun' }}
        </p>
        <p v-if="activite.raisonDemarrage" class="message-attente" role="status">
          {{ activite.raisonDemarrage }}
        </p>
        <p
          v-if="!activite.peutGerer && activite.codeStatut === 'VALIDEE'"
          class="message-attente"
          role="status"
        >
          En attente du démarrage par le responsable ou son suppléant.
        </p>

        <section v-if="activite.sousActivites.length" class="sous-activites">
          <h3>Sous-activités</h3>
          <article
            v-for="sousActivite in activite.sousActivites"
            :key="sousActivite.id"
            class="carte-sous-activite"
          >
            <div class="details-sous-activite">
              <h4>{{ sousActivite.code }} — {{ sousActivite.designation }}</h4>
              <p>
                Participants :
                {{
                  sousActivite.participants.length ? sousActivite.participants.join(', ') : 'Aucun'
                }}
              </p>
              <p>
                Début prévu : {{ formaterDate(sousActivite.dateDebutPrevue) }} · Début réel :
                {{ formaterDate(sousActivite.dateDebutReelle) }}
              </p>
            </div>
            <button
              v-if="sousActivite.peutDemarrer"
              type="button"
              class="valider"
              @click="actionDemarrage = { activite, sousActivite }"
            >
              Démarrer la sous-activité
            </button>
            <span v-else-if="sousActivite.dateDebutReelle" class="etiquette">
              Démarrée le {{ formaterDate(sousActivite.dateDebutReelle) }}
            </span>
            <span
              v-else-if="activite.codeStatut === 'VALIDEE'"
              class="message-attente"
              role="status"
            >
              En attente du démarrage de l'activité.
            </span>
          </article>
        </section>
      </article>
    </template>
    <p v-else-if="!erreur">
      {{
        recherche.trim()
          ? 'Aucune activité ne correspond à votre recherche.'
          : 'Aucune activité validée et affectée à démarrer.'
      }}
    </p>

    <DialogueAction
      v-if="actionDemarrage"
      :titre="
        actionDemarrage.sousActivite ? 'Démarrer la sous-activité ?' : 'Démarrer l’activité ?'
      "
      action="Confirmer le démarrage"
      :enregistrer="confirmerDemarrage"
      @fermer="actionDemarrage = null"
    >
      <p v-if="actionDemarrage.sousActivite">
        Confirmez le démarrage de « {{ actionDemarrage.sousActivite.designation }} ».
      </p>
      <p v-else>
        Confirmez le démarrage de l'activité « {{ actionDemarrage.activite.designation }} ». Les
        participants seront notifiés par notification et par email.
      </p>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.carte-activite {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  padding: 1.25rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.entete-activite,
.carte-sous-activite {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.entete-activite h2,
.carte-sous-activite h4 {
  margin: 0;
}

.entete-activite p,
.carte-sous-activite p,
.equipe {
  margin: 0.4rem 0 0;
}

.sous-activites {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.carte-sous-activite {
  padding: 1rem;
  background: var(--color-background);
  border-radius: var(--radius);
}

.details-sous-activite {
  min-width: 220px;
}

.message-attente {
  color: var(--color-border-strong);
}
</style>
