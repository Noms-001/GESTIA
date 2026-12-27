<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, useTemplateRef } from 'vue'
import { useRouter } from 'vue-router'
import { useNotificationsStore } from '@/stores/notifications'
import type { NotificationRecue } from '@/types/validation'
import { formaterDateHeure } from '@/utils/activite'

const ACTUALISATION_MS = 60_000

const router = useRouter()
const notifications = useNotificationsStore()
const racine = useTemplateRef<HTMLElement>('racine')
const bouton = useTemplateRef<HTMLButtonElement>('bouton')
const ouvert = ref(false)

let minuterie: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  void notifications.charger()
  minuterie = setInterval(() => {
    if (!document.hidden) void notifications.charger()
  }, ACTUALISATION_MS)
  document.addEventListener('click', fermerDehors)
})
onBeforeUnmount(() => {
  clearInterval(minuterie)
  document.removeEventListener('click', fermerDehors)
})

function fermerDehors(evenement: MouseEvent) {
  if (!racine.value?.contains(evenement.target as Node)) ouvert.value = false
}

function basculer() {
  ouvert.value = !ouvert.value
  if (ouvert.value) void notifications.charger()
}

function fermer() {
  ouvert.value = false
  bouton.value?.focus()
}

function ouvrir(notification: NotificationRecue) {
  ouvert.value = false
  if (!notification.lue) void notifications.marquerLues(notification.id)
  if (notification.idActivite !== null) {
    void router.push({ name: 'pro-activite', params: { id: notification.idActivite } })
  }
}
</script>

<template>
  <div ref="racine" class="cloche" @keydown.esc="fermer">
    <button
      ref="bouton"
      type="button"
      class="secondaire"
      aria-controls="panneau-notifications"
      :aria-expanded="ouvert"
      @click="basculer"
    >
      Notifications
      <span v-if="notifications.nonLues" class="nombre">
        {{ notifications.nonLues }}<span class="masque"> non lues</span>
      </span>
    </button>
    <div v-if="ouvert" id="panneau-notifications" class="panneau">
      <button
        v-if="notifications.nonLues"
        type="button"
        class="tout-lire"
        @click="notifications.marquerLues()"
      >
        Tout marquer comme lu
      </button>
      <ul v-if="notifications.liste.length">
        <li v-for="notification in notifications.liste" :key="notification.id">
          <button
            type="button"
            class="notification"
            :class="{ nouvelle: !notification.lue }"
            @click="ouvrir(notification)"
          >
            <strong>{{ notification.titre }}</strong>
            <span class="message">{{ notification.message }}</span>
            <time :datetime="notification.dateCreation">
              {{ formaterDateHeure(notification.dateCreation) }}
            </time>
          </button>
        </li>
      </ul>
      <p v-else>Aucune notification.</p>
    </div>
  </div>
</template>

<style scoped>
.cloche {
  position: relative;
}

.nombre {
  display: inline-block;
  min-width: 1.5rem;
  margin-left: 0.25rem;
  padding: 0 0.375rem;
  color: #fff;
  font-weight: 600;
  text-align: center;
  background: var(--color-error);
  border-radius: 999px;
}

.panneau {
  position: absolute;
  z-index: 20;
  top: calc(100% + 0.5rem);
  right: 0;
  width: min(400px, calc(100vw - 2rem));
  max-height: 70vh;
  padding: 0.5rem;
  overflow-y: auto;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius);
  box-shadow: 0 8px 24px rgb(4 30 79 / 15%);
}

.panneau p {
  padding: 0.75rem;
}

.panneau ul {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  padding: 0;
  list-style: none;
}

.tout-lire {
  padding: 0.375rem 0.75rem;
  color: var(--color-primary);
  background: transparent;
  border: 0;
  cursor: pointer;
}

.notification {
  display: flex;
  flex-direction: column;
  width: 100%;
  padding: 0.625rem 0.75rem;
  text-align: left;
  background: transparent;
  border: 0;
  border-radius: 6px;
  cursor: pointer;
}

.notification:not(.nouvelle) strong {
  font-weight: 400;
}

.notification.nouvelle {
  background: var(--color-background);
}

.notification:hover {
  background: var(--color-border);
}

.message {
  white-space: pre-line;
}

@media (max-width: 800px) {
  .panneau {
    right: auto;
    left: 0;
  }
}
</style>
