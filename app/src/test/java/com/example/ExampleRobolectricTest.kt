package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TwinRepository
import com.example.data.local.CloneMode
import com.example.data.local.ClonedAppEntity
import com.example.data.local.TwinDatabase
import com.example.twin.WebClonePresets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TwinSpace", appName)
    }

    @Test
    fun `web presets match popular social apps`() {
        val url = WebClonePresets.findMatchingUrl("com.whatsapp", "WhatsApp")
        assertEquals("https://web.whatsapp.com", url)
        val igUrl = WebClonePresets.findMatchingUrl("com.instagram.android", "Instagram")
        assertEquals("https://www.instagram.com", igUrl)
    }

    @Test
    fun `room repository inserts updates and tracks launches`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TwinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = TwinRepository(db.clonedAppDao())
            val id = repo.addClone(
                ClonedAppEntity(
                    packageName = "com.whatsapp",
                    displayName = "WhatsApp",
                    cloneLabel = "Business #2",
                    mode = CloneMode.WEB_SANDBOX,
                    webUrl = "https://web.whatsapp.com",
                    profileId = "web_whatsapp_test",
                    desktopMode = true
                )
            )
            assertTrue(id > 0)
            repo.recordLaunch(id)
            val saved = repo.getCloneById(id)
            assertNotNull(saved)
            assertEquals(1, saved?.launchCount)
            assertEquals("Business #2", saved?.cloneLabel)
            val list = repo.allClones.first()
            assertEquals(1, list.size)
            repo.removeClone(id)
            assertEquals(0, repo.allClones.first().size)
        } finally {
            db.close()
        }
    }
}
