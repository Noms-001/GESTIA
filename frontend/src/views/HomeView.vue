<script setup lang="ts">
import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const chargement = ref(false)
const erreur = ref('')

async function deconnecter() {
  chargement.value = true
  erreur.value = ''
  try {
    await auth.seDeconnecter()
  } catch {
    erreur.value = 'La déconnexion a échoué. Réessayez.'
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <header class="entete">
    <img src="/logo/titre.png" alt="GESTIA" class="titre" />
    <button type="button" class="deconnexion" :disabled="chargement" @click="deconnecter">
      {{ chargement ? 'Déconnexion…' : 'Se déconnecter' }}
    </button>
  </header>

  <main class="contenu">
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <h1>Bienvenue, {{ auth.utilisateur?.prenom }} {{ auth.utilisateur?.nom }}</h1>
    <p>Matricule : {{ auth.utilisateur?.matricule }}</p>
  </main>
</template>

<style scoped>
.entete {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.5rem 1.5rem;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.titre {
  height: 48px;
}

.deconnexion {
  padding: 0.5rem 1rem;
  color: var(--color-primary);
  background: transparent;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.deconnexion:hover:not(:disabled) {
  border-color: var(--color-primary);
}

.contenu {
  padding: 2rem 1.5rem;
}

.contenu h1 {
  margin-bottom: 0.5rem;
  font-size: 1.5rem;
}
</style>
