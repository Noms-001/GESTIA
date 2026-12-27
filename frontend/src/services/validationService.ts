import type { ActiviteAValider, ActiviteRejetee, Decision, Notifications } from '@/types/validation'
import { requete } from './http'

export const validationService = {
  listerAValider: () => requete<ActiviteAValider[]>('pro', '/activites/a-valider'),

  listerRejetees: () => requete<ActiviteRejetee[]>('pro', '/activites/rejetees'),

  soumettre: (idActivite: number) =>
    requete<void>('pro', `/activites/${idActivite}/soumission`, { method: 'POST' }),

  decider: (idActivite: number, idValidation: number, decision: Decision, commentaire: string) =>
    requete<void>('pro', `/activites/${idActivite}/decision`, {
      method: 'POST',
      corps: { idValidation, decision, commentaire },
    }),

  listerNotifications: () => requete<Notifications>('pro', '/notifications'),

  /** Sans identifiant, toutes les notifications sont marquées comme lues. */
  marquerLues: (id?: number) =>
    requete<void>('pro', `/notifications/lecture${id === undefined ? '' : `?id=${id}`}`, {
      method: 'POST',
    }),
}
