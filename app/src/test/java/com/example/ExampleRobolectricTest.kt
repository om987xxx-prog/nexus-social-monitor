package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiConfig
import com.example.ai.NexusAiService
import com.example.data.OfflineLearningBank
import com.example.viewmodel.CheckUiState
import com.example.viewmodel.NexusTab
import com.example.viewmodel.NexusViewModel
import com.example.viewmodel.SupportPanel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches NEXUS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NEXUS", appName)
    }

    @Test
    fun `offline learning bank includes all 10 safety topics and valid quiz options`() {
        assertEquals(10, OfflineLearningBank.topics.size)
        assertTrue(OfflineLearningBank.offlineQuestions.size >= 10)
        OfflineLearningBank.offlineQuestions.forEach { q ->
            assertEquals(3, q.options.size)
            assertTrue(q.correctIndex in 0..2)
            assertTrue(q.explanation.isNotBlank())
        }
        assertTrue(OfflineLearningBank.trustedAdults.isNotEmpty())
        assertTrue(OfflineLearningBank.safetyGuides.isNotEmpty())
    }

    @Test
    fun `check and rewrite reject empty input cleanly`() = runBlocking {
        val service = NexusAiService()
        val checkResult = service.checkMessage("   ")
        assertTrue(checkResult.isFailure)

        val rewriteResult = service.rewriteMessage("", com.example.ai.RewriteStyle.KINDER)
        assertTrue(rewriteResult.isFailure)
    }

    @Test
    fun `navigation preserves check input and quiz works offline`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = NexusViewModel(app)

        vm.updateCheckInput("Hey, is this message okay?")
        vm.selectTab(NexusTab.LEARN)
        assertEquals("Hey, is this message okay?", vm.uiState.value.checkInput)

        val firstQ = vm.uiState.value.questions.first()
        vm.selectQuizAnswer(firstQ.correctIndex)
        assertEquals(1, vm.uiState.value.quizScore)

        vm.selectTab(NexusTab.CHECK)
        vm.clearCheck()
        vm.submitCheckMessage()
        assertTrue(vm.uiState.value.checkState is CheckUiState.Error)

        vm.selectTab(NexusTab.SUPPORT)
        vm.setSupportPanel(SupportPanel.BREATHING)
        assertEquals(SupportPanel.BREATHING, vm.uiState.value.supportPanel)
        assertFalse(AiConfig.getApiKey().contains("sk-"))
    }
}
