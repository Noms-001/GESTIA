import type {
  CreationPlanAction,
  EnregistrerPlanActionAffectations,
  ListeSuiviPlansAction,
  ListePlansAction,
  PlanActionCree,
  PlanActionAffectations,
  PlanActionDetail,
  MiseAJourAvancementPlanAction,
} from '@/types/planAction'
import type { ListeSignalementsExistants } from '@/types/signalement'
import { requete } from './http'

export const planActionService = {
  lister: (recherche: string, statut: string, page: number) =>
    requete<ListePlansAction>(
      'pro',
      `/plans-actions?recherche=${encodeURIComponent(recherche)}&statut=${encodeURIComponent(statut)}&page=${page}`,
    ),

  consulter: (id: number) => requete<PlanActionDetail>('pro', `/plans-actions/${id}`),

  consulterAffectations: (id: number) =>
    requete<PlanActionAffectations>('pro', `/plans-actions/${id}/affectations`),

  enregistrerAffectations: (id: number, affectations: EnregistrerPlanActionAffectations) =>
    requete<void>('pro', `/plans-actions/${id}/affectations`, {
      method: 'POST',
      corps: affectations,
    }),

  listerSuivi: () => requete<ListeSuiviPlansAction>('pro', '/suivi/plans-actions'),

  mettreAJourAvancement: (id: number, avancement: MiseAJourAvancementPlanAction) =>
    requete<void>('pro', `/plans-actions/${id}/avancement`, {
      method: 'PUT',
      corps: avancement,
    }),

  prochainCode: () => requete<{ code: string }>('pro', '/plans-actions/prochain-code'),

  rechercherOrigines: (recherche: string) =>
    requete<ListeSignalementsExistants>(
      'pro',
      `/plans-actions/origines?recherche=${encodeURIComponent(recherche)}`,
    ),

  creer: (planAction: CreationPlanAction) =>
    requete<PlanActionCree>('pro', '/plans-actions', {
      method: 'POST',
      corps: planAction,
    }),
}
