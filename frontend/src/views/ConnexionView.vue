<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthLayout from '@/components/AuthLayout.vue'
import { ErreurApi } from '@/services/http'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const formulaire = reactive({ matricule: '', motDePasse: '' })
const motDePasseVisible = ref(false)
const chargement = ref(false)
const erreur = ref('')

/** N'accepte qu'un chemin interne, pour ne pas rediriger vers un autre site. */
function destination() {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && /^\/(?![/\\])/.test(redirect) ? redirect : '/'
}

async function connecter() {
  if (chargement.value) return

  erreur.value = ''
  const matricule = formulaire.matricule.trim()
  if (!matricule || !formulaire.motDePasse) {
    erreur.value = 'Saisissez votre matricule et votre mot de passe.'
    return
  }

  chargement.value = true
  try {
    await auth.seConnecter({ matricule, motDePasse: formulaire.motDePasse })
    await router.replace(destination())
  } catch (e) {
    formulaire.motDePasse = ''
    erreur.value =
      e instanceof ErreurApi ? e.message : 'Une erreur inattendue est survenue. Réessayez.'
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <AuthLayout>
    <form class="formulaire" novalidate :aria-busy="chargement" @submit.prevent="connecter">
      <h1>Connexion</h1>

      <p v-if="erreur" id="erreur-connexion" class="message-erreur" role="alert">{{ erreur }}</p>

      <div class="champ">
        <label for="matricule">Matricule</label>
        <input
          id="matricule"
          v-model="formulaire.matricule"
          type="text"
          name="username"
          autocomplete="username"
          autocapitalize="none"
          spellcheck="false"
          maxlength="50"
          autofocus
          :disabled="chargement"
          :aria-describedby="erreur ? 'erreur-connexion' : undefined"
        />
      </div>

      <div class="champ">
        <label for="mot-de-passe">Mot de passe</label>
        <div class="saisie-mot-de-passe">
          <input
            id="mot-de-passe"
            v-model="formulaire.motDePasse"
            :type="motDePasseVisible ? 'text' : 'password'"
            name="password"
            autocomplete="current-password"
            maxlength="255"
            :disabled="chargement"
            :aria-describedby="erreur ? 'erreur-connexion' : undefined"
          />
          <button
            type="button"
            class="bascule"
            aria-controls="mot-de-passe"
            :aria-label="motDePasseVisible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'"
            @click="motDePasseVisible = !motDePasseVisible"
          >
            {{ motDePasseVisible ? 'Masquer' : 'Afficher' }}
          </button>
        </div>
      </div>

      <button type="submit" class="valider" :disabled="chargement">
        <span v-if="chargement" class="indicateur" aria-hidden="true"></span>
        {{ chargement ? 'Connexion en cours…' : 'Se connecter' }}
      </button>

      <RouterLink :to="{ name: 'mot-de-passe-oublie' }" class="lien"
        >Mot de passe oublié ?</RouterLink
      >
    </form>
  </AuthLayout>
</template>

<style scoped>
.saisie-mot-de-passe {
  position: relative;
}

.saisie-mot-de-passe input {
  padding-right: 6rem;
}

.bascule {
  position: absolute;
  top: 0;
  right: 0;
  height: 46px;
  padding: 0 0.875rem;
  color: var(--color-primary);
  background: transparent;
  border: 0;
  border-radius: var(--radius);
  cursor: pointer;
}
</style>
