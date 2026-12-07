package com.example.pushupsslayer

import com.example.pushupsslayer.data.InMemorySessionStore
import com.example.pushupsslayer.ui.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPersistenceTest {

    @Test
    fun `saved session skips password screen on subsequent launch`() {
        val store = InMemorySessionStore()
        store.saveSession(
            token = "tok_saved_123",
            username = "iron_ranveer",
            displayName = "Iron Ranveer",
        )

        val vm = MainViewModel(sessionStore = store, autoRestoreOnInit = false)
        val state = vm.uiState.value

        assertTrue(state.isOnboarded)
        assertEquals("tok_saved_123", state.authToken)
        assertEquals("iron_ranveer", state.playerPreview.username)
        assertEquals("Iron Ranveer", state.playerPreview.displayName)
    }

    @Test
    fun `logout clears saved session and returns to onboarding`() {
        val store = InMemorySessionStore()
        store.saveSession(
            token = "tok_saved_123",
            username = "iron_ranveer",
            displayName = "Iron Ranveer",
        )

        val vm = MainViewModel(sessionStore = store, autoRestoreOnInit = false)
        assertTrue(vm.uiState.value.isOnboarded)

        vm.logout()
        val state = vm.uiState.value

        assertFalse(state.isOnboarded)
        assertNull(state.authToken)
        assertEquals("", state.passwordInput)
        assertNull(store.loadSession())
    }

    @Test
    fun `preferences persist across viewmodel restarts`() {
        val store = InMemorySessionStore()
        val vm1 = MainViewModel(sessionStore = store, autoRestoreOnInit = false)
        vm1.setVoiceCoachEnabled(false)
        vm1.setHapticsEnabled(false)
        vm1.setReducedMotion(true)

        val vm2 = MainViewModel(sessionStore = store, autoRestoreOnInit = false)
        val state2 = vm2.uiState.value

        assertFalse(state2.voiceCoachEnabled)
        assertFalse(state2.hapticsEnabled)
        assertTrue(state2.reducedMotion)
    }
}
