# Webhon — Application mobile de découverte de mangas

Application **Android** (Kotlin / **Jetpack Compose**) permettant de découvrir des
mangas, de les rechercher et de les ajouter en favoris. Les données proviennent de
l'**API Jikan** (la base de données MyAnimeList).

## Aperçu des fonctionnalités

- **Accueil** : grille des mangas les plus populaires (couvertures + titres).
- **Recherche** : recherche de mangas par titre.
- **Favoris** : liste des mangas mis de côté.
- **Fiche détail** : grande couverture, note, type/statut, auteur(s), synopsis et
  bouton d'ajout/retrait des favoris.
- **Barre de navigation basse** pour passer entre Accueil, Recherche et Favoris.

## Stack technique

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Navigation Compose** (navigation entre écrans)
- **OkHttp** (requêtes réseau) + **Gson** (parsing JSON)
- **Coroutines** (appels réseau en arrière-plan)
- **Coil** (`coil-compose`) — chargement des images de couverture
- **API Jikan v4** — `https://api.jikan.moe`
- **Gradle** (Kotlin DSL) avec *version catalog* (`libs.versions.toml`)

## Architecture du code

```
app/src/main/java/com/example/webhon/
├── MainActivity.kt          # toute l'UI Compose (écrans + navigation basse)
├── WebtoonApiService.kt     # modèles de données + service d'accès à l'API Jikan
├── FavoritesRepository.kt   # stockage en mémoire des favoris (observable)
└── ui/theme/                # thème Compose (couleurs, typographie)
```

## Le projet pas à pas

### 1. Couche réseau — `WebtoonApiService.kt`

Définit les **modèles** mappés sur la réponse de l'API Jikan (`Manga`, `Images`,
`ImageUrls`, `Author`, et les enveloppes `JikanListResponse` / `JikanSingleResponse`),
avec des annotations `@SerializedName` pour Gson. L'objet **`MangaApiService`** expose
trois fonctions `suspend` (exécutées sur un thread d'arrière-plan via
`Dispatchers.IO`) :

- `getTopManga()` → `GET /v4/top/manga` (mangas populaires) ;
- `searchManga(query)` → `GET /v4/manga?q=...` (recherche) ;
- `getMangaById(id)` → `GET /v4/manga/{id}` (détail d'un manga).

Les erreurs réseau renvoient une liste vide (pas de crash).

### 2. Favoris — `FavoritesRepository.kt`

Un objet singleton qui conserve une liste **observable** de mangas
(`mutableStateListOf`). Tout écran qui lit cette liste se recompose
automatiquement quand on ajoute ou retire un favori. `toggle()` ajoute/retire,
`isFavorite()` teste la présence. (Les favoris sont en mémoire — voir *Pistes
d'amélioration*.)

### 3. Interface — `MainActivity.kt`

L'UI est entièrement en **Compose** :

- **`AppRoot`** : un `Scaffold` avec une **`NavigationBar`** en bas (3 onglets :
  Accueil, Recherche, Favoris) et un **`NavHost`** qui gère les routes
  `home`, `search`, `favorites` et `details/{id}`.
- **`HomeScreen`** : charge les mangas populaires (`LaunchedEffect` + coroutine) et
  les affiche via `MangaGrid`, avec un indicateur de chargement.
- **`SearchScreen`** : un `OutlinedTextField` + bouton lancent la recherche.
- **`FavoritesScreen`** : affiche les favoris (ou un message si vide).
- **`DetailScreen`** : récupère le manga par son id et affiche sa fiche complète
  avec le bouton favori (cœur réactif).
- **`MangaCard`** : une carte = couverture (via **Coil** `AsyncImage`) + titre,
  cliquable pour ouvrir la fiche détail.

## Lancer / tester le projet

Prérequis : **Android Studio** récent (Koala+), un **JDK 17**, et le **SDK Android 34**.

1. `File > Open` → sélectionner le dossier **`Manga App Project Webhon Kotlin`**.
2. Laisser **Gradle se synchroniser** (il télécharge AGP, Compose, OkHttp, Gson,
   **Coil**… — connexion internet nécessaire).
3. Installer la plateforme **Android 34** via le *SDK Manager* si besoin.
   Le fichier `local.properties` (chemin du SDK) est régénéré automatiquement par
   Android Studio sur ta machine — il n'est pas versionné.
4. Créer un **émulateur** (Device Manager → Pixel API 34) ou brancher un téléphone
   en **débogage USB**.
5. Cliquer sur **Run** (▶). L'appareil doit avoir accès à **internet** (l'app
   interroge l'API Jikan en ligne).

### Tests

Les tests fournis sont les tests d'exemple générés par Android Studio
(`ExampleUnitTest`, `ExampleInstrumentedTest`). Lancement via le panneau
**Testing** ou `./gradlew test`.

## Pistes d'amélioration

- Persister les favoris (DataStore ou Room) pour les conserver après fermeture.
- Pagination de l'accueil et de la recherche (l'API Jikan est paginée).
- Gestion plus fine des erreurs et des limites de débit de l'API (rate limiting).
- Mise en cache des images et des résultats.

## Auteur

Projet réalisé par Clément Coiffier.
