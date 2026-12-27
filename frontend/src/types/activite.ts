import type { Option } from './utilisateur'
import type { Demande, EtapesCircuit, Validation } from './validation'

export type TypeIndicateur = 'RISQUE' | 'PERFORMANCE'

export const LIBELLES_TYPE_INDICATEUR: Record<TypeIndicateur, string> = {
  RISQUE: 'Risque',
  PERFORMANCE: 'Performance',
}

export interface Objectif {
  id: number
  code: string
  designation: string
  annee: number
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

export interface Priorite extends Option {
  code: string
}

export interface ReferentielsActivite {
  types: Option[]
  sites: Option[]
  services: Option[]
  /** De la plus urgente à la moins urgente. */
  priorites: Priorite[]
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

export interface SousActiviteDetail extends SousActivite {
  codeStatut: string
  statut: string
  dateDebutReelle: string | null
  dateFinReelle: string | null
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
  codeStatut: string
  statut: string
  modifiable: boolean
  supprimable: boolean
  soumissible: boolean
  /** Le créateur est décideur final : il valide au lieu de soumettre. */
  validationDirecte: boolean
  /** Motif du dernier rejet ou retour. */
  motif: string | null
  etapes: EtapesCircuit
  demande: Demande | null
}

/** Ligne de la liste des activités PTA ou hors PTA. */
export interface ActiviteSuivi {
  id: number
  code: string
  reference: string | null
  designation: string
  type: string | null
  service: string
  idPriorite: number | null
  codeStatut: string
  statut: string
  dateDebutPrevue: string | null
  dateFinPrevue: string | null
}

export interface ListeActivites {
  activites: ActiviteSuivi[]
  page: number
  pages: number
  resultats: number
  /** Nombre par statut selon tous les filtres, sauf le statut. */
  statuts: { code: string; libelle: string; nombre: number }[]
  annees: number[]
  /** Vide hors PTA. */
  objectifs: Objectif[]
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
  supprimable: boolean
  soumissible: boolean
  /** Le créateur est décideur final : il valide au lieu de soumettre. */
  validationDirecte: boolean
  service: Option
  objectif: Objectif | null
  type: Option | null
  site: Option | null
  priorite: Priorite | null
  dateDebutPrevue: string | null
  dateFinPrevue: string | null
  creePar: string
  dateCreation: string
  sousActivites: SousActiviteDetail[]
  resultats: Resultat[]
  indicateurs: Indicateur[]
  etapes: EtapesCircuit
  validations: Validation[]
  /** Nulle si l'utilisateur n'a pas à se prononcer. */
  demande: Demande | null
}

export interface EnregistrementActivite {
  pta: boolean
  annee: number
  idService: number | null
  idObjectif: number | null
  designation: string
  idType: number | null
  idSite: number | null
  idPriorite: number | null
  sousActivites: Omit<SousActivite, 'code'>[]
  resultats: Resultat[]
  idsIndicateurs: number[]
}
