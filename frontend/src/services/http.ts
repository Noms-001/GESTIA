import type { Espace } from '@/types/auth'

const MESSAGE_INDISPONIBLE = 'Le service est momentanément indisponible. Réessayez plus tard.'

export class ErreurApi extends Error {
  readonly statut: number

  constructor(statut: number, message: string) {
    super(message)
    this.name = 'ErreurApi'
    this.statut = statut
  }
}

export function messageErreur(erreur: unknown) {
  return erreur instanceof ErreurApi
    ? erreur.message
    : 'Une erreur inattendue est survenue. Réessayez.'
}

interface OptionsRequete {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  corps?: unknown
}

// Un JWT par espace, gardé en mémoire : il n'est jamais écrit dans le stockage du navigateur.
const jetons: Partial<Record<Espace, string>> = {}
const renouvellements: Partial<Record<Espace, () => Promise<boolean>>> = {}

export function definirJeton(espace: Espace, jeton: string | undefined) {
  jetons[espace] = jeton
}

/** Fonction appelée quand le JWT est refusé ; elle retourne true si un nouveau JWT est disponible. */
export function definirRenouvellement(espace: Espace, fonction: () => Promise<boolean>) {
  renouvellements[espace] = fonction
}

async function envoyer(espace: Espace, chemin: string, { method = 'GET', corps }: OptionsRequete) {
  const headers = new Headers()
  const multipart = corps instanceof FormData
  if (corps !== undefined && !multipart) headers.set('Content-Type', 'application/json')
  const jeton = jetons[espace]
  if (jeton) headers.set('Authorization', `Bearer ${jeton}`)

  try {
    return await fetch(`/api/${espace}${chemin}`, {
      method,
      headers,
      body: corps === undefined ? undefined : multipart ? corps : JSON.stringify(corps),
    })
  } catch {
    throw new ErreurApi(0, MESSAGE_INDISPONIBLE)
  }
}

async function lireMessageErreur(reponse: Response) {
  const messageParDefaut =
    reponse.status >= 500 ? MESSAGE_INDISPONIBLE : 'La requête a échoué. Réessayez.'
  try {
    // Seules les erreurs prévues par le backend portent un code ; leur message est affichable.
    const erreur = (await reponse.json()) as { code?: string; message?: string }
    return erreur.code && erreur.message ? erreur.message : messageParDefaut
  } catch {
    return messageParDefaut
  }
}

export async function requete<T>(
  espace: Espace,
  chemin: string,
  options: OptionsRequete = {},
): Promise<T> {
  let reponse = await envoyer(espace, chemin, options)

  // JWT expiré : un seul renouvellement, puis la requête est rejouée.
  if (
    reponse.status === 401 &&
    !chemin.startsWith('/auth/') &&
    (await renouvellements[espace]?.())
  ) {
    reponse = await envoyer(espace, chemin, options)
  }

  if (!reponse.ok) throw new ErreurApi(reponse.status, await lireMessageErreur(reponse))
  if (reponse.status === 204) return undefined as T
  return (await reponse.json()) as T
}

export async function requeteBlob(espace: Espace, chemin: string): Promise<Blob> {
  let reponse = await envoyer(espace, chemin, {})

  if (
    reponse.status === 401 &&
    !chemin.startsWith('/auth/') &&
    (await renouvellements[espace]?.())
  ) {
    reponse = await envoyer(espace, chemin, {})
  }

  if (!reponse.ok) throw new ErreurApi(reponse.status, await lireMessageErreur(reponse))
  return reponse.blob()
}
