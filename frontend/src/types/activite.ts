import type { Option } from './utilisateur'

export type TypeIndicateur = 'RISQUE' | 'PERFORMANCE'

export const LIBELLES_TYPE_INDICATEUR: Record<TypeIndicateur, string> = {
  RISQUE: 'Risque',
  PERFORMANCE: 'Performance',
}

export interface Objectif {
  id: number
  code: string
  designation: string
}

export interface Indicateur {
  id: number
  code: string
  designation: string
  type: TypeIndicateur
}

export interface Numero {
  code: string
  /** Absente hors PTA. */
  reference: string | null
}

export interface ReferentielsActivite {
  types: Option[]
  sites: Option[]
  services: Option[]
  /** Nul si l'utilisateur doit choisir le service. */
  idServiceUtilisateur: number | null
  annees: number[]
}

/** Ligne saisie : `id` et `code` sont nuls tant qu'elle n'est pas enregistrée. */
export interface SousActivite {
  id: number | null
  code: string | null
  designation: string
  dateDebutPrevue: string
  dateFinPrevue: string
}

export interface Resultat {
  id: number | null
  designation: string
}

export interface ActiviteResume {
  id: number
  code: string
  reference: string | null
  designation: string
  pta: boolean
  type: string | null
  service: string
  dateDebutPrevue: string | null
  dateFinPrevue: string | null
}

export interface Activite {
  id: number
  code: string
  reference: string | null
  designation: string
  pta: boolean
  annee: number
  statut: { code: string; libelle: string }
  modifiable: boolean
  service: Option
  objectif: Objectif | null
  type: Option | null
  site: Option | null
  dateDebutPrevue: string | null
  dateFinPrevue: string | null
  creePar: string
  dateCreation: string
  sousActivites: SousActivite[]
  resultats: Resultat[]
  indicateurs: Indicateur[]
}

export interface EnregistrementActivite {
  pta: boolean
  annee: number
  idService: number | null
  idObjectif: number | null
  designation: string
  idType: number | null
  idSite: number | null
  sousActivites: Omit<SousActivite, 'code'>[]
  resultats: Resultat[]
  idsIndicateurs: number[]
}
