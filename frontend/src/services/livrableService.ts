import type { LivrableBrouillon, SousActiviteDetail } from '@/types/livrable'
import { requete, requeteBlob } from './http'

export const livrableService = {
  consulter: (idActivite: number, idSousActivite: number) =>
    requete<SousActiviteDetail>(
      'pro',
      `/activites/${idActivite}/sous-activites/${idSousActivite}`,
    ),

  ajouter: (
    idActivite: number,
    idSousActivite: number,
    livrables: LivrableBrouillon[],
    finaliser: boolean,
  ) => {
    const fichiers: File[] = []
    const requeteMultipart = new FormData()
    const donnees = {
      finaliser,
      livrables: livrables.map((livrable) => ({
        designation: livrable.designation,
        description: livrable.description,
        indicesFichiers: livrable.fichiers.map((fichier) => {
          fichiers.push(fichier)
          return fichiers.length - 1
        }),
      })),
    }

    requeteMultipart.append(
      'requete',
      new Blob([JSON.stringify(donnees)], { type: 'application/json' }),
    )
    fichiers.forEach((fichier) => requeteMultipart.append('fichiers', fichier))
    return requete<SousActiviteDetail>(
      'pro',
      `/activites/${idActivite}/sous-activites/${idSousActivite}/livrables`,
      { method: 'POST', corps: requeteMultipart },
    )
  },

  telecharger: (idActivite: number, idSousActivite: number, idFichier: number) =>
    requeteBlob(
      'pro',
      `/activites/${idActivite}/sous-activites/${idSousActivite}/livrables/fichiers/${idFichier}`,
    ),
}
