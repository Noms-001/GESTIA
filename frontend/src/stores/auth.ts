import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authService } from '@/services/authService'
import { definirJeton, definirRenouvellement } from '@/services/http'
import type { ConnexionReponse, Identifiants, UtilisateurConnecte } from '@/types/auth'

export const useAuthStore = defineStore('auth', () => {
  const utilisateur = ref<UtilisateurConnecte | null>(null)
  const estConnecte = computed(() => utilisateur.value !== null)

  let initialisation: Promise<boolean> | null = null
  let renouvellement: Promise<boolean> | null = null

  function ouvrirSession(reponse: ConnexionReponse) {
    definirJeton(reponse.jeton)
    utilisateur.value = reponse.utilisateur
  }

  function fermerSession() {
    definirJeton(null)
    utilisateur.value = null
  }

  /** Les appels simultanés partagent le même renouvellement. */
  function renouveler() {
    renouvellement ??= authService
      .rafraichir()
      .then((reponse) => {
        ouvrirSession(reponse)
        return true
      })
      .catch(() => {
        fermerSession()
        return false
      })
      .finally(() => {
        renouvellement = null
      })
    return renouvellement
  }

  /** Restaure la session au chargement de la page grâce au cookie HttpOnly. */
  function initialiser() {
    initialisation ??= renouveler()
    return initialisation
  }

  async function seConnecter(identifiants: Identifiants) {
    ouvrirSession(await authService.connecter(identifiants))
  }

  async function seDeconnecter() {
    await authService.deconnecter()
    fermerSession()
  }

  definirRenouvellement(renouveler)

  return { utilisateur, estConnecte, initialiser, seConnecter, seDeconnecter }
})
