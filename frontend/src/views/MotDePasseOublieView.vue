<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import AuthLayout from '@/components/AuthLayout.vue'
import { authService } from '@/services/authService'
import { messageErreur } from '@/services/http'
import type { Espace } from '@/types/auth'

const props = defineProps<{ espace: Espace }>()

const matricule = ref('')
const chargement = ref(false)
const erreur = ref('')
const demandeEnvoyee = ref(false)

async function demander() {
  if (chargement.value) return

  erreur.value = ''
  const valeur = matricule.value.trim()
  if (!valeur) {
    erreur.value = 'Saisissez votre matricule.'
    return
  }

  chargement.value = true
  try {
    await authService.demanderMotDePasse(props.espace, valeur)
    demandeEnvoyee.value = true
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <AuthLayout>
    <div v-if="demandeEnvoyee" class="formulaire" role="status">
      <h1>Consultez vos emails</h1>
      <p>
        Si ce matricule existe, un nouveau mot de passe a été envoyé à l'adresse email du compte.
        Pensez à vérifier les courriers indésirables.
      </p>
      <p>Rien reçu ? Attendez quelques minutes avant de refaire une demande.</p>
      <RouterLink :to="{ name: `${espace}-connexion` }" class="lien"
        >Retour à la connexion</RouterLink
      >
    </div>

    <form v-else class="formulaire" novalidate :aria-busy="chargement" @submit.prevent="demander">
      <h1>Mot de passe oublié</h1>
      <p>Saisissez votre matricule pour recevoir un nouveau mot de passe par email.</p>

      <p v-if="erreur" id="erreur-demande" class="message-erreur" role="alert">{{ erreur }}</p>

      <div class="champ">
        <label for="matricule">Matricule</label>
        <input
          id="matricule"
          v-model="matricule"
          type="text"
          name="username"
          autocomplete="username"
          autocapitalize="none"
          spellcheck="false"
          maxlength="50"
          autofocus
          :disabled="chargement"
          :aria-describedby="erreur ? 'erreur-demande' : undefined"
        />
      </div>

      <button type="submit" class="valider" :disabled="chargement">
        <span v-if="chargement" class="indicateur" aria-hidden="true"></span>
        {{ chargement ? 'Envoi en cours…' : 'Recevoir un nouveau mot de passe' }}
      </button>

      <RouterLink :to="{ name: `${espace}-connexion` }" class="lien"
        >Retour à la connexion</RouterLink
      >
    </form>
  </AuthLayout>
</template>
