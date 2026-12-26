import type { Priorite } from './activite'

export type Decision = 'VALIDEE' | 'REJETEE' | 'RETOUR_MODIFICATION'

export const LIBELLES_DECISION: Record<Decision | 'EN_ATTENTE_VALIDATION', string> = {
  EN_ATTENTE_VALIDATION: 'En attente',
  VALIDEE: 'Validée',
  REJETEE: 'Rejetée',
  RETOUR_MODIFICATION: 'Retournée pour modification',
}

/** Position dans le circuit ; `actuelle` est nulle tant que l'activité n'est pas soumise. */
export interface EtapesCircuit {
  precedente: string | null
  actuelle: string | null
  suivante: string | null
}

/** Demande sur laquelle l'utilisateur connecté peut se prononcer. */
export interface Demande {
  idValidation: number
  /** Faux si l'activité a été retournée par l'étape suivante. */
  peutValider: boolean
  peutRejeter: boolean
  peutRetourner: boolean
}

export interface ActiviteAValider {
  id: number
  code: string
  reference: string | null
  designation: string
  type: string | null
  service: string
  priorite: Priorite | null
  demandeur: string
  dateDemande: string
  retournee: boolean
  /** Motif du retour. */
  commentaire: string | null
  etapes: EtapesCircuit
  demande: Demande
}

export interface ActiviteRejetee {
  id: number
  code: string
  reference: string | null
  designation: string
  type: string | null
  service: string
  idPriorite: number | null
  codePriorite: string | null
  priorite: string | null
  etape: string
  prenomDecideur: string
  nomDecideur: string
  dateRejet: string
  motif: string
}

export interface Validation {
  id: number
  etape: string
  decision: Decision | 'EN_ATTENTE_VALIDATION'
  demandeur: string
  dateDemande: string
  decideur: string | null
  dateDecision: string | null
  commentaire: string | null
}

export interface NotificationRecue {
  id: number
  titre: string
  message: string
  dateCreation: string
  lue: boolean
  idActivite: number | null
}

export interface Notifications {
  notifications: NotificationRecue[]
  nonLues: number
  /** L'utilisateur décide d'au moins une étape. */
  decideur: boolean
  aValider: number
}
