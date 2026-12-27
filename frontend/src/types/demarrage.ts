export interface Demarrages {
  activites: ActiviteDemarrage[]
}

export interface ActiviteDemarrage {
  id: number
  code: string
  designation: string
  codeStatut: string
  statut: string
  dateDebutReelle: string | null
  responsable: string | null
  suppleant: string | null
  participants: string[]
  peutGerer: boolean
  peutDemarrer: boolean
  raisonDemarrage: string | null
  sousActivites: SousActiviteDemarrage[]
}

export interface SousActiviteDemarrage {
  id: number
  code: string
  designation: string
  dateDebutPrevue: string | null
  dateDebutReelle: string | null
  participants: string[]
  peutDemarrer: boolean
}
