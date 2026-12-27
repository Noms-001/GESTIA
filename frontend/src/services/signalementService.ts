import type {
  ActiviteSignalement,
  CodeSignalement,
  DeclarerSignalement,
  ListeActivitesSignalement,
  ListeSignalements,
  ListeSignalementsExistants,
  SignalementDetail,
  Signalement,
  TypeSignalement,
} from '@/types/signalement'
import { requete } from './http'

export const signalementService = {
  lister: (recherche: string, page: number) =>
    requete<ListeSignalements>(
      'pro',
      `/signalements?recherche=${encodeURIComponent(recherche)}&page=${page}`,
    ),

  consulter: (id: number) => requete<SignalementDetail>('pro', `/signalements/${id}`),

  prochainCode: (type: TypeSignalement) =>
    requete<CodeSignalement>('pro', `/signalements/prochain-code?type=${type}`),

  rechercherActivites: (recherche: string) =>
    requete<ListeActivitesSignalement>(
      'pro',
      `/signalements/activites?recherche=${encodeURIComponent(recherche)}`,
    ),

  rechercherExistants: (recherche: string) =>
    requete<ListeSignalementsExistants>(
      'pro',
      `/signalements/existants?recherche=${encodeURIComponent(recherche)}`,
    ),

  lierExistant: (idOrigine: number, idActivite: number, description: string) =>
    requete<Signalement>('pro', `/signalements/${idOrigine}/activites/${idActivite}`, {
      method: 'POST',
      corps: { description },
    }),

  consulterActivite: (id: number) =>
    requete<ActiviteSignalement>('pro', `/signalements/activites/${id}`),

  declarer: (signalement: DeclarerSignalement) =>
    requete<Signalement>('pro', '/signalements', {
      method: 'POST',
      corps: signalement,
    }),
}
