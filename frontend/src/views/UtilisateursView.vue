<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import FormulaireUtilisateur from '@/components/FormulaireUtilisateur.vue'
import { messageErreur } from '@/services/http'
import { utilisateurService } from '@/services/utilisateurService'
import { useAuthStore } from '@/stores/auth'
import type { Utilisateur } from '@/types/utilisateur'

const auth = useAuthStore('admin')

const utilisateurs = ref<Utilisateur[]>([])
const chargement = ref(true)
const idEnCours = ref<number | null>(null)
const erreur = ref('')
const succes = ref('')

const dialogue = useTemplateRef<HTMLDialogElement>('dialogue')
const creationOuverte = ref(false)

async function charger() {
  try {
    utilisateurs.value = await utilisateurService.lister()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

function ouvrirCreation() {
  erreur.value = ''
  succes.value = ''
  creationOuverte.value = true
  dialogue.value?.showModal()
}

async function apresCreation(utilisateur: Utilisateur) {
  dialogue.value?.close()
  succes.value = `Le compte ${utilisateur.matricule} est créé. Activez-le pour envoyer ses identifiants.`
  await charger()
}

async function changerStatut(utilisateur: Utilisateur) {
  const nom = `${utilisateur.prenom} ${utilisateur.nom}`
  if (utilisateur.actif && !window.confirm(`Désactiver le compte de ${nom} ?`)) return

  erreur.value = ''
  succes.value = ''
  idEnCours.value = utilisateur.id
  try {
    const modifie = utilisateur.actif
      ? await utilisateurService.desactiver(utilisateur.id)
      : await utilisateurService.activer(utilisateur.id)
    utilisateurs.value = utilisateurs.value.map((u) => (u.id === modifie.id ? modifie : u))
    succes.value = modifie.actif
      ? `Le compte de ${nom} est activé. Ses identifiants ont été envoyés à ${modifie.email}.`
      : `Le compte de ${nom} est désactivé.`
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    idEnCours.value = null
  }
}

onMounted(charger)
</script>

<template>
  <EspaceLayout espace="admin">
    <div class="barre">
      <h1>Utilisateurs</h1>
      <button type="button" class="valider" @click="ouvrirCreation">Nouvel utilisateur</button>
    </div>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <p v-if="chargement">Chargement…</p>
    <div v-else-if="utilisateurs.length" class="tableau">
      <table>
        <thead>
          <tr>
            <th scope="col">Matricule</th>
            <th scope="col">Nom</th>
            <th scope="col">Email</th>
            <th scope="col">Poste</th>
            <th scope="col">Département / service</th>
            <th scope="col">Statut</th>
            <th scope="col">Action</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="utilisateur in utilisateurs" :key="utilisateur.id">
            <td>{{ utilisateur.matricule }}</td>
            <td>{{ utilisateur.nom }} {{ utilisateur.prenom }}</td>
            <td>{{ utilisateur.email }}</td>
            <td>{{ utilisateur.poste }}</td>
            <td>
              {{
                [utilisateur.departement, utilisateur.service].filter(Boolean).join(' / ') || '–'
              }}
            </td>
            <td>
              <span class="statut" :class="{ actif: utilisateur.actif }">
                {{ utilisateur.actif ? 'Actif' : 'Inactif' }}
              </span>
            </td>
            <td>
              <span v-if="utilisateur.id === auth.utilisateur?.id">Votre compte</span>
              <button
                v-else
                type="button"
                class="secondaire"
                :disabled="idEnCours !== null"
                @click="changerStatut(utilisateur)"
              >
                <template v-if="idEnCours === utilisateur.id">En cours…</template>
                <template v-else>{{ utilisateur.actif ? 'Désactiver' : 'Activer' }}</template>
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p v-else-if="!erreur">Aucun utilisateur pour le moment.</p>

    <dialog ref="dialogue" aria-labelledby="titre-creation" @close="creationOuverte = false">
      <FormulaireUtilisateur
        v-if="creationOuverte"
        @cree="apresCreation"
        @annuler="dialogue?.close()"
      />
    </dialog>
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

.tableau {
  overflow-x: auto;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 0.75rem 1rem;
  text-align: left;
  border-bottom: 1px solid var(--color-border);
}

tbody tr:last-child td {
  border-bottom: 0;
}

.statut {
  padding: 0.125rem 0.625rem;
  background: var(--color-border);
  border-radius: 999px;
}

.statut.actif {
  color: var(--color-success);
  background: var(--color-success-background);
}

dialog {
  width: min(720px, calc(100% - 2rem));
  margin: auto;
  padding: 1.5rem;
  color: var(--color-text);
  background: var(--color-surface);
  border: 0;
  border-radius: var(--radius);
}

dialog::backdrop {
  background: rgb(4 30 79 / 60%);
}
</style>
