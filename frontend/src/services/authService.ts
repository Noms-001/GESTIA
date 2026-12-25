import type { ConnexionReponse, Identifiants } from '@/types/auth'
import { requete } from './http'

export const authService = {
  connecter: (identifiants: Identifiants) =>
    requete<ConnexionReponse>('/auth/connexion', { method: 'POST', corps: identifiants }),

  rafraichir: () => requete<ConnexionReponse>('/auth/rafraichir', { method: 'POST' }),

  demanderMotDePasse: (matricule: string) =>
    requete<void>('/auth/mot-de-passe-oublie', { method: 'POST', corps: { matricule } }),

  deconnecter: () => requete<void>('/auth/deconnexion', { method: 'POST' }),
}
