import type { Demarrages } from '@/types/demarrage'
import { requete } from './http'

export const demarrageService = {
  lister: () => requete<Demarrages>('pro', '/demarrages'),

  demarrer: (idActivite: number) =>
    requete<void>('pro', `/demarrages/${idActivite}/demarrage`, { method: 'POST' }),

  demarrerSousActivite: (idActivite: number, idSousActivite: number) =>
    requete<string>('pro', `/demarrages/${idActivite}/sous-activites/${idSousActivite}/demarrage`, {
      method: 'POST',
    }),
}
