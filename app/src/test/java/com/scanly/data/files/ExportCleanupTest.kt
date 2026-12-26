package com.scanly.data.files

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExportCleanupTest {

    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `old exports go, fresh ones and folders stay`() {
        val old = folder.newFile("old.pdf").apply { setLastModified(1_000_000) }
        val fresh = folder.newFile("fresh.pdf").apply { setLastModified(3_000_000) }
        val inside = folder.newFolder("sub").apply { setLastModified(1_000_000) }

        deleteOlderThan(folder.root, cutoffMs = 2_000_000)

        assertThat(old.exists()).isFalse()
        assertThat(fresh.exists()).isTrue()
        assertThat(inside.exists()).isTrue()
    }

    @Test
    fun `a missing folder is fine`() {
        deleteOlderThan(folder.root.resolve("none"), cutoffMs = Long.MAX_VALUE)
    }
}
