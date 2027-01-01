# Preparing the next edition (webpage)

Start in the admin app, then bump the webpage's folder:

1. On the admin app's **Editions** page, create the new Edition and **Make current** it. The backend then
   dumps into `edition-<year>`, the previous Edition's dumps freeze as its Archive, and its votes lose the
   voters' IP addresses. Change admins and volunteers for the new year only after this, or they disappear
   from the previous Archive.
2. Bump `archiveServer` in `nuxt.config.ts` to `edition-<year>/` (section 3). Until then the webpage keeps
   showing the previous Archive.

Then work through this checklist of the edition-specific values hardcoded in the webpage. Paths are
relative to `webpage/`, except `infra/` and `scripts/`, which are in the repo root.

Quick audit any time, with `OLD` set to the year being replaced (now 2027):

```bash
OLD=2027; grep -rnIE "$OLD|onfitura[' ]${OLD#20}" components pages public stores nuxt.config.ts
```

When you are done, it must find only the menu's archive link (section 4) and the last edition's heading in
`Numbers.vue` (section 1). It can't see text inside images, the values in `infra/` or the admin app (section 3) or a
value from an earlier year, so follow the sections too.

## 1. Core event data — date, time & venue

The countdown (`components/TheTimer.vue`, commented out in the banner) reads the conference start from
`edition.json`, which the backend publishes from the Current Edition (set it in the admin app). Without
`edition.json` it is hidden. Nothing else follows the Edition: update these by hand.

- **`components/home/MainBanner.vue`** — the slogan (`We are working on the July 2027 edition!`) and the venue
  (`ADN Conference Center, Grzybowska 56`).
- **`components/home/main-banner/YtVideo.vue`** — the embedded YouTube video is the last edition's aftermovie
  (now 2026's); swap the video id in the `src`.
- **`pages/index.vue`** — the structured data (JSON-LD) search engines read: `name`, `startDate`, `endDate` (with
  Warsaw's UTC offset), and `location` (address and `geo`) if the venue moves.
- **`public/og-image.png`** — the default share image has the dates and venue drawn into it. The detail pages of
  news entries with a cover, partners and speakers set their own.
- **`components/home/Numbers.vue`** — the `confitura'25` heading and its figures: use the last edition held.
- **`pages/workshop-signup.vue`** — the eBilet screenshots in `public/workshop-signup/` show the 2026 ticket and
  dates; retake them once the new edition is on sale.
- **`pages/venue.vue`** — the map center `{lat, lng}`, only if the venue moves.
- Only if the number or weekdays of the conference days change: `components/schedule/header.vue` (Friday,
  Saturday), `pages/spoina.vue` (Friday), and the `day-1`/`day-2` lists in `pages/schedule/`,
  `composables/usePresentationDayIndex.ts`, `composables/useScheduledPresentationIds.ts` and
  `server/api/__sitemap__/urls.ts`.

## 2. Add-to-calendar feature

If the date or venue changes, all of these must change together, or calendars get wrong data
(`pages.nuxt.test.ts` fails when the `.ics` and the links disagree).

- **`public/confitura-2027.ics`** — rename the file to the new year and update inside:
  `UID`, `DTSTAMP`, `DTSTART`/`DTEND` (all-day, end date is **exclusive** → day-after-last), `SUMMARY`,
  `LOCATION`, `DESCRIPTION`.
- **`pages/calendar.vue`**:
  - summary block (title / `July 2–3, 2027` / venue),
  - `googleUrl` `dates=20270702/20270704` (end exclusive) + `text`,
  - `outlookUrl` `startdt`/`enddt` (end exclusive) + `subject`,
  - `location` and `details` consts,
  - `icsFile = '/confitura-2027.ics'` — match the renamed file,
  - `useHead` title/description.
- The **all-presentations feed** (`webcal://api.confitura.pl/api/agenda/ical/subscribe`) is backend-driven; no yearly change here.

## 3. Data feeds & partner assets (`nuxt.config.ts` + partners)

- **`nuxt.config.ts`**: `archiveServer` (`edition-2027/`) and `apiServer` (`archive/2027/`) — bump the year.
  Only `useAPIFetch` reads `apiServer`, and nothing calls it any more.
- **Production overrides `nuxt.config.ts`:** the `webpage` app's `NUXT_PUBLIC_API_SERVER`, `NUXT_PUBLIC_ARCHIVE_SERVER` and `NUXT_PUBLIC_FILE_SERVER` in `infra/production/production.auto.tfvars` win over the config file. Bump them to `edition-<year>` too, then redeploy the webpage (Coolify applies env changes only on deploy).
- **Staging** reads `edition-2026` (`feed` in `infra/modules/staging/main.tf`). Its backend wipes the database and
  re-runs the migrations on every start, and `V005__add_edition.sql` makes 2026 current there, whatever production
  does. Bump `feed` only together with a migration or demo data that makes a later Edition current.
- **Partner logo glob** `import.meta.glob('~/assets/partners/2027/*')` in:
  `components/home/Partners.vue`, `pages/partners/index.vue`, `pages/partners/[id].vue`.
- Add the new year's logo folder under **`assets/partners/<year>/`** and copy `join-us.svg` (the invitation
  tile) into it. Keep the old folders.
- **`stores/partnersStore.ts`** `getPartners()`: the fallback partners shown while `partners/list.json` is empty.
  Empty it if the past year added sponsors there.
- **Admin app → Partners**: partners are not per Edition, so unpublish the past year's sponsors.
- **Admin app → Pages**: not per Edition either. `registration-info` (the tickets page) and `terms-and-conditions`
  name the year and dates; update them after the new Edition is current, so the Archive keeps the old text.
- **AI chat**, off since September 2026 (`chat` in the backend's `application-prod.yml` says how to turn it on): it
  answers from 2026 data. First load the new year with `scripts/datalinks-ingest` into its own namespace and set
  `CHAT_DATALINKS_NAMESPACE` (`confitura-2026`) in `infra/production/production.auto.tfvars`.

## 4. Archive link & hidden content

- **`components/TheMenu.vue`**: the menu links the last edition's archive (`2026`, `http://2026.confitura.pl/`).
  Point the label and the link at the year being replaced, once that site is up: a copy of the `webpage_2026` app
  and its `APP_CORS_ORIGINS_*` entry in `production.auto.tfvars`, built from an `archive-<year>` branch.
- Hidden after the 2026 edition; restore each once the new edition has content for it, and hide it again after
  the conference:
  - `components/TheMenu.vue`: the `tickets`, `schedule`, `speakers`, `presentations` and `workshops` links are
    commented out (#847), and the `partners` link (`/partners`) is removed (#841),
  - `pages/index.vue`: the partners section, `<HomePartners />` above `<HomeInvitePartners/>`, is removed (#841),
  - `components/Contact.vue`: the footer's "Ticket options explained" link to `tickets` is removed (#848),
  - `components/home/MainBanner.vue`: the countdown, the "Add to your calendar" link (the only link to `/calendar`),
    the "Tickets are here!" link and the sponsor contact line are commented out,
  - `components/home/MainBanner.vue`: the date line is removed (#840). To restore it, put
    `<p v-if="edition"> Warsaw | {{ formatConferenceDates(edition.conferenceStart, edition.lastDay) }} </p>` above
    the venue and add a `<script setup lang="ts">` with `const edition = useEdition()`,
  - `components/home/InvitePartners.vue`: the opening "… is coming on …" with the edition's name and dates is
    removed (#844).
- Those last two read `edition.json`: restore them, and the tests the two PRs dropped from `pages.nuxt.test.ts`, once
  the webpage reads a folder whose `edition.json` has the new dates.

## 5. SEO titles & descriptions (mechanical, site-wide)

Most pages hardcode `Confitura 2027` in their `useHead` title/description. Find & replace the year:
`grep -rl "Confitura 2027" pages` → `index`, `calendar`, `faq`, `news/index`, `tickets`, `terms-and-conditions`,
`venue`, `presentations`, `workshops`, `workshop-signup`, `partners/index`, `partners/[id]`, `speakers/index`,
`speakers/[id]`, `schedule/[[dayId]]`, `schedule/workshops/[[dayId]]`.

## Verify after updating

- `pnpm test` — page render suite still green.
- `pnpm dev` → homepage banner correct; `/calendar` buttons produce an event on the **new** dates; download the `.ics` and open it.
- `pnpm build` → new `.ics` present in `.output/public/`.
