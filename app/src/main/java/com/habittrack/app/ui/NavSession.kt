package com.habittrack.app.ui

/**
 * Process-scoped navigation guards.
 * - [processToken] changes with every new process, so screen state saved before process death
 *   is never restored: a cold start always lands on Today.
 * - [permissionPromptActive] is set while a runtime permission dialog is up, so the brief
 *   background trip it can cause doesn't reset the user out of the editor.
 */
object NavSession {
    val processToken: Long = System.nanoTime()
    @Volatile var permissionPromptActive: Boolean = false
}
