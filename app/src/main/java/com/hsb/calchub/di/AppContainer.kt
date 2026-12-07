package com.hsb.calchub.di

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.hsb.calchub.data.learn.LearnCatalogLoader
import com.hsb.calchub.data.learn.LearnSessionStore
import com.hsb.calchub.data.repository.FavoritesRepository
import com.hsb.calchub.data.repository.LearnProgressRepository
import com.hsb.calchub.data.repository.ThemeRepository
import com.hsb.calchub.data.repository.UserDataRepository
import com.hsb.calchub.domain.learn.LearnCatalog

/**
 * Lightweight pure-Kotlin Dependency Injection container (Decision D4 — Option A).
 * Replaces ad-hoc Context lookups inside composables without annotation codegen overhead.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val favoritesRepository: FavoritesRepository = FavoritesRepository.getInstance(appContext)
    val themeRepository: ThemeRepository = ThemeRepository(appContext)
    val userDataRepository: UserDataRepository = UserDataRepository(appContext)
    val learnCatalog: LearnCatalog by lazy { LearnCatalogLoader.loadFromAssets(appContext) }
    val learnProgressRepository: LearnProgressRepository = LearnProgressRepository(appContext)
    val learnSessionStore: LearnSessionStore = LearnSessionStore()
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer not provided in CompositionLocal tree")
}
