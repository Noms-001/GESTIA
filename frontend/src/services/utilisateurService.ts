import type { CreationUtilisateur, Referentiels, Utilisateur } from '@/types/utilisateur'
import { requete } from './http'

export const utilisateurService = {
  lister: () => requete<Utilisateur[]>('admin', '/utilisateurs'),

  listerReferentiels: () => requete<Referentiels>('admin', '/referentiels'),

  creer: (utilisateur: CreationUtilisateur) =>
    requete<Utilisateur>('admin', '/utilisateurs', { method: 'POST', corps: utilisateur }),

  activer: (id: number) =>
    requete<Utilisateur>('admin', `/utilisateurs/${id}/activation`, { method: 'POST' }),

  desactiver: (id: number) =>
    requete<Utilisateur>('admin', `/utilisateurs/${id}/desactivation`, { method: 'POST' }),
}
