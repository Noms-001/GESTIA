import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authService } from '@/services/authService'
import { definirJeton, definirRenouvellement } from '@/services/http'
import type { ConnexionReponse, Espace, Identifiants, UtilisateurConnecte } from '@/types/auth'

function definirAuthStore(espace: Espace) {
  return defineStore(`auth-${espace}`, () => {
    const utilisateur = ref<UtilisateurConnecte | null>(null)
    const estConnecte = computed(() => utilisateur.value !== null)

    let initialisation: Promise<boolean> | null = null
    let renouvellement: Promise<boolean> | null = null

    function ouvrirSession(reponse: ConnexionReponse) {
      definirJeton(espace, reponse.jeton)
      utilisateur.value = reponse.utilisateur
    }

    function fermerSession() {
      definirJeton(espace, undefined)
      utilisateur.value = null
    }

    /** Les appels simultanés partagent le même renouvellement. */
    function renouveler() {
      renouvellement ??= authService
        .rafraichir(espace)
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
      ouvrirSession(await authService.connecter(espace, identifiants))
    }

    async function seDeconnecter() {
      await authService.deconnecter(espace)
      fermerSession()
    }

    definirRenouvellement(espace, renouveler)

    return { utilisateur, estConnecte, initialiser, seConnecter, seDeconnecter }
  })
}

const stores = {
  pro: definirAuthStore('pro'),
  admin: definirAuthStore('admin'),
}

/** Chaque espace a sa propre session. */
export function useAuthStore(espace: Espace) {
  return stores[espace]()
}
