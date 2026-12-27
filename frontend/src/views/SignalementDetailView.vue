<script setup lang="ts">
import { ref, watch } from 'vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { signalementService } from '@/services/signalementService'
import type { SignalementDetail } from '@/types/signalement'
import { formaterDateHeure } from '@/utils/activite'

const props = defineProps<{ id: number }>()

const detail = ref<SignalementDetail | null>(null)
const chargement = ref(true)
const erreur = ref('')
let dernierAppel = 0

async function charger() {
  const appel = ++dernierAppel
  chargement.value = true
  erreur.value = ''
  detail.value = null
  try {
    const resultat = await signalementService.consulter(props.id)
    if (appel === dernierAppel) detail.value = resultat
  } catch (e) {
    if (appel === dernierAppel) erreur.value = messageErreur(e)
  } finally {
    if (appel === dernierAppel) chargement.value = false
  }
}

watch(() => props.id, () => void charger(), { immediate: true })
</script>

<template>
  <EspaceLayout espace="pro">
    <RouterLink :to="{ name: 'pro-signalements' }">Retour à la liste des signalements</RouterLink>
    <p v-if="chargement" aria-live="polite">Chargement du signalement…</p>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>

    <template v-if="detail">
      <h1>{{ detail.code }} — {{ detail.designation }}</h1>
      <dl class="informations">
        <div><dt>Type</dt><dd>{{ detail.type }}</dd></div>
      </dl>

      <section aria-labelledby="titre-activites">
        <h2 id="titre-activites">Activités rattachées</h2>
        <ul v-if="detail.activites.length" class="activites">
          <li v-for="activite in detail.activites" :key="activite.id" class="carte">
            <p>
              <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }">
                <strong>{{ activite.code }}</strong> — {{ activite.designation }}
              </RouterLink>
            </p>
            <p>
              Déclaré par {{ activite.prenomDeclarant }} {{ activite.nomDeclarant }}
              le {{ formaterDateHeure(activite.dateSignalement) }}
            </p>
            <p v-if="activite.description">{{ activite.description }}</p>
          </li>
        </ul>
        <p v-else>Aucune activité n’est rattachée à ce signalement.</p>
      </section>
    </template>
  </EspaceLayout>
</template>

<style scoped>
.informations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr));
  gap: 0.75rem;
  margin-block: 1.5rem;
}

.informations div {
  padding: 0.75rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

dt {
  font-weight: 600;
}

dd {
  margin: 0.25rem 0 0;
}

.activites {
  display: grid;
  gap: 0.75rem;
  padding: 0;
  list-style: none;
}

.carte {
  padding: 1rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}
</style>
