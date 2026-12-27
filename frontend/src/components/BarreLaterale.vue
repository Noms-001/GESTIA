<script setup lang="ts">
import { useNotificationsStore } from '@/stores/notifications'

const notifications = useNotificationsStore()
</script>

<template>
  <nav class="barre-laterale" aria-label="Navigation principale">
    <h2 id="section-activites">Activités</h2>
    <ul aria-labelledby="section-activites">
      <li>
        <RouterLink :to="{ name: 'pro-activite-creation' }">Créer une activité</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-brouillons' }">Mes brouillons</RouterLink>
      </li>
      <li v-if="notifications.estDecideur">
        <RouterLink :to="{ name: 'pro-a-valider' }">
          À valider
          <span v-if="notifications.aValider">({{ notifications.aValider }})</span>
        </RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-activites-rejetees' }">Activités rejetées</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-affectations' }">Affectation des activités</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-demarrage' }">Démarrage des activités</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-suivi' }">Suivi des activités</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-signalements' }">Liste des signalements</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-signalement' }">Déclarer un signalement</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-plan-action-creation' }">Créer un plan d’action</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-plans-actions' }">Liste des plans d’action</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-suivi-plans-actions' }">Suivi des plans d’action</RouterLink>
      </li>
      <li>
        <RouterLink :to="{ name: 'pro-activites' }">Liste des activités</RouterLink>
      </li>
    </ul>
  </nav>
</template>

<style scoped>
.barre-laterale {
  flex: 0 0 230px;
  padding: 1.5rem 0.75rem;
  background: var(--color-surface);
  border-right: 1px solid var(--color-border);
}

h2 {
  padding: 0 0.75rem 0.5rem;
  font-size: 0.875rem;
}

ul {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  padding: 0;
  list-style: none;
}

a {
  display: block;
  padding: 0.5rem 0.75rem;
  color: var(--color-text);
  text-decoration: none;
  border-radius: var(--radius);
}

a:hover {
  background: var(--color-background);
}

a.router-link-exact-active {
  color: #fff;
  font-weight: 600;
  background: var(--color-primary);
}

@media (max-width: 800px) {
  .barre-laterale {
    flex-basis: auto;
    padding: 0.75rem;
    border-right: 0;
    border-bottom: 1px solid var(--color-border);
  }

  ul {
    flex-flow: row wrap;
  }
}
</style>
