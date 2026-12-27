import type { Option } from './utilisateur'

export interface Affectations {
  services: ServiceAffectation[]
}

export interface ServiceAffectation {
  id: number
  nom: string
  utilisateurs: Option[]
  activites: ActiviteAffectation[]
}

export interface ActiviteAffectation {
  id: number
  code: string
  designation: string
  idResponsable: number | null
  responsable: string | null
  idSuppleant: number | null
  suppleant: string | null
  idsParticipants: number[]
  confirmee: boolean
  dateConfirmation: string | null
  peutAffecterInitial: boolean
  peutGererAffectation: boolean
  peutAffecterSousActivites: boolean
  peutModifierResponsables: boolean
  sousActivites: SousActiviteAffectation[]
}

export interface SousActiviteAffectation {
  id: number
  code: string
  designation: string
  idsParticipants: number[]
}

export interface ConfirmerAffectation {
  idResponsable: number | null
  idSuppleant: number | null
  idsParticipants: number[]
}

export interface AffecterSousActivites {
  sousActivites: {
    id: number
    idsParticipants: number[]
  }[]
}

export interface AjouterParticipants {
  idsParticipants: number[]
}

export interface ModifierResponsables {
  idResponsable: number | null
  idSuppleant: number | null
}
