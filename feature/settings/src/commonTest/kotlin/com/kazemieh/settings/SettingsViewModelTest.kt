package com.kazemieh.settings

import com.kazemieh.common.AppLanguage
import com.kazemieh.common.AppThemeMode
import com.kazemieh.domain.settings.ObserveLanguageUseCase
import com.kazemieh.domain.settings.ObserveThemeModeUseCase
import com.kazemieh.domain.settings.SettingsRepository
import com.kazemieh.domain.settings.UpdateLanguageUseCase
import com.kazemieh.domain.settings.UpdateThemeModeUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val lang = MutableStateFlow(AppLanguage.PERSIAN)
        private val theme = MutableStateFlow(AppThemeMode.LIGHT)

        override fun observeLanguage(): Flow<AppLanguage> = lang
        override suspend fun setLanguage(language: AppLanguage) { lang.value = language }
        override suspend fun getLanguage(): AppLanguage = lang.value
        override fun observeThemeMode(): Flow<AppThemeMode> = theme
        override suspend fun setThemeMode(mode: AppThemeMode) { theme.value = mode }
        override suspend fun getThemeMode(): AppThemeMode = theme.value
    }

    @Test
    fun updatesLanguageAndThemeModeReactively() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val vm = SettingsViewModel(
            observeLanguageUseCase = ObserveLanguageUseCase(repo),
            updateLanguageUseCase = UpdateLanguageUseCase(repo),
            observeThemeModeUseCase = ObserveThemeModeUseCase(repo),
            updateThemeModeUseCase = UpdateThemeModeUseCase(repo),
        )
        val collector = launch { vm.state.collect {} }
        advanceUntilIdle()

        assertEquals(AppLanguage.PERSIAN, vm.state.value.language)
        assertEquals(AppThemeMode.LIGHT, vm.state.value.themeMode)

        vm.handleIntent(SettingsIntent.SelectLanguage(AppLanguage.ENGLISH))
        vm.handleIntent(SettingsIntent.SelectThemeMode(AppThemeMode.DARK))
        advanceUntilIdle()

        assertEquals(AppLanguage.ENGLISH, vm.state.value.language)
        assertEquals(AppThemeMode.DARK, vm.state.value.themeMode)
        collector.cancel()
    }
}
