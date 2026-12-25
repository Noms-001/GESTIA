const MESSAGE_INDISPONIBLE = 'Le service est momentanément indisponible. Réessayez plus tard.'

export class ErreurApi extends Error {
  readonly statut: number

  constructor(statut: number, message: string) {
    super(message)
    this.name = 'ErreurApi'
    this.statut = statut
  }
}

interface OptionsRequete {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  corps?: unknown
}

// Le JWT reste en mémoire : il n'est jamais écrit dans le stockage du navigateur.
let jeton: string | null = null
let renouvelerSession: (() => Promise<boolean>) | null = null

export function definirJeton(nouveauJeton: string | null) {
  jeton = nouveauJeton
}

/** Fonction appelée quand le JWT est refusé ; elle retourne true si un nouveau JWT est disponible. */
export function definirRenouvellement(fonction: () => Promise<boolean>) {
  renouvelerSession = fonction
}

async function envoyer(chemin: string, { method = 'GET', corps }: OptionsRequete) {
  const headers = new Headers()
  if (corps !== undefined) headers.set('Content-Type', 'application/json')
  if (jeton) headers.set('Authorization', `Bearer ${jeton}`)

  try {
    return await fetch(`/api${chemin}`, {
      method,
      headers,
      body: corps === undefined ? undefined : JSON.stringify(corps),
    })
  } catch {
    throw new ErreurApi(0, MESSAGE_INDISPONIBLE)
  }
}

async function lireMessageErreur(reponse: Response) {
  if (reponse.status >= 500) return MESSAGE_INDISPONIBLE
  try {
    const erreur = (await reponse.json()) as { message?: string }
    return erreur.message || 'La requête a échoué.'
  } catch {
    return 'La requête a échoué.'
  }
}

export async function requete<T>(chemin: string, options: OptionsRequete = {}): Promise<T> {
  let reponse = await envoyer(chemin, options)

  // JWT expiré : un seul renouvellement, puis la requête est rejouée.
  if (reponse.status === 401 && !chemin.startsWith('/auth/') && (await renouvelerSession?.())) {
    reponse = await envoyer(chemin, options)
  }

  if (!reponse.ok) throw new ErreurApi(reponse.status, await lireMessageErreur(reponse))
  if (reponse.status === 204) return undefined as T
  return (await reponse.json()) as T
}
