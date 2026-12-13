package farmacia.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Solo comprueba que la actividad abre sin errores; no depende de lo que muestre la pantalla. */
@RunWith(RobolectricTestRunner::class)
class ArranqueTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `la app abre sin errores`() {
        compose.waitForIdle()
        assertNotNull(compose.activity)
    }
}
