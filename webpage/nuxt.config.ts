// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
    compatibilityDate: '2024-11-01',
    components: {
        global: true,
        dirs: ['~/components']
    },
    devtools: {enabled: true},
    // Serve rendered pages from a cache and refresh it in the background, matching the ~10 minute archive dump.
    // The pages render only from the archive JSON (nothing from cookies, headers or the query string), so one cached copy fits every visitor.
    routeRules: {
        '/**': {swr: 600}
    },
    // Inline the payload: the link to an extracted _payload.json repeats the query string in the cached page.
    experimental: {
        payloadExtraction: false
    },
    runtimeConfig: {
        public: {
            apiServer: "https://api.confitura.pl/api/resources/archive/2026/",
            archiveServer: "https://api.confitura.pl/api/resources/edition-2026/",
            fileServer: "https://api.confitura.pl",
            appUrl: "https://app.confitura.pl",
            googleMapsApiKey:  "",
            // Chat assistant: currently disabled (widget removed from app.vue); was toggled with NUXT_PUBLIC_CHAT_ENABLED, backend proxy base with NUXT_PUBLIC_CHAT_API_BASE
            chatEnabled: false,
            chatApiBase: "https://api.confitura.pl/api",
            // Optional shared secret sent as X-Chat-Secret. WARNING: this ships to the
            // browser — only set it for private testing, never on a public deploy.
            chatSecret: ""
        }
    },
    app: {
        rootAttrs: {
            id: 'app'
        },
        head: {
            htmlAttrs: { lang: 'en' },
            meta: [
                { charset: 'utf-8' },
                { name: 'viewport', content: 'width=device-width, initial-scale=1' },
                { property: 'og:site_name', content: 'Confitura' },
                { property: 'og:locale', content: 'en_US' },
                { property: 'og:image', content: 'https://confitura.pl/og-image.png' },
                { property: 'og:image:width', content: '1200' },
                { property: 'og:image:height', content: '630' },
            ],
            link: [
                {rel: 'stylesheet', href: 'https://fonts.googleapis.com/icon?family=Material+Icons'},
                {rel: 'icon', type: 'image/x-icon', href: '/favicon.ico'},
            ],
            script: [{
                src: 'https://kit.fontawesome.com/bbf9190584.js', crossorigin: 'anonymous'
            }]
        }
    },
    site: {
        url: 'https://confitura.pl',
    },
    sitemap: {
        sources: ['/api/__sitemap__/urls'],
    },
    modules: ['@pinia/nuxt', '@nuxt/test-utils/module', '@nuxtjs/plausible', '@nuxtjs/sitemap'],
    plausible: {
        domain: 'confitura.pl',
        apiHost: 'https://plausible.confitura.pl',
        autoOutboundTracking: true,
        fileDownloads: true
    }
})