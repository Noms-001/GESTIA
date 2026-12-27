<script setup lang="ts">
import { onMounted, ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { suiviService } from '@/services/suiviService'
import { messageErreur } from '@/services/http'
import type { ActiviteSuivi, SousActiviteSuivi } from '@/types/suivi'
import { formaterDate, formaterDateHeure } from '@/utils/activite'

type ContexteMiseAJour = {
  activite: ActiviteSuivi
  sousActivite: SousActiviteSuivi
}

const activites = ref<ActiviteSuivi[]>([])
const chargement = ref(true)
const erreur = ref('')
const succes = ref('')
const aMettreAJour = ref<ContexteMiseAJour | null>(null)
const valeurPourcentage = ref<number | null>(null)
const commentaire = ref('')

async function charger() {
  chargement.value = true
  erreur.value = ''
  try {
    const reponse = await suiviService.lister()
    if (!Array.isArray(reponse?.activites)) {
      activites.value = []
      erreur.value = "Le serveur n'a pas renvoyé le suivi des activités."
      return
    }
    activites.value = reponse.activites.map((activite) => ({
      ...activite,
      sousActivites: Array.isArray(activite.sousActivites) ? activite.sousActivites : [],
    }))
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

function ouvrirMiseAJour(activite: ActiviteSuivi, sousActivite: SousActiviteSuivi) {
  aMettreAJour.value = { activite, sousActivite }
  valeurPourcentage.value = sousActivite.valeurPourcentage
  commentaire.value = ''
}

async function enregistrerAvancement() {
  const contexte = aMettreAJour.value
  const pourcentage = valeurPourcentage.value
  const commentaireSaisi = commentaire.value.trim()
  if (!contexte || pourcentage === null) return

  await suiviService.mettreAJour(contexte.activite.id, contexte.sousActivite.id, {
    valeurPourcentage: pourcentage,
    commentaire: commentaireSaisi,
  })
  succes.value = `L'avancement de « ${contexte.sousActivite.designation} » a été mis à jour.`
  await charger()
}

function formaterPourcentage(valeur: number) {
  return `${valeur.toLocaleString('fr-FR')} %`
}

onMounted(charger)
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Suivi des activités</h1>
    <p>
      Mettez à jour l'avancement des sous-activités qui vous sont affectées. Un commentaire est
      obligatoire à chaque mise à jour.
    </p>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>
    <p v-if="chargement">Chargement…</p>

    <template v-else-if="activites.length">
      <article v-for="activite in activites" :key="activite.id" class="carte-activite">
        <header class="entete-activite">
          <div>
            <h2>
              <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                {{ activite.code }} — {{ activite.designation }}
              </RouterLink>
            </h2>
            <p>
              Statut : <strong>{{ activite.statut }}</strong> · Priorité :
              {{ activite.priorite ?? 'Non définie' }} · Début prévu :
              {{ formaterDate(activite.dateDebutPrevue) }}
            </p>
          </div>
          <span class="etiquette">
            Sous-activités terminées :
            {{ activite.sousActivitesTerminees }} / {{ activite.nombreSousActivites }}
          </span>
        </header>

        <section class="sous-activites" :aria-label="`Sous-activités de ${activite.code}`">
          <article
            v-for="sousActivite in activite.sousActivites"
            :key="sousActivite.id"
            class="carte-sous-activite"
          >
            <header class="entete-sous-activite">
              <div>
                <h3>
                  <RouterLink
                    :to="{
                      name: 'pro-sous-activite',
                      params: { idActivite: activite.id, idSousActivite: sousActivite.id },
                    }"
                  >
                    {{ sousActivite.code }} — {{ sousActivite.designation }}
                  </RouterLink>
                </h3>
                <p>
                  Statut : <strong>{{ sousActivite.statut }}</strong> · Avancement :
                  <strong>{{ formaterPourcentage(sousActivite.valeurPourcentage) }}</strong>
                </p>
              </div>
              <button
                v-if="activite.codeStatut !== 'TERMINEE' && sousActivite.codeStatut !== 'TERMINEE'"
                type="button"
                class="valider"
                @click="ouvrirMiseAJour(activite, sousActivite)"
              >
                Mettre à jour
              </button>
              <span v-else class="etiquette">
                {{ sousActivite.codeStatut === 'TERMINEE' ? 'Sous-activité terminée' : 'Activité terminée' }}
              </span>
            </header>

            <progress
              :value="sousActivite.valeurPourcentage"
              max="100"
              :aria-label="`Avancement de ${sousActivite.designation}`"
            />
            <p v-if="sousActivite.commentaire" class="commentaire">
              <strong>Dernier commentaire :</strong> {{ sousActivite.commentaire }}
              <small v-if="sousActivite.dateChangement">
                — {{ sousActivite.modifiePar ?? 'Utilisateur' }},
                {{ formaterDateHeure(sousActivite.dateChangement) }}
              </small>
            </p>
            <p v-else class="commentaire">Aucun commentaire enregistré.</p>
          </article>
        </section>
      </article>
    </template>
    <p v-else-if="!erreur">Aucune sous-activité ne vous est affectée à suivre.</p>

    <DialogueAction
      v-if="aMettreAJour"
      titre="Mettre à jour l'avancement"
      action="Enregistrer l'avancement"
      :enregistrer="enregistrerAvancement"
      @fermer="aMettreAJour = null"
    >
      <p>
        {{ aMettreAJour.activite.code }} ·
        <strong>{{ aMettreAJour.sousActivite.designation }}</strong>
      </p>
      <label class="champ">
        Avancement (%)
        <input
          v-model.number="valeurPourcentage"
          type="range"
          :min="aMettreAJour.sousActivite.valeurPourcentage"
          max="100"
          step="0.01"
          required
        />
        <output>{{ formaterPourcentage(valeurPourcentage ?? 0) }}</output>
      </label>
      <label class="champ">
        Commentaire obligatoire
        <textarea v-model="commentaire" rows="4" required />
      </label>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.carte-activite,
.sous-activites {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.carte-activite {
  margin-block: 1.25rem;
  padding: 1.25rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.entete-activite,
.entete-sous-activite {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem 1rem;
}

.entete-activite h2,
.entete-sous-activite h3 {
  margin: 0;
}

.entete-activite p,
.entete-sous-activite p {
  margin-block: 0.5rem 0;
}

.sous-activites {
  padding-left: 1rem;
  border-left: 3px solid var(--color-border);
}

.carte-sous-activite {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

progress {
  width: 100%;
  accent-color: var(--color-primary);
}

.commentaire {
  margin: 0;
}

.commentaire small {
  display: block;
  margin-top: 0.35rem;
  color: var(--color-muted);
}

.champ {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}
</style>
