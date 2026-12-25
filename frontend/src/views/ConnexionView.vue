<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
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
  <main class="page">
    <section class="marque">
      <img src="/logo/logo.png" alt="" class="logo" />
      <p>Suivi des activités et des plans d'action</p>
    </section>

    <section class="panneau">
      <form class="formulaire" novalidate :aria-busy="chargement" @submit.prevent="connecter">
        <img src="/logo/titre.png" alt="GESTIA" class="titre" />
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
              :aria-label="
                motDePasseVisible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'
              "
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
      </form>
    </section>
  </main>
</template>

<style scoped>
.page {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: 100vh;
}

.marque {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1.5rem;
  padding: 2rem;
  color: #fff;
  text-align: center;
  background: var(--color-primary-dark);
}

.logo {
  width: min(220px, 50%);
}

.panneau {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem 1.5rem;
  background: var(--color-surface);
}

.formulaire {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  width: 100%;
  max-width: 380px;
}

.titre {
  align-self: center;
  width: 220px;
}

h1 {
  font-size: 1.5rem;
}

.champ {
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

label {
  font-weight: 600;
}

input {
  width: 100%;
  height: 46px;
  padding: 0 0.875rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius);
}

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

.valider {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.625rem;
  height: 46px;
  color: #fff;
  font-weight: 600;
  background: var(--color-primary);
  border: 0;
  border-radius: var(--radius);
  cursor: pointer;
}

.valider:hover:not(:disabled) {
  background: var(--color-primary-dark);
}

.indicateur {
  width: 1rem;
  height: 1rem;
  border: 2px solid rgb(255 255 255 / 40%);
  border-top-color: var(--color-accent);
  border-radius: 50%;
  animation: rotation 0.8s linear infinite;
}

@keyframes rotation {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 800px) {
  .page {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
  }

  .marque {
    padding: 1.5rem;
    gap: 0.75rem;
  }

  .logo {
    width: 72px;
  }

  .panneau {
    align-items: flex-start;
  }
}
</style>
