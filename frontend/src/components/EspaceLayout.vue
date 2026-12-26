<script setup lang="ts">
import { ref } from 'vue'
import BarreLaterale from '@/components/BarreLaterale.vue'
import ClocheNotifications from '@/components/ClocheNotifications.vue'
import { useAuthStore } from '@/stores/auth'
import { LIBELLES_ESPACE, type Espace } from '@/types/auth'

const props = defineProps<{ espace: Espace }>()

const auth = useAuthStore(props.espace)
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
    <div class="identite">
      <img src="/logo/titre.png" alt="GESTIA" class="titre" />
      <span>{{ LIBELLES_ESPACE[espace] }}</span>
    </div>
    <div class="session">
      <ClocheNotifications v-if="espace === 'pro'" />
      <span>{{ auth.utilisateur?.prenom }} {{ auth.utilisateur?.nom }}</span>
      <button type="button" class="secondaire" :disabled="chargement" @click="deconnecter">
        {{ chargement ? 'Déconnexion…' : 'Se déconnecter' }}
      </button>
    </div>
  </header>

  <div class="corps">
    <BarreLaterale v-if="espace === 'pro'" />
    <main class="contenu">
      <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
      <slot />
    </main>
  </div>
</template>

<style scoped>
.entete {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem 1rem;
  padding: 0.5rem 1.5rem;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.identite,
.session {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.titre {
  height: 48px;
}

.corps {
  display: flex;
  min-height: calc(100vh - 65px);
}

.contenu {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 1.25rem;
  min-width: 0;
  max-width: 1280px;
  margin: 0 auto;
  padding: 2rem 1.5rem;
}

@media (max-width: 800px) {
  .corps {
    flex-direction: column;
  }

  .contenu {
    width: 100%;
  }
}
</style>
