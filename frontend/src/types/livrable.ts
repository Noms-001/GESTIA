export interface SousActiviteDetail {
  idActivite: number
  codeActivite: string
  designationActivite: string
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
  participants: string[]
  peutAjouterLivrables: boolean
  livrablesFinalises: boolean
  livrables: LivrableDetail[]
}

export interface LivrableDetail {
  id: number
  designation: string
  description: string | null
  fichiers: FichierLivrable[]
}

export interface FichierLivrable {
  id: number
  nomOriginal: string
  version: number
  extension: string | null
  typeMime: string | null
  taille: number
  dateDepot: string
  deposePar: string
}

export interface LivrableBrouillon {
  designation: string
  description: string
  fichiers: File[]
}
