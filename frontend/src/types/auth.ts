export interface Identifiants {
  matricule: string
  motDePasse: string
}

export interface UtilisateurConnecte {
  id: number
  matricule: string
  nom: string
  prenom: string
  email: string
}

export interface ConnexionReponse {
  jeton: string
  utilisateur: UtilisateurConnecte
}
