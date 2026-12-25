<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthLayout from '@/components/AuthLayout.vue'
import { messageErreur } from '@/services/http'
import { useAuthStore } from '@/stores/auth'
import { LIBELLES_ESPACE, type Espace } from '@/types/auth'

const props = defineProps<{ espace: Espace }>()

const auth = useAuthStore(props.espace)
const route = useRoute()
const router = useRouter()

const formulaire = reactive({ matricule: '', motDePasse: '' })
const motDePasseVisible = ref(false)
const chargement = ref(false)
const erreur = ref('')

/** N'accepte qu'une page du même espace. */
function destination() {
  const redirect = route.query.redirect
  const racine = `/${props.espace}`
  return typeof redirect === 'string' && redirect.startsWith(`${racine}/`) ? redirect : racine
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
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <AuthLayout>
    <form class="formulaire" novalidate :aria-busy="chargement" @submit.prevent="connecter">
      <h1>{{ LIBELLES_ESPACE[espace] }}</h1>
      <p>Connectez-vous avec votre matricule.</p>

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

      <RouterLink :to="{ name: `${espace}-mot-de-passe-oublie` }" class="lien"
        >Mot de passe oublié ?</RouterLink
      >
      <RouterLink :to="{ name: 'accueil' }" class="lien">Changer d'espace</RouterLink>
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
