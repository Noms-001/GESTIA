<script setup lang="ts">
import EspaceLayout from '@/components/EspaceLayout.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore('pro')
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Bienvenue, {{ auth.utilisateur?.prenom }} {{ auth.utilisateur?.nom }}</h1>
    <p>Matricule : {{ auth.utilisateur?.matricule }}</p>
  </EspaceLayout>
</template>
