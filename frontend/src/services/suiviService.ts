import type { MettreAJourAvancement, SuiviResponse } from '@/types/suivi'
import { requete } from './http'

export const suiviService = {
  lister: () => requete<SuiviResponse>('pro', '/suivi'),

  mettreAJour: (idActivite: number, idSousActivite: number, avancement: MettreAJourAvancement) =>
    requete<void>('pro', `/suivi/${idActivite}/sous-activites/${idSousActivite}`, {
      method: 'POST',
      corps: avancement,
    }),
}
