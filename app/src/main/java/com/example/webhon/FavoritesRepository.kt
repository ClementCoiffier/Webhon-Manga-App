package com.example.webhon

import androidx.compose.runtime.mutableStateListOf

/**
 * Stockage en mémoire des mangas favoris. La liste est observable par Compose
 * (mutableStateListOf) : tout écran qui la lit se recompose automatiquement
 * quand on ajoute ou retire un favori.
 *
 * NB : les favoris ne sont pas persistés sur le disque, ils sont réinitialisés
 * au redémarrage de l'application (piste d'amélioration : DataStore / Room).
 */
object FavoritesRepository {

    val favorites = mutableStateListOf<Manga>()

    fun isFavorite(id: Int): Boolean = favorites.any { it.malId == id }

    fun toggle(manga: Manga) {
        val existing = favorites.find { it.malId == manga.malId }
        if (existing != null) {
            favorites.remove(existing)
        } else {
            favorites.add(manga)
        }
    }
}
