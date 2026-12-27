/** Une date, un mois et un trimestre s'écrivent 2026-06-01, 2026-06 et 2026-T2. */
export type TypePeriode = 'date' | 'mois' | 'trimestre' | 'dates' | 'plage-mois'

const deuxChiffres = (nombre: number) => String(nombre).padStart(2, '0')

/** Valeur proposée quand on choisit un type de période : celle du jour. */
export function periodeDuJour(type: string, jour = new Date()) {
  const annee = jour.getFullYear()
  const mois = `${annee}-${deuxChiffres(jour.getMonth() + 1)}`
  switch (type) {
    case 'date':
      return { debut: `${mois}-${deuxChiffres(jour.getDate())}`, fin: '' }
    case 'mois':
      return { debut: mois, fin: '' }
    case 'trimestre':
      return { debut: `${annee}-T${Math.floor(jour.getMonth() / 3) + 1}`, fin: '' }
    case 'plage-mois':
      return { debut: mois, fin: mois }
    default:
      return { debut: '', fin: '' }
  }
}

/** Une année en cours de frappe (0002, 0020…) n'est pas encore une date. */
const dateComplete = (date: string) => (date >= '1900' ? date : '')

const premierJour = (mois: string) => (mois ? `${mois}-01` : '')

function dernierJour(mois: string) {
  if (!mois) return ''
  const [annee, numero] = mois.split('-').map(Number)
  return `${mois}-${new Date(annee!, numero!, 0).getDate()}`
}

/** Premier et dernier jour de la période ; une borne vide laisse ce côté ouvert. */
export function bornes(type: string, debut: string, fin: string) {
  switch (type) {
    case 'date':
      return { du: dateComplete(debut), au: dateComplete(debut) }
    case 'dates':
      return { du: dateComplete(debut), au: dateComplete(fin) }
    case 'mois':
      return { du: premierJour(debut), au: dernierJour(debut) }
    case 'plage-mois':
      return { du: premierJour(debut), au: dernierJour(fin) }
    case 'trimestre': {
      const [annee, trimestre] = debut.split('-T')
      const dernierMois = Number(trimestre) * 3
      return {
        du: premierJour(`${annee}-${deuxChiffres(dernierMois - 2)}`),
        au: dernierJour(`${annee}-${deuxChiffres(dernierMois)}`),
      }
    }
    default:
      return { du: '', au: '' }
  }
}
