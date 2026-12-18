package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiChatRecord
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.AiTrainingSample
import com.example.data.CachedLiveRate
import com.example.data.PersonalAccount
import com.example.data.PersonalAccountType
import com.example.engine.AiSpecialtyPackId
import com.example.engine.ArchiveSectionId
import com.example.engine.ModelPartId
import com.example.engine.OfflineAiSpecialtyEngine
import com.example.engine.OfflineBrainArchive
import com.example.engine.OfflineModelPartsManager
import com.example.mlmvpn.MlmConfigParser
import com.example.mlmvpn.MlmEngineType
import com.example.mlmvpn.MlmSplitMode
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.PersonalFinanceUiState
import java.nio.charset.StandardCharsets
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `offlineBrainArchive downloads all four sections to local storage`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val statuses =
      OfflineBrainArchive.downloadAllSectionsOffline(
        context = context,
        accountState = AccountUiState(isLoading = false),
        personalState = PersonalFinanceUiState(),
        memories =
          listOf(
            AiMemoryNote(
              id = "m1",
              category = AiMemoryCategory.TAUGHT_RULE.code,
              title = "قانون شخصی",
              content = "همیشه ۱۰ درصد پس‌انداز شود",
            )
          ),
        chatMessages = listOf(AiChatRecord(id = "msg1", role = "USER", text = "سلام رفیق")),
      )

    assertEquals(ArchiveSectionId.entries.size, statuses.size)
    statuses.forEach { st ->
      assertTrue("Expected section ${st.id} to be ready", st.ready)
      assertTrue("Expected section ${st.id} size > 0", st.sizeBytes > 0L)
    }
  }

  @Test
  fun `offlineModelPartsManager downloads parts 1 to 5 and prioritizes trained pairs offline`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val trainingPairs =
        listOf(
          AiTrainingSample(
            id = "t1",
            category = AiMemoryCategory.TAUGHT_RULE.code,
            userPrompt = "اجرت کف‌سازی موزائیک چطور حساب می‌شود؟",
            idealResponse = "ابتدا طول × عرض با ۵ درصد پرت مصالح و بندکشی حساب شود.",
            ruleNote = "قانون اختصاصی کارگاه",
            weight = 5,
            feedbackScore = 1,
            active = true,
          )
        )

      for (part in ModelPartId.entries) {
        val state =
          OfflineModelPartsManager.downloadPart(
            context = context,
            partId = part,
            memories = emptyList(),
            trainingPairs = trainingPairs,
            customSystemRule = "همیشه دقیق و عملی پاسخ بده",
          )
        assertTrue("Expected part ${part.id} to be downloaded", state.isDownloaded)
        assertTrue("Expected part ${part.id} entries > 0", state.entryCount > 0)
      }

      val allStates = OfflineModelPartsManager.inspectPartStates(context)
      assertEquals(5, allStates.count { it.isDownloaded })

      val trainedReply =
        OfflineModelPartsManager.answerOfflineWithTrainedModel(
          context = context,
          query = "اجرت کف‌سازی موزائیک چطور حساب می‌شود؟",
          mode = AiConsultationMode.FRIEND_COACH,
          isTr = false,
          memories = emptyList(),
          trainingPairs = trainingPairs,
          customSystemRule = "همیشه دقیق و عملی پاسخ بده",
          accountState = AccountUiState(isLoading = false),
          personalState = PersonalFinanceUiState(),
          liveMarket = CachedLiveRate(liraRateToman = 2500L),
        )
      assertTrue(trainedReply.contains("پرت مصالح"))
      assertTrue(trainedReply.contains("قانون اختصاصی کارگاه"))

      val removed = OfflineModelPartsManager.removePart(context, ModelPartId.CORE_BASE)
      assertFalse(removed.isDownloaded)
    }

  @Test
  fun `offlineAiSpecialtyEngine downloads searches and removes individual specialty packs`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()

      val downloadedState =
        OfflineAiSpecialtyEngine.downloadPack(context, AiSpecialtyPackId.IRANIAN_LAW_PRO)
      assertTrue(downloadedState.isDownloaded)
      assertTrue(downloadedState.articleCount > 0)
      assertTrue(downloadedState.sizeBytes > 0L)

      val inspected = OfflineAiSpecialtyEngine.inspectPackStates(context)
      val lawState = inspected.first { it.id == AiSpecialtyPackId.IRANIAN_LAW_PRO }
      assertTrue(lawState.isDownloaded)
      assertEquals(downloadedState.articleCount, lawState.articleCount)

      val ragSnippet =
        OfflineAiSpecialtyEngine.buildRagSnippet(
          context = context,
          query = "چک صیادی برگشتی و اجراییه",
          mode = AiConsultationMode.IRANIAN_LAWYER,
          isTr = false,
        )
      assertTrue(ragSnippet.contains("صیاد"))

      val offlineReply =
        OfflineBrainArchive.generateOfflineReply(
          question = "چک صیادی برگشتی دارم",
          mode = AiConsultationMode.IRANIAN_LAWYER,
          accountState = AccountUiState(isLoading = false),
          personalState =
            PersonalFinanceUiState(
              accounts =
                listOf(
                  PersonalAccount(
                    id = "a1",
                    name = "کارت بانک ملی",
                    accountType = PersonalAccountType.BANK.code,
                    openingBalanceToman = 12_000_000L,
                    isDefault = true,
                  )
                )
            ),
          memories = emptyList(),
          liveMarket = CachedLiveRate(liraRateToman = 2500L),
          isTr = false,
          context = context,
        )
      assertTrue(offlineReply.contains("بسته تخصصی دانلودشده روی گوشی"))
      assertTrue(offlineReply.contains("ماده ۲۳"))

      val removed =
        OfflineAiSpecialtyEngine.removePack(context, AiSpecialtyPackId.IRANIAN_LAW_PRO)
      assertFalse(removed.isDownloaded)
    }

  @Test
  fun `mlmConfigParser decodes vmess and base64 subscription bundles`() {
    val vmessJson =
      """{"v":"2","ps":"Finland-WS","add":"fi.mlmvpn.net","port":"443","id":"1111","net":"ws","sni":"fi.mlmvpn.net"}"""
    val vmessUri =
      "vmess://" + Base64.encodeToString(vmessJson.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    val subBundle =
      Base64.encodeToString(
        "$vmessUri\nss://YWVzLTI1Ni1nY206cGFzcw==@nl.mlmvpn.net:8388#Netherlands-SS".toByteArray(StandardCharsets.UTF_8),
        Base64.NO_WRAP,
      )

    val parsed = MlmConfigParser.parseAnyConfigInput(subBundle, source = "SUBSCRIPTION")
    assertEquals(2, parsed.size)
    assertEquals("VMESS", parsed[0].protocol)
    assertEquals("Finland-WS", parsed[0].name)
    assertEquals(MlmEngineType.FLUX_RACER.code, parsed[0].engineType)
    assertEquals("SHADOWSOCKS", parsed[1].protocol)
    assertEquals("NL", parsed[1].country)

    val json =
      MlmConfigParser.buildCustomJsonConfig(
        profile = parsed[0],
        engine = MlmEngineType.XRAY_REALITY,
        splitMode = MlmSplitMode.IRAN_BYPASS,
        customBypassDomains = listOf("app.kafineteiran.com"),
      )
    assertTrue(json.contains("IRAN_BYPASS"))
    assertTrue(json.contains("app.kafineteiran.com"))
  }
}
