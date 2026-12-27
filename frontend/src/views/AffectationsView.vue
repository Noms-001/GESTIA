<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { affectationService } from '@/services/affectationService'
import { messageErreur } from '@/services/http'
import type {
  ActiviteAffectation,
  AjouterParticipants,
  AffecterSousActivites,
  ConfirmerAffectation,
  ModifierResponsables,
} from '@/types/affectation'
import type { ServiceAffectation } from '@/types/affectation'

type EditionResponsables = {
  activite: ActiviteAffectation
  service: ServiceAffectation
  idResponsable: number | null
  idSuppleant: number | null
}

type ContexteModal = {
  activite: ActiviteAffectation
  service: ServiceAffectation
}

const ACTIVITES_PAR_PAGE = 5
const SOUS_ACTIVITES_PAR_PAGE = 5

const services = ref<ServiceAffectation[]>([])
const chargement = ref(true)
const enregistrementParticipants = ref(false)
const enregistrementSousActivites = ref(false)
const onglet = ref<'a-affecter' | 'affectees'>('a-affecter')
const recherche = ref('')
const serviceFiltre = ref<number | null>(null)
const reponseCompatible = ref(true)
const erreur = ref('')
const succes = ref('')
const aConfirmer = ref<ActiviteAffectation | null>(null)
const aModifierResponsables = ref<EditionResponsables | null>(null)
const participantsAAjouter = ref<Record<number, number[]>>({})

// ── État des modales ─────────────────────────────────────────────
const modalSousActivites = ref<ContexteModal | null>(null)
const modalAjouterParticipants = ref<ContexteModal | null>(null)
const erreurModal = ref('')

// ── Pagination ───────────────────────────────────────────────────
const pageParService = ref<Record<number, number>>({})
const pageSousActivites = ref<Record<number, number>>({})

async function charger() {
  chargement.value = true
  erreur.value = ''
  services.value = []
  participantsAAjouter.value = {}
  try {
    const reponse = await affectationService.lister()
    const resultats = reponse?.services
    if (!Array.isArray(resultats)) {
      reponseCompatible.value = false
      erreur.value =
        "Le serveur n'a pas renvoyé la liste des activités. Réessayez ou contactez l'administrateur."
      return
    }

    reponseCompatible.value = true
    services.value = resultats.map((service) => ({
      ...service,
      utilisateurs: Array.isArray(service.utilisateurs) ? service.utilisateurs : [],
      activites: Array.isArray(service.activites)
        ? service.activites.map((activite) => ({
            ...activite,
            idsParticipants: Array.isArray(activite.idsParticipants)
              ? activite.idsParticipants
              : [],
            peutAffecterInitial:
              activite.peutAffecterInitial ??
              (!activite.confirmee && !activite.peutAffecterSousActivites),
            peutGererAffectation:
              activite.peutGererAffectation ?? Boolean(activite.peutAffecterSousActivites),
            peutAffecterSousActivites: activite.peutAffecterSousActivites ?? false,
            peutModifierResponsables: activite.peutModifierResponsables ?? false,
            sousActivites: Array.isArray(activite.sousActivites)
              ? activite.sousActivites.map((sousActivite) => ({
                  ...sousActivite,
                  idsParticipants: Array.isArray(sousActivite.idsParticipants)
                    ? sousActivite.idsParticipants
                    : [],
                }))
              : [],
          }))
        : [],
    }))
    participantsAAjouter.value = Object.fromEntries(
      services.value.flatMap((service) =>
        service.activites.map((activite) => [activite.id, [] as number[]]),
      ),
    )
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

// ── Filtrage ─────────────────────────────────────────────────────
function correspondRecherche(activite: ActiviteAffectation, service: ServiceAffectation) {
  const texte = [
    activite.code,
    activite.designation,
    activite.responsable ?? '',
    activite.suppleant ?? '',
    ...nomsParticipants(activite.idsParticipants, service),
  ]
    .join(' ')
    .toLocaleLowerCase('fr')
  return texte.includes(recherche.value.trim().toLocaleLowerCase('fr'))
}

function visibleDansOnglet(activite: ActiviteAffectation) {
  return onglet.value === 'a-affecter'
    ? activite.idResponsable === null &&
        (activite.peutAffecterInitial || activite.peutModifierResponsables)
    : activite.idResponsable !== null &&
        (activite.peutGererAffectation || activite.peutModifierResponsables)
}

const servicesAffiches = computed(() =>
  services.value
    .filter((service) => serviceFiltre.value === null || service.id === serviceFiltre.value)
    .map((service) => ({
      ...service,
      activites: service.activites.filter(
        (activite) => visibleDansOnglet(activite) && correspondRecherche(activite, service),
      ),
    }))
    .filter((service) => service.activites.length),
)

function compterActivites(predicate: (activite: ActiviteAffectation) => boolean) {
  return services.value
    .filter((service) => serviceFiltre.value === null || service.id === serviceFiltre.value)
    .reduce(
      (total, service) =>
        total +
        service.activites.filter(
          (activite) => predicate(activite) && correspondRecherche(activite, service),
        ).length,
      0,
    )
}

const nombreActivitesNonAffectees = computed(() =>
  compterActivites(
    (activite) =>
      activite.idResponsable === null &&
      (activite.peutAffecterInitial || activite.peutModifierResponsables),
  ),
)

const nombreActivitesAffectees = computed(() =>
  compterActivites(
    (activite) =>
      activite.idResponsable !== null &&
      (activite.peutGererAffectation || activite.peutModifierResponsables),
  ),
)

watch([nombreActivitesNonAffectees, nombreActivitesAffectees], ([nonAffectees, affectees]) => {
  if (onglet.value === 'a-affecter' && nonAffectees === 0 && affectees > 0) {
    onglet.value = 'affectees'
  } else if (onglet.value === 'affectees' && affectees === 0 && nonAffectees > 0) {
    onglet.value = 'a-affecter'
  }
})

onMounted(charger)

// ── Pagination : activités ───────────────────────────────────────
function pageCouranteService(service: ServiceAffectation) {
  const maxPage = totalPagesActivites(service)
  return Math.min(pageParService.value[service.id] ?? 1, maxPage)
}

function totalPagesActivites(service: ServiceAffectation) {
  return Math.max(1, Math.ceil(service.activites.length / ACTIVITES_PAR_PAGE))
}

function activitesDeLaPage(service: ServiceAffectation) {
  const page = pageCouranteService(service)
  const debut = (page - 1) * ACTIVITES_PAR_PAGE
  return service.activites.slice(debut, debut + ACTIVITES_PAR_PAGE)
}

function changerPageService(serviceId: number, page: number) {
  pageParService.value[serviceId] = page
}

// ── Pagination : sous-activités ──────────────────────────────────
function pageCouranteSousActivites(activite: ActiviteAffectation) {
  const maxPage = totalPagesSousActivites(activite)
  return Math.min(pageSousActivites.value[activite.id] ?? 1, maxPage)
}

function totalPagesSousActivites(activite: ActiviteAffectation) {
  return Math.max(1, Math.ceil(activite.sousActivites.length / SOUS_ACTIVITES_PAR_PAGE))
}

function sousActivitesDeLaPage(activite: ActiviteAffectation) {
  const page = pageCouranteSousActivites(activite)
  const debut = (page - 1) * SOUS_ACTIVITES_PAR_PAGE
  return activite.sousActivites.slice(debut, debut + SOUS_ACTIVITES_PAR_PAGE)
}

function changerPageSousActivites(activiteId: number, page: number) {
  pageSousActivites.value[activiteId] = page
}

watch([recherche, serviceFiltre, onglet], () => {
  pageParService.value = {}
})

// ── Helpers équipe ───────────────────────────────────────────────
function requeteAffectation(activite: ActiviteAffectation): ConfirmerAffectation {
  return {
    idResponsable: activite.idResponsable,
    idSuppleant: activite.idSuppleant,
    idsParticipants: activite.idsParticipants.filter(
      (id) => id !== activite.idResponsable && id !== activite.idSuppleant,
    ),
  }
}

function participantsInitialisables(activite: ActiviteAffectation, service: ServiceAffectation) {
  return service.utilisateurs.filter(
    (personne) => personne.id !== activite.idResponsable && personne.id !== activite.idSuppleant,
  )
}

function participantsDisponibles(activite: ActiviteAffectation, service: ServiceAffectation) {
  return service.utilisateurs.filter((personne) => activite.idsParticipants.includes(personne.id))
}

function participantsAjoutables(activite: ActiviteAffectation, service: ServiceAffectation) {
  return service.utilisateurs.filter(
    (personne) =>
      !activite.idsParticipants.includes(personne.id) &&
      personne.id !== activite.idResponsable &&
      personne.id !== activite.idSuppleant,
  )
}

function nomsParticipants(ids: number[], service: ServiceAffectation) {
  const noms = new Map(service.utilisateurs.map((personne) => [personne.id, personne.nom]))
  return ids.map((id) => noms.get(id) ?? `Utilisateur ${id}`)
}

// ── Actions ──────────────────────────────────────────────────────
async function confirmer() {
  const activite = aConfirmer.value
  if (!activite) return

  await affectationService.confirmer(activite.id, requeteAffectation(activite))
  succes.value = `L'équipe de l'activité ${activite.code} est affectée. Le responsable et son suppléant peuvent gérer les participants et les répartir sur les sous-activités.`
  aConfirmer.value = null
  await charger()
}

function ouvrirModificationResponsables(
  activite: ActiviteAffectation,
  service: ServiceAffectation,
) {
  aModifierResponsables.value = {
    activite,
    service,
    idResponsable: activite.idResponsable,
    idSuppleant: activite.idSuppleant,
  }
}

function personnesAdmissiblesPourRole(
  service: ServiceAffectation,
  idAutreRole: number | null,
  activite: ActiviteAffectation,
) {
  return service.utilisateurs.filter(
    (personne) => personne.id !== idAutreRole && !activite.idsParticipants.includes(personne.id),
  )
}

async function modifierResponsables() {
  const edition = aModifierResponsables.value
  if (!edition) return

  const requete: ModifierResponsables = {
    idResponsable: edition.idResponsable,
    idSuppleant: edition.idSuppleant,
  }
  await affectationService.modifierResponsables(edition.activite.id, requete)
  succes.value = `Les responsabilités de l'activité ${edition.activite.code} ont été modifiées.`
  aModifierResponsables.value = null
  await charger()
}

async function ajouterParticipants(activite: ActiviteAffectation): Promise<boolean> {
  const idsParticipants = participantsAAjouter.value[activite.id] ?? []
  if (!idsParticipants.length) return false

  enregistrementParticipants.value = true
  erreur.value = ''
  try {
    const requete: AjouterParticipants = { idsParticipants }
    await affectationService.ajouterParticipants(activite.id, requete)
    succes.value = `Les participants ont été ajoutés à l'activité ${activite.code}.`
    await charger()
    return true
  } catch (e) {
    erreur.value = messageErreur(e)
    return false
  } finally {
    enregistrementParticipants.value = false
  }
}

async function enregistrerSousActivites(activite: ActiviteAffectation) {
  enregistrementSousActivites.value = true
  erreur.value = ''
  const requete: AffecterSousActivites = {
    sousActivites: activite.sousActivites.map((sousActivite) => ({
      id: sousActivite.id,
      idsParticipants: sousActivite.idsParticipants,
    })),
  }
  try {
    await affectationService.affecterSousActivites(activite.id, requete)
    succes.value = `Les participants aux sous-activités de ${activite.code} ont été enregistrés.`
    await charger()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    enregistrementSousActivites.value = false
  }
}

// ── Modales : ouverture / fermeture ──────────────────────────────
function ouvrirModalSousActivites(activite: ActiviteAffectation, service: ServiceAffectation) {
  pageSousActivites.value[activite.id] = 1
  modalSousActivites.value = { activite, service }
}

async function fermerModalSousActivites() {
  modalSousActivites.value = null
}

function ouvrirModalAjouterParticipants(
  activite: ActiviteAffectation,
  service: ServiceAffectation,
) {
  erreurModal.value = ''
  participantsAAjouter.value[activite.id] = []
  modalAjouterParticipants.value = { activite, service }
}

async function fermerModalAjouterParticipants() {
  erreurModal.value = ''
  modalAjouterParticipants.value = null
}

async function validerAjoutParticipants() {
  const ctx = modalAjouterParticipants.value
  if (!ctx) return
  const ids = participantsAAjouter.value[ctx.activite.id] ?? []
  if (!ids.length) {
    erreurModal.value = 'Sélectionnez au moins un participant à ajouter.'
    return
  }
  erreurModal.value = ''
  const ok = await ajouterParticipants(ctx.activite)
  if (ok) modalAjouterParticipants.value = null
}
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Affectation des activités validées</h1>
    <p>
      Le décideur affecte l'équipe initiale et peut modifier le responsable ou le suppléant. Le
      responsable et son suppléant peuvent ajouter des participants et les répartir sur les
      sous-activités.
    </p>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>
    <p v-if="chargement">Chargement…</p>

    <template v-else-if="services.some((service) => service.activites.length)">
      <div class="filtres">
        <div class="onglets" aria-label="Filtrer par responsable">
          <button
            v-if="nombreActivitesNonAffectees > 0"
            type="button"
            :aria-pressed="onglet === 'a-affecter'"
            :class="{ actif: onglet === 'a-affecter' }"
            @click="onglet = 'a-affecter'"
          >
            Responsable à affecter ({{ nombreActivitesNonAffectees }})
          </button>
          <button
            v-if="nombreActivitesAffectees > 0"
            type="button"
            :aria-pressed="onglet === 'affectees'"
            :class="{ actif: onglet === 'affectees' }"
            @click="onglet = 'affectees'"
          >
            Responsable déjà affecté ({{ nombreActivitesAffectees }})
          </button>
        </div>
        <div class="filtres-champs">
          <div class="champ">
            <label for="recherche-affectation">Rechercher</label>
            <input
              id="recherche-affectation"
              v-model="recherche"
              type="search"
              placeholder="Code, activité, responsable, participant…"
            />
          </div>
          <div v-if="services.length > 1" class="champ">
            <label for="service-affectation">Service</label>
            <select id="service-affectation" v-model="serviceFiltre">
              <option :value="null">Tous les services</option>
              <option v-for="service in services" :key="service.id" :value="service.id">
                {{ service.nom }}
              </option>
            </select>
          </div>
        </div>
      </div>

      <template v-if="servicesAffiches.length">
        <section
          v-for="service in servicesAffiches"
          :key="service.id"
          class="service"
          :aria-labelledby="`service-${service.id}`"
        >
          <h2 :id="`service-${service.id}`" tabindex="-1">{{ service.nom }}</h2>

          <article
            v-for="activite in activitesDeLaPage(service)"
            :key="activite.id"
            class="carte"
            :aria-labelledby="`activite-${activite.id}`"
            tabindex="0"
          >
            <div class="entete-activite">
              <h3 :id="`activite-${activite.id}`">
                {{ activite.code }} · {{ activite.designation }}
              </h3>
              <span v-if="activite.confirmee" class="etiquette">Équipe affectée</span>
            </div>

            <template v-if="activite.peutAffecterInitial">
              <fieldset>
                <legend class="masque">Équipe initiale de l'activité {{ activite.code }}</legend>
                <div class="affectation-principale">
                  <div class="champ">
                    <label :for="`responsable-${activite.id}`">
                      Responsable (facultatif si un suppléant est choisi)
                    </label>
                    <select :id="`responsable-${activite.id}`" v-model="activite.idResponsable">
                      <option :value="null">Aucun responsable</option>
                      <option
                        v-for="personne in service.utilisateurs"
                        :key="personne.id"
                        :value="personne.id"
                      >
                        {{ personne.nom }}
                      </option>
                    </select>
                  </div>
                  <div class="champ">
                    <label :for="`suppleant-${activite.id}`">
                      Suppléant de l'activité (facultatif)
                    </label>
                    <select :id="`suppleant-${activite.id}`" v-model="activite.idSuppleant">
                      <option :value="null">Aucun suppléant</option>
                      <option
                        v-for="personne in service.utilisateurs"
                        :key="personne.id"
                        :value="personne.id"
                      >
                        {{ personne.nom }}
                      </option>
                    </select>
                  </div>
                </div>
                <details class="participants">
                  <summary>
                    Participants de l'activité ({{ activite.idsParticipants.length }})
                  </summary>
                  <div class="liste-participants">
                    <label
                      v-for="personne in participantsInitialisables(activite, service)"
                      :key="personne.id"
                    >
                      <input
                        v-model="activite.idsParticipants"
                        type="checkbox"
                        :value="personne.id"
                      />
                      {{ personne.nom }}
                    </label>
                  </div>
                </details>
              </fieldset>
              <p v-if="activite.sousActivites.length">
                Après cette affectation, le responsable et son suppléant pourront ajouter des
                participants. Le responsable ou son suppléant pourra les répartir sur les
                sous-activités.
              </p>
              <div class="actions">
                <button
                  type="button"
                  class="valider"
                  :disabled="
                    !reponseCompatible ||
                    (activite.idResponsable === null && activite.idSuppleant === null) ||
                    activite.idResponsable === activite.idSuppleant
                  "
                  @click="aConfirmer = activite"
                >
                  Confirmer l'équipe initiale
                </button>
              </div>
            </template>

            <template
              v-else-if="
                activite.confirmee &&
                (activite.peutGererAffectation || activite.peutModifierResponsables)
              "
            >
              <p class="confirmation">
                Activité affectée
                <template v-if="activite.dateConfirmation">
                  · {{ new Date(activite.dateConfirmation).toLocaleString('fr-FR') }}
                </template>
              </p>
              <dl class="resume-equipe">
                <div>
                  <dt>Responsable</dt>
                  <dd>{{ activite.responsable ?? 'Non affecté' }}</dd>
                </div>
                <div>
                  <dt>Suppléant</dt>
                  <dd>{{ activite.suppleant ?? 'Non affecté' }}</dd>
                </div>
                <div>
                  <dt>Participants</dt>
                  <dd>
                    {{ nomsParticipants(activite.idsParticipants, service).join(', ') || 'Aucun' }}
                  </dd>
                </div>
                <div>
                  <dt>Sous-activités affectées</dt>
                  <dd>
                    {{
                      activite.sousActivites.filter(
                        (sousActivite) => sousActivite.idsParticipants.length,
                      ).length
                    }}
                    / {{ activite.sousActivites.length }}
                  </dd>
                </div>
              </dl>

              <div class="actions">
                <button
                  v-if="activite.sousActivites.length"
                  type="button"
                  class="secondaire"
                  @click="ouvrirModalSousActivites(activite, service)"
                >
                  Détails des sous-activités
                </button>
                <button
                  v-if="activite.peutModifierResponsables"
                  type="button"
                  class="secondaire"
                  @click="ouvrirModificationResponsables(activite, service)"
                >
                  Modifier le responsable ou le suppléant
                </button>
                <button
                  v-if="activite.peutGererAffectation"
                  type="button"
                  class="secondaire"
                  @click="ouvrirModalAjouterParticipants(activite, service)"
                >
                  Ajouter des participants
                </button>
              </div>

              <p v-if="!activite.peutAffecterSousActivites && activite.sousActivites.length">
                Le responsable ou son suppléant peut répartir les participants sur les
                sous-activités.
              </p>
              <section
                v-if="activite.peutAffecterSousActivites && activite.sousActivites.length"
                class="sous-activites"
                :aria-label="`Affectation des sous-activités de ${activite.code}`"
              >
                <h4>Sous-activités</h4>
                <p>Répartissez les participants de l'activité entre ses sous-activités.</p>
                <article
                  v-for="sousActivite in sousActivitesDeLaPage(activite)"
                  :key="sousActivite.id"
                  class="sous-activite"
                >
                  <h5>{{ sousActivite.code }} · {{ sousActivite.designation }}</h5>
                  <div class="liste-participants">
                    <label
                      v-for="personne in participantsDisponibles(activite, service)"
                      :key="personne.id"
                    >
                      <input
                        v-model="sousActivite.idsParticipants"
                        type="checkbox"
                        :value="personne.id"
                      />
                      {{ personne.nom }}
                    </label>
                    <p v-if="!participantsDisponibles(activite, service).length">
                      Aucun participant de l'activité n'est disponible dans ce périmètre.
                    </p>
                  </div>
                </article>
                <nav
                  v-if="totalPagesSousActivites(activite) > 1"
                  class="pagination"
                  :aria-label="`Pagination des sous-activités de ${activite.code}`"
                >
                  <button
                    type="button"
                    class="secondaire"
                    :disabled="pageCouranteSousActivites(activite) <= 1"
                    @click="
                      changerPageSousActivites(activite.id, pageCouranteSousActivites(activite) - 1)
                    "
                  >
                    Précédent
                  </button>
                  <span>
                    Page {{ pageCouranteSousActivites(activite) }} /
                    {{ totalPagesSousActivites(activite) }}
                  </span>
                  <button
                    type="button"
                    class="secondaire"
                    :disabled="
                      pageCouranteSousActivites(activite) >= totalPagesSousActivites(activite)
                    "
                    @click="
                      changerPageSousActivites(activite.id, pageCouranteSousActivites(activite) + 1)
                    "
                  >
                    Suivant
                  </button>
                </nav>
                <div class="actions">
                  <button
                    type="button"
                    class="valider"
                    :disabled="!reponseCompatible || enregistrementSousActivites"
                    @click="enregistrerSousActivites(activite)"
                  >
                    {{
                      enregistrementSousActivites
                        ? 'Enregistrement…'
                        : 'Enregistrer les affectations des sous-activités'
                    }}
                  </button>
                </div>
              </section>
            </template>
          </article>

          <nav
            v-if="totalPagesActivites(service) > 1"
            class="pagination"
            :aria-label="`Pagination des activités du service ${service.nom}`"
          >
            <button
              type="button"
              class="secondaire"
              :disabled="pageCouranteService(service) <= 1"
              @click="changerPageService(service.id, pageCouranteService(service) - 1)"
            >
              Précédent
            </button>
            <span>Page {{ pageCouranteService(service) }} / {{ totalPagesActivites(service) }}</span>
            <button
              type="button"
              class="secondaire"
              :disabled="pageCouranteService(service) >= totalPagesActivites(service)"
              @click="changerPageService(service.id, pageCouranteService(service) + 1)"
            >
              Suivant
            </button>
          </nav>
        </section>
      </template>
      <p v-else>Aucune activité ne correspond à cet onglet ou à ces filtres.</p>
    </template>
    <p v-else-if="!erreur">Aucune activité validée à affecter dans votre périmètre.</p>

    <!-- ── Modale : confirmation d'affectation ─────────────────────── -->
    <DialogueAction
      v-if="aConfirmer"
      titre="Confirmer l'affectation"
      action="Confirmer"
      :enregistrer="confirmer"
      @fermer="aConfirmer = null"
    >
      <p>
        La confirmation verrouillera les affectations de l'activité principale
        <strong>{{ aConfirmer.code }}</strong>. Cette action est définitive.
      </p>
    </DialogueAction>

    <!-- ── Modale : modification des responsables ──────────────────── -->
    <DialogueAction
      v-if="aModifierResponsables"
      titre="Modifier le responsable et le suppléant"
      action="Confirmer les changements"
      :enregistrer="modifierResponsables"
      @fermer="aModifierResponsables = null"
    >
      <p>
        Confirmez le changement de responsable ou de suppléant pour l'activité
        <strong>{{ aModifierResponsables.activite.code }}</strong>.
      </p>
      <div class="affectation-principale">
        <div class="champ">
          <label :for="`modifier-responsable-${aModifierResponsables.activite.id}`">
            Responsable
          </label>
          <select
            :id="`modifier-responsable-${aModifierResponsables.activite.id}`"
            v-model="aModifierResponsables.idResponsable"
            :required="aModifierResponsables.idSuppleant === null"
          >
            <option :value="null">Aucun responsable</option>
            <option
              v-for="personne in personnesAdmissiblesPourRole(
                aModifierResponsables.service,
                aModifierResponsables.idSuppleant,
                aModifierResponsables.activite,
              )"
              :key="personne.id"
              :value="personne.id"
            >
              {{ personne.nom }}
            </option>
          </select>
        </div>
        <div class="champ">
          <label :for="`modifier-suppleant-${aModifierResponsables.activite.id}`">
            Suppléant
          </label>
          <select
            :id="`modifier-suppleant-${aModifierResponsables.activite.id}`"
            v-model="aModifierResponsables.idSuppleant"
            :required="aModifierResponsables.idResponsable === null"
          >
            <option :value="null">Aucun suppléant</option>
            <option
              v-for="personne in personnesAdmissiblesPourRole(
                aModifierResponsables.service,
                aModifierResponsables.idResponsable,
                aModifierResponsables.activite,
              )"
              :key="personne.id"
              :value="personne.id"
            >
              {{ personne.nom }}
            </option>
          </select>
        </div>
      </div>
      <p
        v-if="
          aModifierResponsables.idResponsable === null && aModifierResponsables.idSuppleant === null
        "
      >
        Il faut au moins un responsable ou un suppléant.
      </p>
      <p
        v-else-if="
          aModifierResponsables.idResponsable !== null &&
          aModifierResponsables.idResponsable === aModifierResponsables.idSuppleant
        "
      >
        Le responsable et le suppléant doivent être deux personnes différentes.
      </p>
    </DialogueAction>

    <!-- ── Modale : détails des sous-activités ─────────────────────── -->
    <DialogueAction
      v-if="modalSousActivites"
      titre="Détails des sous-activités"
      action="Fermer"
      :enregistrer="fermerModalSousActivites"
      @fermer="fermerModalSousActivites"
    >
      <template v-if="modalSousActivites">
        <p>
          Activité
          <strong>{{ modalSousActivites.activite.code }}</strong>
          · {{ modalSousActivites.activite.designation }}
        </p>

        <template v-if="modalSousActivites.activite.sousActivites.length">
          <article
            v-for="sousActivite in sousActivitesDeLaPage(modalSousActivites.activite)"
            :key="sousActivite.id"
            class="sous-activite"
          >
            <h4>{{ sousActivite.code }} · {{ sousActivite.designation }}</h4>
            <p>
              Participants :
              {{
                nomsParticipants(sousActivite.idsParticipants, modalSousActivites.service).join(
                  ', ',
                ) || 'Aucun'
              }}
            </p>
          </article>

          <nav
            v-if="totalPagesSousActivites(modalSousActivites.activite) > 1"
            class="pagination"
            aria-label="Pagination des sous-activités"
          >
            <button
              type="button"
              class="secondaire"
              :disabled="pageCouranteSousActivites(modalSousActivites.activite) <= 1"
              @click="
                changerPageSousActivites(
                  modalSousActivites.activite.id,
                  pageCouranteSousActivites(modalSousActivites.activite) - 1,
                )
              "
            >
              Précédent
            </button>
            <span>
              Page {{ pageCouranteSousActivites(modalSousActivites.activite) }} /
              {{ totalPagesSousActivites(modalSousActivites.activite) }}
            </span>
            <button
              type="button"
              class="secondaire"
              :disabled="
                pageCouranteSousActivites(modalSousActivites.activite) >=
                totalPagesSousActivites(modalSousActivites.activite)
              "
              @click="
                changerPageSousActivites(
                  modalSousActivites.activite.id,
                  pageCouranteSousActivites(modalSousActivites.activite) + 1,
                )
              "
            >
              Suivant
            </button>
          </nav>
        </template>
        <p v-else>Aucune sous-activité pour cette activité.</p>
      </template>
    </DialogueAction>

    <!-- ── Modale : ajout de participants ──────────────────────────── -->
    <DialogueAction
      v-if="modalAjouterParticipants"
      titre="Ajouter des participants"
      action="Ajouter"
      :enregistrer="validerAjoutParticipants"
      @fermer="fermerModalAjouterParticipants"
    >
      <template v-if="modalAjouterParticipants">
        <p>
          Activité
          <strong>{{ modalAjouterParticipants.activite.code }}</strong>
          · {{ modalAjouterParticipants.activite.designation }}
        </p>

        <p v-if="erreurModal" class="message-erreur" role="alert">{{ erreurModal }}</p>

        <div class="liste-participants">
          <label
            v-for="personne in participantsAjoutables(
              modalAjouterParticipants.activite,
              modalAjouterParticipants.service,
            )"
            :key="personne.id"
          >
            <input
              v-model="participantsAAjouter[modalAjouterParticipants.activite.id]"
              type="checkbox"
              :value="personne.id"
            />
            {{ personne.nom }}
          </label>
          <p
            v-if="
              !participantsAjoutables(
                modalAjouterParticipants.activite,
                modalAjouterParticipants.service,
              ).length
            "
          >
            Aucune autre personne admissible dans ce périmètre.
          </p>
        </div>
      </template>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.filtres {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  margin-block: 1.5rem;
}

.onglets,
.filtres-champs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

.onglets button {
  padding: 0.6rem 1rem;
  color: var(--color-text);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.onglets button.actif {
  color: #fff;
  background: var(--color-primary);
}

.filtres-champs {
  align-items: end;
}

.resume-equipe {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr));
  gap: 0.75rem;
  margin: 0;
  padding: 1rem;
  background: var(--color-surface);
  border-radius: var(--radius);
}

.resume-equipe dt {
  font-weight: 700;
}

.resume-equipe dd {
  margin: 0.25rem 0 0;
}

.service {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.service > h2 {
  font-size: 1.25rem;
}

.entete-activite,
.actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.entete-activite h3 {
  font-size: 1.05rem;
}

fieldset {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  min-width: 0;
  padding: 0;
  border: 0;
}

.affectation-principale {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 260px), 1fr));
  gap: 1rem;
}

.sous-activite {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.sous-activite h4 {
  font-size: 1rem;
}

.sous-activites {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.sous-activites > h4,
.sous-activite h5 {
  font-size: 1rem;
}

.participants summary {
  cursor: pointer;
  font-weight: 600;
}

.liste-participants {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr));
  gap: 0.5rem;
  padding-top: 0.75rem;
}

.liste-participants label {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.liste-participants input {
  accent-color: var(--color-primary);
}

.confirmation {
  color: var(--color-success);
}

/* ── Accessibilité clavier ─────────────────────────────────────── */
.carte:focus-visible,
.service > h2:focus-visible {
  outline: 2px solid var(--color-primary);
  outline-offset: 2px;
  border-radius: var(--radius);
}

/* ── Pagination ────────────────────────────────────────────────── */
.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 0.75rem;
  padding-block: 0.5rem;
}

.pagination button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>