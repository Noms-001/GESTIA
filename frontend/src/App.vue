<script setup lang="ts">
import { watch } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()

// Déconnexion ou session expirée : retour à la connexion du même espace.
watch(
  () => {
    const { espace, publique } = route.meta
    return espace && !publique && !useAuthStore(espace).estConnecte ? espace : null
  },
  (espace) => {
    if (espace) router.push({ name: `${espace}-connexion` })
  },
)
</script>

<template>
  <!-- La clé évite de réutiliser un formulaire rempli quand on change d'espace. -->
  <RouterView :key="route.meta.espace" />
</template>
