<script setup lang="ts">
import { watch } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

// Déconnexion ou session expirée : retour à l'écran de connexion.
watch(
  () => auth.estConnecte,
  (connecte) => {
    if (!connecte && !route.meta.publique) router.push({ name: 'connexion' })
  },
)
</script>

<template>
  <RouterView />
</template>
