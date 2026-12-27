import type { Activite, EnregistrementActivite, Resultat, SousActivite } from '@/types/activite'

/** Date ISO (2026-06-01) affichée au format 01/06/2026. */
export function formaterDate(date: string | null) {
  return date ? date.slice(0, 10).split('-').reverse().join('/') : '–'
}

/** Date et heure ISO affichées au format 01/06/2026 14:30. */
export function formaterDateHeure(date: string) {
  return `${formaterDate(date)} ${date.slice(11, 16)}`
}

/** Date de début la plus proche et date de fin la plus tardive. */
export function periode(sousActivites: SousActivite[]) {
  const debuts = sousActivites.map((s) => s.dateDebutPrevue).filter(Boolean)
  const fins = sousActivites.map((s) => s.dateFinPrevue).filter(Boolean)
  return { debut: debuts.sort()[0] ?? null, fin: fins.sort().at(-1) ?? null }
}

/** Une ligne ajoutée puis laissée sans désignation ni date de fin n'est pas enregistrée. */
export function sousActivitesRemplies(lignes: SousActivite[]) {
  return lignes.filter((l) => l.id !== null || l.designation.trim() || l.dateFinPrevue)
}

export function resultatsRemplis(resultats: Resultat[]) {
  return resultats.filter((r) => r.id !== null || r.designation.trim())
}

/** Message de la première erreur, ou null si toutes les lignes sont complètes. */
export function erreurSousActivites(lignes: SousActivite[]) {
  for (const ligne of sousActivitesRemplies(lignes)) {
    if (!ligne.designation.trim() || !ligne.dateDebutPrevue || !ligne.dateFinPrevue) {
      return 'Renseignez la désignation et les deux dates de chaque sous-activité.'
    }
    if (ligne.dateFinPrevue < ligne.dateDebutPrevue) {
      return 'La date de fin d’une sous-activité ne peut pas précéder sa date de début.'
    }
  }
  return null
}

export function erreurResultats(resultats: Resultat[]) {
  return resultatsRemplis(resultats).some((r) => !r.designation.trim())
    ? 'Renseignez chaque résultat intermédiaire ou supprimez-le.'
    : null
}

/** Contenu à renvoyer au serveur pour une activité déjà enregistrée. */
export function versEnregistrement(activite: Activite): EnregistrementActivite {
  return {
    pta: activite.pta,
    annee: activite.annee,
    idService: activite.service.id,
    idObjectif: activite.objectif?.id ?? null,
    designation: activite.designation,
    idType: activite.type?.id ?? null,
    idSite: activite.site?.id ?? null,
    idPriorite: activite.priorite?.id ?? null,
    sousActivites: activite.sousActivites.map(
      ({ id, designation, dateDebutPrevue, dateFinPrevue }) => ({
        id,
        designation,
        dateDebutPrevue,
        dateFinPrevue,
      }),
    ),
    resultats: activite.resultats,
    idsIndicateurs: activite.indicateurs.map((i) => i.id),
  }
}
