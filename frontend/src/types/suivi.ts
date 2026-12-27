export interface SuiviResponse {
  activites: ActiviteSuivi[]
}

export interface ActiviteSuivi {
  id: number
  code: string
  designation: string
  codeStatut: string
  statut: string
  priorite: string | null
  dateDebutPrevue: string | null
  sousActivitesTerminees: number
  nombreSousActivites: number
  sousActivites: SousActiviteSuivi[]
}

export interface SousActiviteSuivi {
  id: number
  code: string
  designation: string
  dateDebutPrevue: string | null
  dateFinPrevue: string | null
  dateDebutReelle: string | null
  dateFinReelle: string | null
  valeurPourcentage: number
  codeStatut: string
  statut: string
  commentaire: string | null
  dateChangement: string | null
  modifiePar: string | null
}

export interface MettreAJourAvancement {
  valeurPourcentage: number
  commentaire: string
}
