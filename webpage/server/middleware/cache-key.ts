// Pages render the same for every query string, so each page gets one cache entry: Nitro builds the key of its
// route-rule cache (nuxt.config routeRules) from the original URL.
export default defineEventHandler((event) => {
  event.node.req.originalUrl = event.node.req.originalUrl?.split('?')[0]
})
