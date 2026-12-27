export type TypeSignalement = 'INCIDENT' | 'RISQUE' | 'AUTRE'

export interface ActiviteSignalement {
  id: number
  code: string
  designation: string
}

export interface CodeSignalement {
  code: string
}

export interface ListeActivitesSignalement {
  activites: ActiviteSignalement[]
}

export interface SignalementExistant {
  id: number
  code: string
  type: string
  designation: string
}

export interface ListeSignalementsExistants {
  signalements: SignalementExistant[]
}

export interface ListeSignalements {
  signalements: SignalementExistant[]
  page: number
  pages: number
  total: number
}

export interface SignalementDetail {
  id: number
  code: string
  type: string
  designation: string
  activites: ActiviteSignalementLiee[]
}

export interface ActiviteSignalementLiee extends ActiviteSignalement {
  dateSignalement: string
  description: string | null
  nomDeclarant: string
  prenomDeclarant: string
}

export interface Signalement {
  id: number
  code: string
  type: string
  designation: string
  dateSignalement: string
  description: string | null
  idActivite: number
  codeActivite: string
  designationActivite: string
}

export interface DeclarerSignalement {
  type: TypeSignalement
  designation: string
  description?: string
  idActivite: number
}
