import type {
  Activite,
  ActiviteResume,
  EnregistrementActivite,
  Indicateur,
  Numero,
  Objectif,
  ReferentielsActivite,
} from '@/types/activite'
import { requete } from './http'

export const activiteService = {
  listerReferentiels: () => requete<ReferentielsActivite>('pro', '/activites/referentiels'),

  prochainNumero: (idService: number, annee: number, idObjectif: number | null) =>
    requete<Numero>(
      'pro',
      `/activites/prochain-numero?idService=${idService}&annee=${annee}` +
        (idObjectif === null ? '' : `&idObjectif=${idObjectif}`),
    ),

  listerBrouillons: () => requete<ActiviteResume[]>('pro', '/activites/brouillons'),

  consulter: (id: number) => requete<Activite>('pro', `/activites/${id}`),

  creer: (activite: EnregistrementActivite) =>
    requete<Activite>('pro', '/activites', { method: 'POST', corps: activite }),

  modifier: (id: number, activite: EnregistrementActivite) =>
    requete<Activite>('pro', `/activites/${id}`, { method: 'PUT', corps: activite }),

  supprimer: (id: number) => requete<void>('pro', `/activites/${id}`, { method: 'DELETE' }),

  listerObjectifs: (idService: number, annee: number) =>
    requete<Objectif[]>('pro', `/objectifs-specifiques?idService=${idService}&annee=${annee}`),

  prochainCodeObjectif: (idService: number, annee: number) =>
    requete<Numero>(
      'pro',
      `/objectifs-specifiques/prochain-code?idService=${idService}&annee=${annee}`,
    ),

  creerObjectif: (idService: number, annee: number, designation: string) =>
    requete<Objectif>('pro', '/objectifs-specifiques', {
      method: 'POST',
      corps: { idService, annee, designation },
    }),

  listerIndicateurs: () => requete<Indicateur[]>('pro', '/indicateurs'),
}
