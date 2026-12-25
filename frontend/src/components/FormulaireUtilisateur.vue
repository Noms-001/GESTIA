<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { messageErreur } from '@/services/http'
import { utilisateurService } from '@/services/utilisateurService'
import type { CreationUtilisateur, Referentiels, Utilisateur } from '@/types/utilisateur'

const emit = defineEmits<{ cree: [utilisateur: Utilisateur]; annuler: [] }>()

const formulaire = reactive<CreationUtilisateur>({
  matricule: '',
  nom: '',
  prenom: '',
  email: '',
  telephone: '',
  idPoste: null,
  idDepartement: null,
  idService: null,
})
const referentiels = ref<Referentiels>({ postes: [], departements: [], services: [] })
const chargement = ref(false)
const erreur = ref('')

const servicesDuDepartement = computed(() =>
  referentiels.value.services.filter((s) => s.idDepartement === formulaire.idDepartement),
)

watch(
  () => formulaire.idDepartement,
  () => {
    formulaire.idService = null
  },
)

onMounted(async () => {
  try {
    referentiels.value = await utilisateurService.listerReferentiels()
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

async function creer() {
  if (chargement.value) return
  chargement.value = true
  erreur.value = ''
  try {
    emit('cree', await utilisateurService.creer({ ...formulaire }))
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <form class="formulaire" :aria-busy="chargement" @submit.prevent="creer">
    <h2 id="titre-creation">Nouvel utilisateur</h2>
    <p>Le compte sera créé inactif. Les identifiants sont envoyés à l'activation.</p>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>

    <div class="grille">
      <div class="champ">
        <label for="creation-matricule">Matricule *</label>
        <input id="creation-matricule" v-model="formulaire.matricule" maxlength="50" required />
      </div>
      <div class="champ">
        <label for="creation-email">Email *</label>
        <input
          id="creation-email"
          v-model="formulaire.email"
          type="email"
          maxlength="100"
          required
        />
      </div>
      <div class="champ">
        <label for="creation-nom">Nom *</label>
        <input id="creation-nom" v-model="formulaire.nom" maxlength="250" required />
      </div>
      <div class="champ">
        <label for="creation-prenom">Prénom *</label>
        <input id="creation-prenom" v-model="formulaire.prenom" maxlength="250" required />
      </div>
      <div class="champ">
        <label for="creation-telephone">Téléphone</label>
        <input id="creation-telephone" v-model="formulaire.telephone" type="tel" maxlength="20" />
      </div>
      <div class="champ">
        <label for="creation-poste">Poste *</label>
        <select id="creation-poste" v-model="formulaire.idPoste" required>
          <option :value="null" disabled>Choisir un poste</option>
          <option v-for="poste in referentiels.postes" :key="poste.id" :value="poste.id">
            {{ poste.nom }}
          </option>
        </select>
      </div>
      <div class="champ">
        <label for="creation-departement">Département</label>
        <select id="creation-departement" v-model="formulaire.idDepartement">
          <option :value="null">Aucun</option>
          <option
            v-for="departement in referentiels.departements"
            :key="departement.id"
            :value="departement.id"
          >
            {{ departement.nom }}
          </option>
        </select>
      </div>
      <div class="champ">
        <label for="creation-service">Service</label>
        <select
          id="creation-service"
          v-model="formulaire.idService"
          :disabled="formulaire.idDepartement === null"
        >
          <option :value="null">Aucun</option>
          <option v-for="service in servicesDuDepartement" :key="service.id" :value="service.id">
            {{ service.nom }}
          </option>
        </select>
      </div>
    </div>

    <div class="actions">
      <button type="button" class="secondaire" :disabled="chargement" @click="emit('annuler')">
        Annuler
      </button>
      <button type="submit" class="valider" :disabled="chargement">
        {{ chargement ? 'Création…' : "Créer l'utilisateur" }}
      </button>
    </div>
  </form>
</template>

<style scoped>
.formulaire {
  max-width: none;
}

.grille {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 1rem;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
}
</style>
