import type {
  Affectations,
  AjouterParticipants,
  AffecterSousActivites,
  ConfirmerAffectation,
  ModifierResponsables,
  ServiceAffectation,
} from '@/types/affectation'
import { requete } from './http'

export const affectationService = {
  lister: () => requete<Affectations>('pro', '/affectations'),

  consulter: (idActivite: number) =>
    requete<ServiceAffectation>('pro', `/affectations/${idActivite}`),

  confirmer: (idActivite: number, affectation: ConfirmerAffectation) =>
    requete<void>('pro', `/affectations/${idActivite}/confirmation`, {
      method: 'POST',
      corps: affectation,
    }),

  ajouterParticipants: (idActivite: number, affectation: AjouterParticipants) =>
    requete<void>('pro', `/affectations/${idActivite}/participants`, {
      method: 'POST',
      corps: affectation,
    }),

  modifierResponsables: (idActivite: number, responsables: ModifierResponsables) =>
    requete<void>('pro', `/affectations/${idActivite}/responsables`, {
      method: 'POST',
      corps: responsables,
    }),

  affecterSousActivites: (idActivite: number, affectation: AffecterSousActivites) =>
    requete<void>('pro', `/affectations/${idActivite}/sous-activites`, {
      method: 'POST',
      corps: affectation,
    }),
}
