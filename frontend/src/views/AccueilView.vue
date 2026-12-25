<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { LIBELLES_ESPACE, type Espace } from '@/types/auth'

const espaces: { code: Espace; description: string }[] = [
  { code: 'pro', description: "Suivre les activités et les plans d'action." },
  { code: 'admin', description: 'Gérer les comptes des utilisateurs.' },
]
</script>

<template>
  <main class="accueil">
    <img src="/logo/logo.png" alt="GESTIA" class="logo" />
    <h1>Choisissez votre espace</h1>

    <div class="cartes">
      <RouterLink
        v-for="espace in espaces"
        :key="espace.code"
        :to="{ name: `${espace.code}-connexion` }"
        class="carte"
      >
        <h2>{{ LIBELLES_ESPACE[espace.code] }}</h2>
        <p>{{ espace.description }}</p>
        <span class="action">Se connecter</span>
      </RouterLink>
    </div>
  </main>
</template>

<style scoped>
.accueil {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1.5rem;
  min-height: 100vh;
  padding: 2rem 1.5rem;
  color: #fff;
  text-align: center;
  background: var(--color-primary-dark);
}

.logo {
  width: 120px;
}

.cartes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 1.5rem;
  width: 100%;
  max-width: 760px;
}

.carte {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding: 2rem 1.5rem;
  color: var(--color-text);
  text-decoration: none;
  background: var(--color-surface);
  border-radius: var(--radius);
}

.carte h2 {
  color: var(--color-primary);
  font-size: 1.25rem;
}

.action {
  margin-top: auto;
  padding: 0.625rem 1rem;
  color: #fff;
  font-weight: 600;
  background: var(--color-primary);
  border-radius: var(--radius);
}

.carte:hover .action {
  background: var(--color-primary-dark);
}
</style>
