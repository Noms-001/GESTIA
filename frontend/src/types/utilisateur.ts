export interface Utilisateur {
  id: number
  matricule: string
  nom: string
  prenom: string
  email: string
  telephone: string | null
  actif: boolean
  poste: string
  departement: string | null
  service: string | null
}

export interface CreationUtilisateur {
  matricule: string
  nom: string
  prenom: string
  email: string
  telephone: string
  idPoste: number | null
  idDepartement: number | null
  idService: number | null
}

export interface Option {
  id: number
  nom: string
}

export interface Referentiels {
  postes: Option[]
  departements: Option[]
  services: (Option & { idDepartement: number })[]
}
