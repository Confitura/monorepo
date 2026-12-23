// The inlined payload holds the rendered URL, which the router prefers to the address bar when the two differ.
// Without the query string, every visitor of a cached page keeps their own.
export default defineNuxtPlugin((nuxtApp) => {
  nuxtApp.payload.path = nuxtApp.payload.path?.split('?')[0]
})
