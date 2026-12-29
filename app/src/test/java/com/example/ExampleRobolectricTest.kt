package com.example

import android.content.Context
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.core.camera.QrCodeUtils
import com.example.core.common.AppLanguage
import com.example.core.common.createLocalizedContext
import com.example.domain.model.BasketMotionCatalog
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
    fun `app name matches BasketMotion AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BasketMotion AI", appName)
    }

    @Test
    fun `language localization switches to French and Arabic RTL`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val ar = AppLanguage.fromCode("ar")
        assertEquals(LayoutDirection.Rtl, ar.layoutDirection)

        val frCtx = base.createLocalizedContext(AppLanguage.FRENCH)
        val arCtx = base.createLocalizedContext(AppLanguage.ARABIC)
        assertEquals("Coach IA", frCtx.getString(R.string.nav_coach))
        assertTrue(arCtx.getString(R.string.nav_home).isNotBlank())
    }

    @Test
    fun `qr bitmap generator produces valid square matrix bitmap`() {
        val bitmap = QrCodeUtils.generateQrBitmap("BASKETMOTION:TEAM:XYZ789", 128)
        assertNotNull(bitmap)
        assertEquals(128, bitmap!!.width)
        assertEquals(128, bitmap.height)
    }

    @Test
    fun `catalog contains all 9 advanced moves and 10 training programs`() {
        assertEquals(9, BasketMotionCatalog.advancedMoves.size)
        assertEquals(10, BasketMotionCatalog.trainingPrograms.size)
        assertEquals(5, BasketMotionCatalog.positions.size)
    }
}
