import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/connexion',
      name: 'connexion',
      component: () => import('../views/ConnexionView.vue'),
      meta: { publique: true },
    },
    {
      path: '/mot-de-passe-oublie',
      name: 'mot-de-passe-oublie',
      component: () => import('../views/MotDePasseOublieView.vue'),
      meta: { publique: true },
    },
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/:chemin(.*)*',
      redirect: { name: 'home' },
    },
  ],
})

// Toute route est protégée, sauf si elle est marquée « publique ».
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  await auth.initialiser()

  if (!to.meta.publique && !auth.estConnecte) {
    return { name: 'connexion', query: to.path === '/' ? {} : { redirect: to.fullPath } }
  }
  if (to.meta.publique && auth.estConnecte) {
    return { name: 'home' }
  }
})

export default router
