<script setup lang="ts">
import { onMounted, ref } from 'vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { livrableService } from '@/services/livrableService'
import { messageErreur } from '@/services/http'
import type { FichierLivrable, LivrableBrouillon, SousActiviteDetail } from '@/types/livrable'
import { formaterDate, formaterDateHeure } from '@/utils/activite'

const props = defineProps<{ idActivite: number; idSousActivite: number }>()

const detail = ref<SousActiviteDetail | null>(null)
const brouillons = ref<LivrableBrouillon[]>([nouveauLivrable()])
const chargement = ref(true)
const enregistrement = ref(false)
const fichierEnCours = ref<number | null>(null)
const cleFormulaire = ref(0)
const erreur = ref('')
const succes = ref('')

function nouveauLivrable(): LivrableBrouillon {
  return { designation: '', description: '', fichiers: [] }
}

async function charger() {
  chargement.value = true
  erreur.value = ''
  try {
    detail.value = await livrableService.consulter(props.idActivite, props.idSousActivite)
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

function definirFichiers(index: number, evenement: Event) {
  const input = evenement.currentTarget
  const brouillon = brouillons.value[index]
  if (!(input instanceof HTMLInputElement) || !brouillon) return
  brouillon.fichiers = Array.from(input.files ?? [])
}

function ajouterLigne() {
  brouillons.value.push(nouveauLivrable())
}

function retirerLigne(index: number) {
  if (brouillons.value.length > 1) brouillons.value.splice(index, 1)
}

async function enregistrer() {
  if (!detail.value || enregistrement.value) return
  if (brouillons.value.some((livrable) => !livrable.designation.trim())) {
    erreur.value = 'La désignation de chaque livrable est obligatoire.'
    return
  }
  enregistrement.value = true
  erreur.value = ''
  succes.value = ''
  try {
    const finaliser = detail.value.codeStatut === 'TERMINEE'
    detail.value = await livrableService.ajouter(
      props.idActivite,
      props.idSousActivite,
      brouillons.value,
      finaliser,
    )
    brouillons.value = [nouveauLivrable()]
    cleFormulaire.value += 1
    succes.value = finaliser
      ? 'Les livrables finaux ont été enregistrés et le dépôt est clôturé.'
      : 'Les livrables ont été enregistrés.'
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    enregistrement.value = false
  }
}

async function telecharger(fichier: FichierLivrable) {
  if (!detail.value) return
  fichierEnCours.value = fichier.id
  erreur.value = ''
  try {
    const blob = await livrableService.telecharger(
      props.idActivite,
      props.idSousActivite,
      fichier.id,
    )
    const url = URL.createObjectURL(blob)
    const lien = document.createElement('a')
    lien.href = url
    lien.download = fichier.nomOriginal
    lien.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    fichierEnCours.value = null
  }
}

function formaterTaille(taille: number) {
  return new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 1 }).format(taille / 1024) + ' Ko'
}

onMounted(charger)
</script>

<template>
  <EspaceLayout espace="pro">
    <template v-if="detail">
      <RouterLink :to="{ name: 'pro-activite', params: { id: detail.idActivite } }">
        Retour à l'activité {{ detail.codeActivite }}
      </RouterLink>
      <h1>{{ detail.code }} — {{ detail.designation }}</h1>
      <p>
        Activité : <strong>{{ detail.codeActivite }} — {{ detail.designationActivite }}</strong>
      </p>
      <p>
        Statut : <strong>{{ detail.statut }}</strong> · Avancement :
        <strong>{{ detail.valeurPourcentage }} %</strong>
      </p>

      <section class="carte" aria-labelledby="titre-informations">
        <h2 id="titre-informations">Informations de la sous-activité</h2>
        <dl class="informations">
          <div><dt>Début prévu</dt><dd>{{ formaterDate(detail.dateDebutPrevue) }}</dd></div>
          <div><dt>Fin prévue</dt><dd>{{ formaterDate(detail.dateFinPrevue) }}</dd></div>
          <div><dt>Début réel</dt><dd>{{ formaterDate(detail.dateDebutReelle) }}</dd></div>
          <div><dt>Fin réelle</dt><dd>{{ formaterDate(detail.dateFinReelle) }}</dd></div>
          <div class="participants">
            <dt>Participants affectés</dt>
            <dd>{{ detail.participants.length ? detail.participants.join(', ') : 'Aucun' }}</dd>
          </div>
        </dl>
        <p v-if="detail.commentaire">
          <strong>Dernier commentaire :</strong> {{ detail.commentaire }}
          <small v-if="detail.dateChangement">
            — {{ detail.modifiePar ?? 'Utilisateur' }},
            {{ formaterDateHeure(detail.dateChangement) }}
          </small>
        </p>
      </section>

      <section class="carte" aria-labelledby="titre-livrables">
        <h2 id="titre-livrables">Livrables</h2>
        <p v-if="detail.livrablesFinalises" class="message-succes" role="status">
          Le dépôt des livrables est clôturé.
        </p>
        <p v-else-if="detail.codeStatut === 'TERMINEE'">
          Ajoutez ici vos livrables finaux et leurs fichiers facultatifs. Cette dernière soumission
          clôturera le dépôt.
        </p>
        <p v-else-if="detail.codeStatut === 'EN_COURS'">
          Vous pouvez ajouter des livrables pendant l'avancement de la sous-activité. Les fichiers
          sont facultatifs.
        </p>
        <p v-else>Les livrables pourront être ajoutés lorsque la sous-activité sera en cours.</p>

        <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
        <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

        <article v-for="livrable in detail.livrables" :key="livrable.id" class="livrable">
          <h3>{{ livrable.designation }}</h3>
          <p v-if="livrable.description">{{ livrable.description }}</p>
          <ul v-if="livrable.fichiers.length">
            <li v-for="fichier in livrable.fichiers" :key="fichier.id">
              {{ fichier.nomOriginal }} — {{ formaterTaille(fichier.taille) }}
              <button
                type="button"
                class="secondaire"
                :disabled="fichierEnCours === fichier.id"
                @click="telecharger(fichier)"
              >
                {{ fichierEnCours === fichier.id ? 'Téléchargement…' : 'Télécharger' }}
              </button>
            </li>
          </ul>
          <p v-else>Aucun fichier joint.</p>
        </article>
        <p v-if="!detail.livrables.length">Aucun livrable enregistré.</p>

        <form v-if="detail.peutAjouterLivrables" class="formulaire" @submit.prevent="enregistrer">
          <fieldset v-for="(livrable, index) in brouillons" :key="`${cleFormulaire}-${index}`">
            <legend>Livrable {{ index + 1 }}</legend>
            <label class="champ">
              Désignation
              <input v-model="livrable.designation" maxlength="250" required />
            </label>
            <label class="champ">
              Description (facultative)
              <textarea v-model="livrable.description" rows="3" />
            </label>
            <label class="champ">
              Fichiers (facultatifs, 10 maximum)
              <input type="file" multiple @change="definirFichiers(index, $event)" />
            </label>
            <ul v-if="livrable.fichiers.length">
              <li v-for="fichier in livrable.fichiers" :key="fichier.name + fichier.size">
                {{ fichier.name }} — {{ formaterTaille(fichier.size) }}
              </li>
            </ul>
            <button
              v-if="brouillons.length > 1"
              type="button"
              class="secondaire"
              @click="retirerLigne(index)"
            >
              Retirer ce livrable
            </button>
          </fieldset>
          <button type="button" class="secondaire" @click="ajouterLigne">Ajouter un livrable</button>
          <button type="submit" class="valider" :disabled="enregistrement">
            {{
              enregistrement
                ? 'Enregistrement…'
                : detail.codeStatut === 'TERMINEE'
                  ? 'Enregistrer et clôturer les livrables'
                  : 'Enregistrer les livrables'
            }}
          </button>
        </form>
      </section>
    </template>
    <p v-else-if="chargement">Chargement…</p>
    <p v-else-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
  </EspaceLayout>
</template>

<style scoped>
.carte {
  padding: 1.25rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.informations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 0.75rem 1.25rem;
}

.informations dt {
  font-weight: 600;
}

.informations dd {
  margin: 0.25rem 0 0;
}

.participants {
  grid-column: 1 / -1;
}

.livrable {
  padding-block: 0.75rem;
  border-top: 1px solid var(--color-border);
}

.livrable h3 {
  margin-block: 0 0.5rem;
}

.formulaire,
fieldset,
.champ {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

fieldset {
  margin: 0;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.champ input,
.champ textarea {
  width: 100%;
}

small {
  display: block;
}
</style>
