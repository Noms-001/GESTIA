import type { CreationPlanAction, PlanActionCree } from '@/types/planAction'
import type { ListeSignalementsExistants } from '@/types/signalement'
import { requete } from './http'

export const planActionService = {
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
