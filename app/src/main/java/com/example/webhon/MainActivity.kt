package com.example.webhon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.webhon.ui.theme.WebhonTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WebhonTheme {
                AppRoot()
            }
        }
    }
}

// Onglets de la barre de navigation basse
private sealed class Tab(val route: String, val label: String) {
    data object Home : Tab("home", "Accueil")
    data object Search : Tab("search", "Recherche")
    data object Favorites : Tab("favorites", "Favoris")
}

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val tabs = listOf(Tab.Home, Tab.Search, Tab.Favorites)

    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(Tab.Home.route)
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    Tab.Home -> Icons.Filled.Home
                                    Tab.Search -> Icons.Filled.Search
                                    Tab.Favorites -> Icons.Filled.Favorite
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Tab.Home.route) { HomeScreen(navController) }
            composable(Tab.Search.route) { SearchScreen(navController) }
            composable(Tab.Favorites.route) { FavoritesScreen(navController) }
            composable("details/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toIntOrNull()
                if (id != null) DetailScreen(id, navController)
            }
        }
    }
}

// ===== Écran d'accueil : mangas populaires =====

@Composable
fun HomeScreen(navController: NavController) {
    var mangas by remember { mutableStateOf<List<Manga>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        mangas = MangaApiService.getTopManga()
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTitle("Mangas populaires")
        when {
            loading -> CenteredLoader()
            mangas.isEmpty() -> EmptyMessage("Impossible de charger les mangas. Vérifie ta connexion.")
            else -> MangaGrid(mangas) { id -> navController.navigate("details/$id") }
        }
    }
}

// ===== Écran de recherche =====

@Composable
fun SearchScreen(navController: NavController) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Manga>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTitle("Recherche")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Titre du manga") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                if (query.isNotBlank()) {
                    scope.launch {
                        loading = true
                        searched = true
                        results = MangaApiService.searchManga(query)
                        loading = false
                    }
                }
            }) {
                Text("Chercher")
            }
        }
        when {
            loading -> CenteredLoader()
            searched && results.isEmpty() -> EmptyMessage("Aucun résultat pour « $query ».")
            else -> MangaGrid(results) { id -> navController.navigate("details/$id") }
        }
    }
}

// ===== Écran des favoris =====

@Composable
fun FavoritesScreen(navController: NavController) {
    val favorites = FavoritesRepository.favorites

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTitle("Mes favoris")
        if (favorites.isEmpty()) {
            EmptyMessage("Aucun favori pour le moment.\nAjoute des mangas depuis leur fiche détail.")
        } else {
            MangaGrid(favorites.toList()) { id -> navController.navigate("details/$id") }
        }
    }
}

// ===== Page de détail d'un manga =====

@Composable
fun DetailScreen(id: Int, navController: NavController) {
    var manga by remember { mutableStateOf<Manga?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(id) {
        manga = MangaApiService.getMangaById(id)
        loading = false
    }

    val current = manga
    when {
        loading -> CenteredLoader()
        current == null -> EmptyMessage("Manga introuvable.")
        else -> {
            val isFav = FavoritesRepository.isFavorite(current.malId)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                AsyncImage(
                    model = current.images?.jpg?.largeImageUrl ?: current.imageUrl,
                    contentDescription = current.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = current.title ?: "Sans titre",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                val infos = listOfNotNull(
                    current.type,
                    current.status,
                    current.score?.let { "Note : $it" },
                    current.chapters?.let { "$it chapitres" }
                ).joinToString("  ·  ")
                if (infos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = infos, color = Color.Gray)
                }
                val auteurs = current.authors?.mapNotNull { it.name }?.joinToString(", ").orEmpty()
                if (auteurs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Auteur(s) : $auteurs")
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { FavoritesRepository.toggle(current) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isFav) "Retirer des favoris" else "Ajouter aux favoris")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Synopsis", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = current.synopsis ?: "Pas de synopsis disponible.")
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { navController.popBackStack() }) {
                    Text("Retour")
                }
            }
        }
    }
}

// ===== Composants réutilisables =====

@Composable
fun MangaGrid(mangas: List<Manga>, onClick: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(mangas) { manga ->
            MangaCard(manga) { onClick(manga.malId) }
        }
    }
}

@Composable
fun MangaCard(manga: Manga, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(6.dp)
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = manga.imageUrl,
            contentDescription = manga.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = manga.title ?: "",
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ScreenTitle(title: String) {
    Text(
        text = title,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(16.dp)
    )
}

@Composable
fun CenteredLoader() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EmptyMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, color = Color.Gray)
    }
}
