import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import type { Espace } from '@/types/auth'
import AccueilView from '../views/AccueilView.vue'

declare module 'vue-router' {
  interface RouteMeta {
    /** Espace auquel appartient la page ; absent pour l'accueil général. */
    espace?: Espace
    /** Accessible sans être connecté. */
    publique?: boolean
  }
}

/** Écrans d'authentification, communs aux deux espaces. */
function routesAuthentification(espace: Espace): RouteRecordRaw[] {
  return [
    {
      path: `/${espace}/connexion`,
      name: `${espace}-connexion`,
      component: () => import('../views/ConnexionView.vue'),
      props: { espace },
      meta: { espace, publique: true },
    },
    {
      path: `/${espace}/mot-de-passe-oublie`,
      name: `${espace}-mot-de-passe-oublie`,
      component: () => import('../views/MotDePasseOublieView.vue'),
      props: { espace },
      meta: { espace, publique: true },
    },
  ]
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'accueil',
      component: AccueilView,
      meta: { publique: true },
    },
    ...routesAuthentification('pro'),
    {
      path: '/pro',
      name: 'pro-accueil',
      component: () => import('../views/HomeView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/nouvelle',
      name: 'pro-activite-creation',
      component: () => import('../views/EditionActiviteView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/brouillons',
      name: 'pro-brouillons',
      component: () => import('../views/BrouillonsView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites',
      name: 'pro-activites',
      component: () => import('../views/ListeActivitesView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/a-valider',
      name: 'pro-a-valider',
      component: () => import('../views/AValiderView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/affectations',
      name: 'pro-affectations',
      component: () => import('../views/AffectationsView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/demarrage',
      name: 'pro-demarrage',
      component: () => import('../views/DemarrageView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/suivi',
      name: 'pro-suivi',
      component: () => import('../views/SuiviView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/signalements/nouveau',
      name: 'pro-signalement',
      component: () => import('../views/SignalementView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/plans-actions/nouveau',
      name: 'pro-plan-action-creation',
      component: () => import('../views/PlanActionView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/plans-actions/suivi',
      name: 'pro-suivi-plans-actions',
      component: () => import('../views/SuiviPlansActionsView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/plans-actions',
      name: 'pro-plans-actions',
      component: () => import('../views/ListePlansActionView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/plans-actions/:id(\\d+)',
      name: 'pro-plan-action-detail',
      component: () => import('../views/PlanActionDetailView.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/signalements',
      name: 'pro-signalements',
      component: () => import('../views/ListeSignalementsView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/signalements/:id(\\d+)',
      name: 'pro-signalement-detail',
      component: () => import('../views/SignalementDetailView.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/rejetees',
      name: 'pro-activites-rejetees',
      component: () => import('../views/ActivitesRejeteesView.vue'),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/:idActivite(\\d+)/sous-activites/:idSousActivite(\\d+)',
      name: 'pro-sous-activite',
      component: () => import('../views/SousActiviteView.vue'),
      props: (route) => ({
        idActivite: Number(route.params.idActivite),
        idSousActivite: Number(route.params.idSousActivite),
      }),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/:id(\\d+)',
      name: 'pro-activite',
      component: () => import('../views/ActiviteView.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
      meta: { espace: 'pro' },
    },
    {
      path: '/pro/activites/:id(\\d+)/modifier',
      name: 'pro-activite-modification',
      component: () => import('../views/EditionActiviteView.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
      meta: { espace: 'pro' },
    },
    ...routesAuthentification('admin'),
    {
      path: '/admin',
      name: 'admin-accueil',
      redirect: { name: 'admin-utilisateurs' },
    },
    {
      path: '/admin/utilisateurs',
      name: 'admin-utilisateurs',
      component: () => import('../views/UtilisateursView.vue'),
      meta: { espace: 'admin' },
    },
    {
      path: '/:chemin(.*)*',
      redirect: { name: 'accueil' },
    },
  ],
})

// Seule la session de l'espace visité compte : celle de l'autre espace ne donne aucun accès.
router.beforeEach(async (to) => {
  const { espace, publique } = to.meta
  if (!espace) return

  const auth = useAuthStore(espace)
  await auth.initialiser()

  if (!publique && !auth.estConnecte) {
    return { name: `${espace}-connexion`, query: { redirect: to.fullPath } }
  }
  if (publique && auth.estConnecte) {
    return { name: `${espace}-accueil` }
  }
})

export default router
