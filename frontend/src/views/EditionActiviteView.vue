<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import EspaceLayout from '@/components/EspaceLayout.vue'
import FormulaireActivite from '@/components/FormulaireActivite.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import type { Activite, ReferentielsActivite } from '@/types/activite'

/** Création, ou modification si un identifiant est fourni. */
const props = defineProps<{ id?: number }>()

const router = useRouter()
const activite = ref<Activite>()
const referentiels = ref<ReferentielsActivite>()
const erreur = ref('')

onMounted(async () => {
  try {
    const [listes, existante] = await Promise.all([
      activiteService.listerReferentiels(),
      props.id === undefined ? undefined : activiteService.consulter(props.id),
    ])
    if (existante && !existante.modifiable) {
      await router.replace({ name: 'pro-activite', params: { id: existante.id } })
      return
    }
    activite.value = existante
    referentiels.value = listes
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

function afficherDetail(enregistree: Activite, message: string) {
  router.push({ name: 'pro-activite', params: { id: enregistree.id }, state: { message } })
}
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>{{ id === undefined ? 'Créer une activité' : "Modifier l'activité" }}</h1>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <FormulaireActivite
      v-else-if="referentiels"
      :activite="activite"
      :referentiels="referentiels"
      @enregistree="afficherDetail"
    />
    <p v-else>Chargement…</p>
  </EspaceLayout>
</template>
