import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { validationService } from '@/services/validationService'
import { useAuthStore } from '@/stores/auth'
import type { Notifications } from '@/types/validation'

/** Notifications et activités à valider, communes à la cloche et au menu. */
export const useNotificationsStore = defineStore('notifications', () => {
  const auth = useAuthStore('pro')
  const recues = ref<Notifications | null>(null)

  const liste = computed(() => recues.value?.notifications ?? [])
  const nonLues = computed(() => recues.value?.nonLues ?? 0)
  const estDecideur = computed(() => recues.value?.decideur ?? false)
  const aValider = computed(() => recues.value?.aValider ?? 0)

  // Un autre utilisateur ne doit pas voir celles du précédent.
  watch(
    () => auth.utilisateur?.id,
    () => {
      recues.value = null
    },
  )

  async function charger() {
    const utilisateur = auth.utilisateur?.id
    if (utilisateur === undefined) return
    try {
      const reponse = await validationService.listerNotifications()
      if (utilisateur === auth.utilisateur?.id) recues.value = reponse
    } catch {
      // Information secondaire : l'état précédent reste affiché jusqu'au prochain essai.
    }
  }

  async function marquerLues(id?: number) {
    try {
      await validationService.marquerLues(id)
    } catch {
      return
    }
    await charger()
  }

  return { liste, nonLues, estDecideur, aValider, charger, marquerLues }
})
