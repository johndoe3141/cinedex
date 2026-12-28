<p align="center">
  <img src="docs/assets/cinedex-wordmark-svg.svg" alt="CineDex" width="240" />
</p>

<p align="center">
  An independent, privacy-focused Android client for <strong>The Movie Database (TMDB)</strong>, built with Kotlin and Jetpack Compose.
</p>

> *This product uses the TMDB API but is not endorsed or certified by TMDB.*

---

## Features

- **Search & Discovery**
  - Switch between curated TMDB feeds (**Trending**, **Popular**, **Top Rated**, **Now Playing**, **Upcoming**, **Airing Today**, and **On The Air**) or search across **Movies**, **TV Shows**, and **People** with debounced queries, category filters, and infinite-scroll pagination.
- **Movies, TV Shows, Seasons, Episodes & Collections**
  - View posters, backdrops, regional age ratings (`PG-13`, `TV-MA`, etc.), scores, genres, overviews, **Trailers & Videos**, **Reviews** (with full paginated review views & TMDB Discussions links), **More Like This** recommendations, and **Full Cast & Crew** grouped by department.
  - Explore complete **Movie Collections / Franchises** in chronological release order.
  - Drill into individual **TV Seasons** and **Episode** detail screens, including episode stills, ratings, and full episode credits.
- **Cast & Crew Profiles**
  - Explore person biographies (with expandable long bios), scrollable **Known For** carousels, and complete filmographies.
- **Where to Watch**
  - Region-aware streaming, rental, and purchase availability powered by TMDB and **JustWatch**, with direct deep links to regional watch options.
- **TMDB Account Sync**
  - Sign in to your own TMDB account via TMDB v4 web approval (Chrome Custom Tabs + `cinedex://auth/callback`).
  - **Custom Lists:** View, create, edit, delete, and add/remove movies and TV shows.
  - **Watchlist & Favorites:** View and toggle titles on your TMDB Watchlist and Favorites.
  - **Ratings & For You:** Rate movies, TV shows, and individual episodes (0.5–10.0), browse all of your rated titles & episodes, and discover personalized **For You** TMDB recommendations.
  - Tokens are encrypted at rest with **Android Keystore (AES-256-GCM)** and excluded from cloud/device backups.
- **Themes, Localization & Privacy**
  - **Material 3** Light, Dark, and System themes.
  - Searchable **Language** and **Region** pickers dynamically populated from TMDB's supported translations and countries, defaulting to your device's system settings.
  - Built-in UI translations in **8 languages** (English, Spanish, French, German, Portuguese, Japanese, Korean, and Simplified Chinese) with Android 13+ per-app language support.
  - Adult content filter and one-tap Coil image cache clearing.
  - **Zero ads, zero analytics, and zero third-party tracking.**
- **Hardened API Architecture**
  - Supports an optional self-hosted reverse proxy (`TMDB_PROXY_BASE_URL`) so release builds ship with no embedded TMDB API token.

---

## Planned Features

- **Discover by Genre & Streaming Service** — Filter movies and TV shows by genre, release year, minimum rating, and regional streaming providers via TMDB's `/discover` endpoints.
- **External Links** — Quick links from movies, TV shows, and people to IMDb, official websites, and social profiles (`external_ids`).
- **Photo Galleries** — Swipeable full-screen galleries for posters, backdrops, episode stills, and actor headshots.
- **Custom List Item Notes** — Attach and view personal comments on individual items inside TMDB v4 custom lists.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Kotlin 2.1 |
| **UI** | Jetpack Compose, Material 3, Navigation Compose |
| **Networking** | Retrofit 2, OkHttp 4, Kotlinx Serialization |
| **Images** | Coil 3 |
| **Auth & Security** | TMDB v4 OAuth via AndroidX Browser (Chrome Custom Tabs), Android Keystore (AES-256-GCM) |
| **Build & Release** | Gradle 8.10 (Version Catalog), R8 code & resource shrinking |

- **Minimum Android version:** Android 8.0 (API 26)
- **Target SDK:** Android 16 (API 36)

---

## Building from Source

### Prerequisites
- **Android Studio** (with **JDK 21** selected for Gradle — *Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK*)
- A free **TMDB API Read Access Token** from [themoviedb.org/settings/api](https://www.themoviedb.org/settings/api)

### 1. Clone & Configure API Access
Clone the repository and create (or edit) `local.properties` in the project root (`local.properties` is git-ignored).

Choose **one** of the two connection modes:

#### Option A: Direct TMDB Token (fastest for local development)
```properties
TMDB_READ_ACCESS_TOKEN=your_tmdb_v4_read_access_token
```

#### Option B: Self-Hosted Reverse Proxy (recommended for public/release builds)
Point CineDex at your own reverse proxy (such as a Cloudflare Worker that forwards `/3/*` and `/4/*` to `https://api.themoviedb.org` with your token stored server-side) and omit `TMDB_READ_ACCESS_TOKEN`:
```properties
TMDB_PROXY_BASE_URL=https://your-proxy.example.com
```

### 2. Sync & Run
1. Open the repository root in **Android Studio** and let Gradle finish syncing.
2. Select an Android emulator or physical device (API 26+).
3. Click **Run ▶** to launch CineDex.

### 3. Running Tests & Release Builds
- **Unit tests:** Right-click `app/src/test` in Android Studio → **Run 'All Tests'**.
- **Release build (R8 minified):** Switch **Build Variants** to `release` in Android Studio. If no release keystore is configured in `local.properties`, local `release` builds fall back to the debug signing key so you can verify R8 shrinking locally. To sign a release build with your own keystore, set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` in `local.properties`.

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                 # SDK targets, BuildConfig, signing, R8 release config
│   ├── proguard-rules.pro               # R8 keep rules for Retrofit & Kotlinx Serialization
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # Permissions, localeConfig, backup rules, auth deep link
│       │   ├── res/                     # Adaptive icons, vector logos, 8 UI language packs
│       │   └── java/io/github/johndoe3141/cinedex/
│       │       ├── MainActivity.kt      # Entry point, theme & per-app locale wiring, OAuth callback
│       │       ├── model/               # Domain models (movies, TV, seasons, episodes, people, lists)
│       │       ├── data/
│       │       │   ├── TmdbConfig.kt    # Direct vs. Cloudflare proxy routing & image URL helpers
│       │       │   ├── UserPreferences.kt
│       │       │   ├── RealTmdbRepository.kt
│       │       │   ├── auth/            # TMDB v4 OAuth flow & Keystore AES-256-GCM storage
│       │       │   └── remote/          # Retrofit v3 & v4 services, OkHttp client, DTOs
│       │       └── ui/
│       │           ├── theme/           # CineDex Material 3 palette & typography
│       │           ├── navigation/      # Bottom navigation & Compose route graph
│       │           ├── components/      # Branded top bar, thumbnails, rating dialog
│       │           ├── search/          # Trending, debounced search, infinite pagination
│       │           ├── detail/          # Title, season, episode, full credits & person screens
│       │           ├── lists/           # Custom lists, watchlist & list editor
│       │           └── settings/        # Account, theme, language/region pickers & About
│       └── test/                        # JVM unit tests for DTO serialization & settings
├── docs/                                # GitHub Pages site, Privacy Policy & SVG brand assets
├── gradle/libs.versions.toml            # Centralized Gradle Version Catalog
└── LICENSE                              # MIT License
```

---

## Attribution & API Licensing

<p>
  <a href="https://www.themoviedb.org/">
    <img src="docs/assets/tmdb_blue_square_2.svg" alt="The Movie Database (TMDB)" width="110" />
  </a>
</p>

- **TMDB:** This product uses the [TMDB API](https://www.themoviedb.org/documentation/api) but is not endorsed or certified by TMDB. Free TMDB API keys are strictly for **non-commercial use** (no ads, paid downloads, or subscriptions without a commercial license from TMDB).
- **JustWatch:** Streaming, rental, and purchase availability data shown in the *Where to Watch* section is provided by [JustWatch](https://www.justwatch.com/) via TMDB.
- **Caching:** CineDex does not persist TMDB metadata beyond transient in-memory/image caching (well within TMDB's 6-month cache limit).
- **Privacy Policy:** Available at [johndoe3141.github.io/cinedex/privacy-policy.html](https://johndoe3141.github.io/cinedex/privacy-policy.html).

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details. Third-party trademarks and logos (including TMDB and JustWatch) remain the property of their respective owners.
