package com.cobaem.app.core.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionEvaluatorTest {

    private val shaA = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
    private val shaB = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"

    @Test
    fun sameVersionDifferentShaTriggersUpdate() {
        val eval = UpdateVersionEvaluator.evaluateUpdate(
            localVersionName = "2.0.0",
            remoteTag = "2.0.0",
            localSha256 = shaA,
            remoteSha256 = shaB
        )
        assertTrue(eval.shouldUpdate)
        assertEquals(UpdateReason.SHA256_MISMATCH, eval.reason)
        assertEquals(SemVer(2, 0, 0), eval.localSemVer)
        assertEquals(SemVer(2, 0, 0), eval.remoteSemVer)
    }

    @Test
    fun suffixedLocalVersionMatchesVTagWithDifferentSha() {
        val eval = UpdateVersionEvaluator.evaluateUpdate(
            localVersionName = "2.0.0-modular",
            remoteTag = "v2.0.0",
            localSha256 = shaA,
            remoteSha256 = "sha256:${shaB.uppercase()}"
        )
        assertTrue(eval.shouldUpdate)
        assertEquals(UpdateReason.SHA256_MISMATCH, eval.reason)
    }

    @Test
    fun suffixedLocalVersionMatchesVTagWithSameShaIsUpToDate() {
        val eval = UpdateVersionEvaluator.evaluateUpdate(
            localVersionName = "2.0.0-modular",
            remoteTag = "v2.0.0",
            localSha256 = shaA,
            remoteSha256 = "sha256:${shaA.uppercase()}"
        )
        assertFalse(eval.shouldUpdate)
        assertEquals(UpdateReason.UP_TO_DATE, eval.reason)
    }

    @Test
    fun newerRemotePatchOrMinorTriggersNewVersion() {
        val patch = UpdateVersionEvaluator.evaluateUpdate("2.0.0", "v2.0.1", shaA, shaA)
        assertTrue(patch.shouldUpdate)
        assertEquals(UpdateReason.NEW_VERSION, patch.reason)

        val minor = UpdateVersionEvaluator.evaluateUpdate("2.0.0-modular", "v2.1.0", shaA, shaA)
        assertTrue(minor.shouldUpdate)
        assertEquals(UpdateReason.NEW_VERSION, minor.reason)
    }

    @Test
    fun newerLocalVersionDoesNotTriggerUpdate() {
        val eval = UpdateVersionEvaluator.evaluateUpdate("2.1.0", "v2.0.0", shaA, shaB)
        assertFalse(eval.shouldUpdate)
        assertEquals(UpdateReason.LOCAL_NEWER, eval.reason)
    }

    @Test
    fun sameVersionWithoutRemoteShaReportsUnavailable() {
        val eval = UpdateVersionEvaluator.evaluateUpdate("2.0.0", "v2.0.0", shaA, null)
        assertFalse(eval.shouldUpdate)
        assertEquals(UpdateReason.REMOTE_SHA_UNAVAILABLE, eval.reason)
    }

    @Test
    fun extractSha256FromChecksumTextPrefersMatchingApkName() {
        val content = """
            $shaA  app-debug.apk
            $shaB  app-release.apk
        """.trimIndent()
        assertEquals(shaB, UpdateVersionEvaluator.extractSha256FromChecksumText(content, "app-release.apk"))
        assertEquals(shaA, UpdateVersionEvaluator.extractSha256FromChecksumText(content, "app-debug.apk"))
        assertEquals(shaA, UpdateVersionEvaluator.extractSha256FromChecksumText(shaA, null))
        assertNull(UpdateVersionEvaluator.extractSha256FromChecksumText("no hash here", null))
    }

    @Test
    fun extractSha256FromReleaseBodyParsesCommonFormats() {
        assertEquals(
            shaB,
            UpdateVersionEvaluator.extractSha256FromReleaseBody("SHA-256: `${shaB.uppercase()}`")
        )
        assertEquals(
            shaA,
            UpdateVersionEvaluator.extractSha256FromReleaseBody("sha256: sha256:$shaA")
        )
        assertNull(UpdateVersionEvaluator.extractSha256FromReleaseBody("Just release notes."))
    }
}
