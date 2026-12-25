import type { ConnexionReponse, Espace, Identifiants } from '@/types/auth'
import { requete } from './http'

export const authService = {
  connecter: (espace: Espace, identifiants: Identifiants) =>
    requete<ConnexionReponse>(espace, '/auth/connexion', { method: 'POST', corps: identifiants }),

  rafraichir: (espace: Espace) =>
    requete<ConnexionReponse>(espace, '/auth/rafraichir', { method: 'POST' }),

  demanderMotDePasse: (espace: Espace, matricule: string) =>
    requete<void>(espace, '/auth/mot-de-passe-oublie', { method: 'POST', corps: { matricule } }),

  deconnecter: (espace: Espace) => requete<void>(espace, '/auth/deconnexion', { method: 'POST' }),
}
