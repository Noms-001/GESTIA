import type { SignalementExistant } from '@/types/signalement'
import type { Option } from '@/types/utilisateur'
import type { MettreAJourAvancement } from '@/types/suivi'

export interface CreationPlanAction {
  designation: string
  dateDebutPrevue: string
  dateFinPrevue: string
  idsOrigines: number[]
}

export interface PlanActionCree {
  id: number
  code: string
  designation: string
  dateDebutPrevue: string
  dateFinPrevue: string
  idsOrigines: number[]
}

export interface PlanActionOption {
  id: number
  code: string
  designation: string
  dateDebutPrevue: string
  dateFinPrevue: string
}

export interface ListePlansAction {
  plansAction: PlanActionOption[]
  page: number
  pages: number
  total: number
  totalGeneral: number
  statuts: { code: string; libelle: string; nombre: number }[]
}

export interface PlanActionDetail extends PlanActionOption {
  origines: SignalementExistant[]
  suivi: PlanActionSuiviItem
  historique: PlanActionHistorique[]
}

export interface PlanActionAffectations {
  utilisateurs: Option[]
  affectations: {
    codeRole: 'RESPONSABLE' | 'SUPPLEANT' | 'PARTICIPANT'
    idUtilisateur: number
    nomComplet: string
  }[]
  peutGerer: boolean
}

export interface EnregistrerPlanActionAffectations {
  idResponsable: number | null
  idSuppleant: number | null
  idsParticipants: number[]
}

export interface PlanActionSuiviItem extends PlanActionOption {
  codeStatut: string
  statut: string
  valeurPourcentage: number
  commentaire: string | null
  dateChangement: string | null
  modifiePar: string | null
}

export interface PlanActionHistorique {
  dateChangement: string
  codeStatut: string
  statut: string
  valeurPourcentage: number | null
  commentaire: string | null
  modifiePar: string
}

export interface ListeSuiviPlansAction {
  plansAction: PlanActionSuiviItem[]
}

export type MiseAJourAvancementPlanAction = MettreAJourAvancement
