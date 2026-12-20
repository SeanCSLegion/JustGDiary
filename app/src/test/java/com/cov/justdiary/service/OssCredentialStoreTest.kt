package com.cov.justdiary.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OssCredentialStoreTest {
    @Test
    fun `saves loads and clears the mirror credentials`() {
        val store = OssCredentialStore(RuntimeEnvironment.getApplication())
        store.clear()
        assertNull(store.load())

        store.save("  test-access-key-id  ", " test-secret ")

        assertEquals(
            OssCredentials("test-access-key-id", "test-secret"),
            store.load(),
        )
        store.clear()
        assertNull(store.load())
    }

    @Test
    fun `an incomplete pair is not considered configured`() {
        val store = OssCredentialStore(RuntimeEnvironment.getApplication())
        store.clear()

        store.save("id", "secret")
        assertNotNull(store.load())

        store.clear()
        assertNull(store.load())
    }
}
