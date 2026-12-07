export const useCanonical = () => {
  const route = useRoute()
  // The site's own host, so the 2026 archive (NUXT_SITE_URL) doesn't point search engines at confitura.pl.
  const siteUrl = useSiteConfig().url
  useHead({
    link: computed(() => [
      { rel: 'canonical', href: `${siteUrl}${route.path}` }
    ])
  })
}
