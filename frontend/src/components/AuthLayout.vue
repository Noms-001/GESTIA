<template>
  <main class="page">
    <section class="marque">
      <img src="/logo/logo.png" alt="" class="logo" />
      <p>Suivi des activités et des plans d'action</p>
    </section>

    <section class="panneau">
      <div class="contenu">
        <img src="/logo/titre.png" alt="GESTIA" class="titre" />
        <slot />
      </div>
    </section>
  </main>
</template>

<style scoped>
.page {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: 100vh;
}

.marque {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1.5rem;
  padding: 2rem;
  color: #fff;
  text-align: center;
  background: var(--color-primary-dark);
}

.logo {
  width: min(220px, 50%);
}

.panneau {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem 1.5rem;
  background: var(--color-surface);
}

.contenu {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  width: 100%;
  max-width: 380px;
}

.titre {
  align-self: center;
  width: 220px;
}

@media (max-width: 800px) {
  .page {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
  }

  .marque {
    padding: 1.5rem;
    gap: 0.75rem;
  }

  .logo {
    width: 72px;
  }

  .panneau {
    align-items: flex-start;
  }
}
</style>
