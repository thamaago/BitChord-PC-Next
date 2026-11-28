package com.music.bitchord.desktop

import java.io.IOException
import kotlin.test.*

class DesktopRecoveryControllerTest {
    @Test fun successfulStartupDoesNotPrompt() {
        assertTrue(DesktopRecoveryController({}, { error("Unexpected cancel") }, { error("Unexpected chooser") }, { error("Unexpected prompt") }).run())
    }

    @Test fun retryCanRecoverAfterATemporaryFailure() {
        var attempts = 0
        val controller = DesktopRecoveryController(
            recover = { if (++attempts == 1) throw IOException("Temporary") },
            cancelRestore = { error("Unexpected cancel") }, chooseBackup = { error("Unexpected chooser") },
            prompt = { DesktopRecoveryAction.RETRY },
        )
        assertTrue(controller.run()); assertEquals(2, attempts)
    }

    @Test fun cancelMustSucceedBeforeStartupCanContinue() {
        var pending = true
        var prompted = 0
        val controller = DesktopRecoveryController(
            recover = { if (pending) throw IOException("Restore failed") },
            cancelRestore = { pending = false }, chooseBackup = { error("Unexpected chooser") },
            prompt = { prompted++; DesktopRecoveryAction.CANCEL_RESTORE },
        )
        assertTrue(controller.run()); assertFalse(pending); assertEquals(1, prompted)
    }

    @Test fun failedRollbackIsNotBypassedByCancel() {
        var prompts = 0
        val controller = DesktopRecoveryController(
            recover = { throw IOException("Restore failed") },
            cancelRestore = { throw IOException("Rollback failed") }, chooseBackup = { error("Unexpected chooser") },
            prompt = {
                if (++prompts == 1) DesktopRecoveryAction.CANCEL_RESTORE else {
                    assertEquals("Rollback failed", it.message)
                    DesktopRecoveryAction.EXIT
                }
            },
        )
        assertFalse(controller.run()); assertEquals(2, prompts)
    }

    @Test fun dismissingTheFileChooserDoesNotApplyOrCancelAnything() {
        var attempts = 0
        var prompts = 0
        val controller = DesktopRecoveryController(
            recover = { attempts++; throw IOException("Pending restore failed") },
            cancelRestore = { error("Unexpected cancellation") }, chooseBackup = { false },
            prompt = { if (++prompts == 1) DesktopRecoveryAction.CHOOSE_BACKUP else DesktopRecoveryAction.EXIT },
        )
        assertFalse(controller.run()); assertEquals(1, attempts); assertEquals(2, prompts)
    }

    @Test fun choosingAnotherBackupThenRecoveringCanStartTheApp() {
        var replacement = false
        val controller = DesktopRecoveryController(
            recover = { if (!replacement) throw IOException("Bad backup") },
            cancelRestore = { error("Chooser owns cancellation") }, chooseBackup = { replacement = true; true },
            prompt = { DesktopRecoveryAction.CHOOSE_BACKUP },
        )
        assertTrue(controller.run()); assertTrue(replacement)
    }
}
