package com.example

import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.CachedLiveRate
import com.example.data.CraftsmanSettings
import com.example.data.GoalMetricMode
import com.example.data.KafinetOrderStatus
import com.example.data.LiveExchangeRateService
import com.example.data.PaymentEntry
import com.example.data.PersonalAccount
import com.example.data.PersonalAccountType
import com.example.data.PersonalCategory
import com.example.data.PersonalEntryType
import com.example.data.PersonalFinanceEntry
import com.example.data.PersonalPurchaseGoal
import com.example.data.WorkLogEntry
import com.example.engine.DueMaturityStatus
import com.example.engine.InvoiceLineItem
import com.example.engine.OfflineBrainArchive
import com.example.engine.PersonalFinanceAnalytics
import com.example.engine.TileLayoutEngine
import com.example.kafinet.KafinetServiceCatalog
import com.example.mlmvpn.MlmConfigParser
import com.example.mlmvpn.MlmEngineType
import com.example.model.AxisAlignment
import com.example.model.LayingPattern
import com.example.model.TileProjectInput
import com.example.util.JalaliCalendar
import com.example.util.PasswordHasher
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.AiAdvisorMessage
import com.example.viewmodel.GoalPacingStatus
import com.example.viewmodel.PersonalFinanceUiState
import com.example.viewmodel.PersonalFinanceViewModel
import com.example.vpn.GeoSplitClassifier
import com.example.vpn.IpPacketCodec
import com.example.vpn.RouteTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun exactFitRoom_zeroGrout_producesZeroCuts() {
    val input =
      TileProjectInput(
        roomLengthMm = 3000.0,
        roomWidthMm = 2400.0,
        tileLengthMm = 600.0,
        tileWidthMm = 600.0,
        groutMm = 0.0,
      )
    val plan = TileLayoutEngine.optimize(input).activePlan

    assertEquals(20, plan.fullTileCount)
    assertEquals(0, plan.cutPieceCount)
    assertEquals(20, plan.exactPhysicalTilesNeeded)
    assertEquals(0, plan.sliverPieceCount)
  }

  @Test
  fun sliverCornerRoom_autoOptimizerAvoidsSliversByCentering() {
    val input =
      TileProjectInput(
        roomLengthMm = 3050.0,
        roomWidthMm = 2450.0,
        tileLengthMm = 600.0,
        tileWidthMm = 600.0,
        groutMm = 2.0,
      )
    val plan = TileLayoutEngine.optimize(input).activePlan

    assertEquals(0, plan.sliverPieceCount)
    assertTrue(
      plan.alignmentX == AxisAlignment.CENTER_JOINT ||
        plan.alignmentX == AxisAlignment.CENTER_TILE
    )
    assertTrue(
      plan.alignmentY == AxisAlignment.CENTER_JOINT ||
        plan.alignmentY == AxisAlignment.CENTER_TILE
    )
  }

  @Test
  fun groutSpacing_isStrictlyInvariantAcrossAllAdjacentTilesAndPatterns() {
    val grout = 3.5
    for (pattern in LayingPattern.entries) {
      val input =
        TileProjectInput(
          roomLengthMm = 4200.0,
          roomWidthMm = 3400.0,
          tileLengthMm = 600.0,
          tileWidthMm = 300.0,
          groutMm = grout,
          pattern = pattern,
        )
      val plan = TileLayoutEngine.optimize(input).activePlan

      val byRow = plan.tiles.groupBy { it.row }
      for ((_, rowTiles) in byRow) {
        val sorted = rowTiles.sortedBy { it.xMm }
        for (i in 0 until sorted.size - 1) {
          val gapX = sorted[i + 1].xMm - (sorted[i].xMm + sorted[i].widthMm)
          assertEquals("Horizontal grout mismatch in $pattern", grout, gapX, 1e-6)
        }
      }

      val sortedRows = byRow.keys.sorted()
      for (i in 0 until sortedRows.size - 1) {
        val lower = byRow[sortedRows[i]]!!.first()
        val upper = byRow[sortedRows[i + 1]]!!.first()
        val gapY = upper.yMm - (lower.yMm + lower.heightMm)
        assertEquals("Vertical grout mismatch in $pattern", grout, gapY, 1e-6)
      }
    }
  }

  @Test
  fun jalaliCalendar_bidirectionalConversionMatchesKnownDates() {
    val nowruz = JalaliCalendar.fromGregorian(2026, 3, 21)
    assertEquals(1405, nowruz.jYear)
    assertEquals(1, nowruz.jMonth)
    assertEquals(1, nowruz.jDay)
    assertEquals("1405/01/01", nowruz.jalaliStr)
    assertEquals("2026-03-21", nowruz.dateIso)

    val roundTrip = JalaliCalendar.fromJalali(1405, 9, 25)
    assertEquals(2026, roundTrip.gYear)
    assertEquals(12, roundTrip.gMonth)
    assertEquals(16, roundTrip.gDay)
    assertEquals("2026-12-16", roundTrip.dateIso)

    assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
    assertEquals(30, JalaliCalendar.jalaliMonthLength(1403, 12))
    assertFalse(JalaliCalendar.isJalaliLeapYear(1404))
    assertEquals(29, JalaliCalendar.jalaliMonthLength(1404, 12))
  }

  @Test
  fun passwordHasher_verifiesDefaultAdminAndCustomPasswords() {
    val adminHash = PasswordHasher.defaultAdminHash()
    assertTrue(PasswordHasher.verifyPassword("admin", adminHash))
    assertFalse(PasswordHasher.verifyPassword("wrong", adminHash))

    val customHash = PasswordHasher.hashPassword("Mozaik#2026")
    assertTrue(PasswordHasher.verifyPassword("Mozaik#2026", customHash))
    assertFalse(PasswordHasher.verifyPassword("admin", customHash))
  }

  @Test
  fun liraAccounting_computesDualCurrencyWithLiveRateAndHolidayZeroing() {
    val state =
      AccountUiState(
        isLoading = false,
        settings = CraftsmanSettings(autoLiveRateEnabled = true, liraRateToman = 2000L),
        cachedLiveRate = CachedLiveRate(liraRateToman = 2500L),
        workLogs =
          listOf(
            WorkLogEntry(
              id = "w1",
              dateIso = "2026-12-15",
              jalaliDateStr = "1405/09/24",
              worked = true,
              wageLira = 1000.0,
              bonusLira = 200.0,
              areaSqM = 25.0,
            ),
            WorkLogEntry(
              id = "w2",
              dateIso = "2026-12-16",
              jalaliDateStr = "1405/09/25",
              worked = false,
              wageLira = 999.0,
            ),
          ),
        payments =
          listOf(
            PaymentEntry(
              id = "p1",
              dateIso = "2026-12-16",
              jalaliDateStr = "1405/09/25",
              craftsmanName = "استاد",
              amountLira = 400.0,
              amountToman = 1000000L,
              liraRateAtDate = 2500L,
            )
          ),
      )

    assertEquals(2500L, state.effectiveLiraRateToman)
    assertEquals(1200.0, state.totalEarnedLira, 1e-6)
    assertEquals(400.0, state.totalReceivedLira, 1e-6)
    assertEquals(800.0, state.netBalanceLira, 1e-6)
    assertEquals(2_000_000L, state.netBalanceToman)
    assertEquals(1, state.totalWorkedDays)
    assertEquals(1, state.totalOffDays)
    assertEquals(25.0, state.totalAreaSqM, 1e-6)
  }

  @Test
  fun liveRateParsers_extractTgjuRialsAndAlanchandBuyPricesAccurately() {
    assertEquals("https://www.tgju.org/profile/price_try", LiveExchangeRateService.TGJU_TRY_URL)
    assertEquals("https://alanchand.com/currencies-price/try", LiveExchangeRateService.ALANCHAND_TRY_URL)

    val tgjuHtml =
      """<tr><td>قیمت خرید</td><td><span>۲۴,۸۵۰</span></td></tr><span data-col="info.last_trade.PDrCotVal">۲۵,۱۰۰</span> ریال"""
    assertEquals(2485L, LiveExchangeRateService.parseTgjuHtmlToToman(tgjuHtml))

    val alanchandHtml =
      """<div class="sell">2,540 تومان</div><div>قیمت خرید <span>2,495 تومان</span></div>"""
    assertEquals(2495L, LiveExchangeRateService.parseAlanchandHtmlToToman(alanchandHtml))
  }

  @Test
  fun targetFundProgress_calculates90DayCountdownAndPacingStatus() {
    val settings =
      CraftsmanSettings(
        savingsGoalLira = 90_000.0,
        targetCycleDays = 90,
        autoCalcGoalDays = false,
        cycleStartDateIso = "2026-09-01",
        defaultDailyWageLira = 1_500.0,
        goalMetricMode = GoalMetricMode.BALANCE.code,
      )
    // Day 30 of 90 (33.3% time elapsed), current balance = 45,000 TRY (50% money) -> AHEAD
    val aheadState =
      AccountUiState(
        isLoading = false,
        settings = settings,
        workLogs =
          listOf(
            WorkLogEntry(
              id = "w1",
              dateIso = "2026-09-15",
              jalaliDateStr = "1405/06/24",
              worked = true,
              wageLira = 45_000.0,
            )
          ),
      )
    val aheadProgress = aheadState.computeTargetFundProgress("2026-10-01")
    assertEquals(30, aheadProgress.daysElapsed)
    assertEquals(60, aheadProgress.daysRemaining)
    assertEquals(45_000.0, aheadProgress.remainingLira, 1e-6)
    assertEquals(750.0, aheadProgress.requiredDailyLira, 1e-6)
    assertEquals(30, aheadProgress.estimatedWorkDaysLeft)
    assertEquals(GoalPacingStatus.AHEAD, aheadProgress.pacingStatus)

    // When balance reaches 90,000 TRY -> REACHED
    val reachedState =
      aheadState.copy(
        workLogs =
          listOf(
            WorkLogEntry(
              id = "w2",
              dateIso = "2026-09-20",
              jalaliDateStr = "1405/06/29",
              worked = true,
              wageLira = 92_000.0,
            )
          )
      )
    val reachedProgress = reachedState.computeTargetFundProgress("2026-10-01")
    assertEquals(0.0, reachedProgress.remainingLira, 1e-6)
    assertEquals(GoalPacingStatus.REACHED, reachedProgress.pacingStatus)
  }

  @Test
  fun targetFundProgress_autoDividesGoalByDefaultWageAndIntegratesWorkAndHolidays() {
    val settings =
      CraftsmanSettings(
        savingsGoalLira = 100_000.0,
        defaultDailyWageLira = 1_000.0,
        autoCalcGoalDays = true,
        cycleStartDateIso = "2026-10-01",
        goalMetricMode = GoalMetricMode.BALANCE.code,
      )

    // Initial state: 100,000 / 1,000 = 100 work days required
    val initialState = AccountUiState(isLoading = false, settings = settings)
    val initialProgress = initialState.computeTargetFundProgress("2026-10-01")
    assertEquals(100, initialProgress.totalWorkDaysForGoal)
    assertEquals(100, initialProgress.estimatedWorkDaysLeft)
    assertEquals(100, initialProgress.cycleDays)
    assertEquals(0, initialProgress.workedDaysInCycle)
    assertEquals(0, initialProgress.offDaysInCycle)

    // After 5 work days (5,000 TRY) and 2 holidays (0 TRY)
    val logs =
      (1..5).map { idx ->
        WorkLogEntry(
          id = "w$idx",
          dateIso = "2026-10-0$idx",
          worked = true,
          wageLira = 1_000.0,
        )
      } +
        listOf(
          WorkLogEntry(id = "h1", dateIso = "2026-10-06", worked = false, wageLira = 0.0),
          WorkLogEntry(id = "h2", dateIso = "2026-10-07", worked = false, wageLira = 0.0),
        )

    val activeState = AccountUiState(isLoading = false, settings = settings, workLogs = logs)
    val activeProgress = activeState.computeTargetFundProgress("2026-10-07")
    assertEquals(100, activeProgress.totalWorkDaysForGoal)
    assertEquals(5, activeProgress.workedDaysInCycle)
    assertEquals(2, activeProgress.offDaysInCycle)
    assertEquals(95_000.0, activeProgress.remainingLira, 1e-6)
    assertEquals(95, activeProgress.estimatedWorkDaysLeft)
    // Holidays extend calendar end window while preserving required work days
    assertEquals(102, activeProgress.cycleDays)
  }

  @Test
  fun liveMarketParsers_extractTgjuAndAlanchandUsdAndGold18() {
    val tgjuUsdHtml = """<span data-col="info.last_trade.PDrCotVal">۸۹۲,۵۰۰</span> ریال"""
    assertEquals(89_250L, LiveExchangeRateService.parseTgjuUsdToToman(tgjuUsdHtml))

    val tgjuGoldHtml = """<span data-col="info.last_trade.PDrCotVal">۶۵,۴۰۰,۰۰۰</span> ریال"""
    assertEquals(6_540_000L, LiveExchangeRateService.parseTgjuGold18ToToman(tgjuGoldHtml))

    val alanUsdHtml = """<div class="currency-price">89,500 تومان</div>"""
    assertEquals(89_500L, LiveExchangeRateService.parseAlanchandUsdToToman(alanUsdHtml))

    val alanGoldHtml = """<span>طلای 18 عیار</span><strong class="gold-price">6,580,000</strong>"""
    assertEquals(6_580_000L, LiveExchangeRateService.parseAlanchandGold18ToToman(alanGoldHtml))
  }

  @Test
  fun mlmConfigParser_parsesUrisAndWireGuardIniAndBuildsJson() {
    val raw =
      """
      vless://11111111-2222-4333-8444-555555555555@de.mlmvpn.net:443?security=reality&sni=cdn.mlm.net#Germany-Reality
      trojan://pass123@tr.mlmvpn.net:8443?type=ws&sni=ws.mlm.net#Turkey-WS
      masque://token@us.mlmvpn.net:443?sni=us.mlm.net#USA-MASQUE
      """.trimIndent()
    val parsed = MlmConfigParser.parseAnyConfigInput(raw, source = "STUDIO")
    assertEquals(3, parsed.size)
    assertEquals("VLESS", parsed[0].protocol)
    assertEquals(MlmEngineType.XRAY_REALITY.code, parsed[0].engineType)
    assertEquals("DE", parsed[0].country)
    assertEquals("TROJAN", parsed[1].protocol)
    assertEquals(MlmEngineType.FLUX_RACER.code, parsed[1].engineType)
    assertEquals("TR", parsed[1].country)
    assertEquals("MASQUE", parsed[2].protocol)

    val wgIni =
      """
      [Interface]
      PrivateKey = abc
      [Peer]
      PublicKey = xyz
      Endpoint = 162.159.192.1:2408
      """.trimIndent()
    val wgParsed = MlmConfigParser.parseAnyConfigInput(wgIni)
    assertEquals(1, wgParsed.size)
    assertEquals("WIREGUARD", wgParsed[0].protocol)
    assertEquals(2408, wgParsed[0].port)
  }

  @Test
  fun personalFinanceAnalytics_computesIsolatedNetWorthAndGoalOptimization() {
    val entries =
      listOf(
        PersonalFinanceEntry(
          id = "p1",
          entryType = PersonalEntryType.BALANCE_IN.code,
          title = "موجودی کارت شخصی",
          amountToman = 30_000_000L,
          dateIso = "2026-12-01",
        ),
        PersonalFinanceEntry(
          id = "p2",
          entryType = PersonalEntryType.EXPENSE.code,
          title = "هزینه تفریح و کافی‌شاپ",
          category = PersonalCategory.LEISURE.code,
          amountToman = 10_000_000L,
          dateIso = "2026-12-05",
        ),
        PersonalFinanceEntry(
          id = "p3",
          entryType = PersonalEntryType.EXPENSE.code,
          title = "اجاره خانه",
          category = PersonalCategory.HOUSING.code,
          amountToman = 5_000_000L,
          dateIso = "2026-12-06",
        ),
        PersonalFinanceEntry(
          id = "p4",
          entryType = PersonalEntryType.DEBT.code,
          title = "قرض",
          amountToman = 4_000_000L,
          settled = false,
          dateIso = "2026-12-07",
        ),
        PersonalFinanceEntry(
          id = "p5",
          entryType = PersonalEntryType.RECEIVABLE.code,
          title = "طلب از دوست",
          amountToman = 6_000_000L,
          settled = false,
          dateIso = "2026-12-08",
        ),
      )

    val fridgeGoal =
      PersonalPurchaseGoal(
        id = "g1",
        title = "خرید یخچال",
        targetToman = 45_000_000L,
        savedToman = 15_000_000L,
      )

    val summary = PersonalFinanceAnalytics.analyze(entries, listOf(fridgeGoal))
    // Cash = 30M inflow - (10M + 5M expenses) = 15M
    assertEquals(15_000_000L, summary.cashAvailableToman)
    assertEquals(4_000_000L, summary.openDebtToman)
    assertEquals(6_000_000L, summary.openReceivableToman)
    // NetWorth = 15M + 6M - 4M = 17M
    assertEquals(17_000_000L, summary.netWorthToman)
    // Reducible potential = 30% of 10M LEISURE = 3M (HOUSING is non-reducible)
    assertEquals(3_000_000L, summary.reducibleSavingsPotentialToman)
    assertEquals(1, summary.goalProjections.size)
    val proj = summary.goalProjections.first()
    assertEquals(30_000_000L, proj.remainingToman)
    assertTrue(proj.estimatedMonthsWithOptimization!! < proj.estimatedMonthsAtCurrentPace!!)
  }

  @Test
  fun kafinetServiceCatalog_hasServicesAndValidStatuses() {
    assertTrue(KafinetServiceCatalog.services.size >= 8)
    assertTrue(KafinetServiceCatalog.services.any { it.id == "sana_register" })
    assertEquals(KafinetOrderStatus.COMPLETED, KafinetOrderStatus.fromCode("completed"))
    assertEquals(KafinetOrderStatus.PENDING, KafinetOrderStatus.fromCode("unknown"))
  }

  @Test
  fun offlineBrainArchive_extractsMemoryTagsAndGeneratesOfflineLawyerAndFriendReplies() {
    val rawAiOutput =
      """
      حتماً رفیق! اول چک صیادی رو استعلام بگیر و قبل از تحویل کار ثبت کن.
      [MEMORY|LEGAL_MATTER|طلب کارفرمای پروژه سعادت‌آباد|چک ۵۰ میلیونی بدون ثبت صیاد معوق مانده]
      [MEMORY|TRAIT|اولویت مالی|حساس به نقدینگی سریع و تسویه بدهی‌ها]
      """.trimIndent()

    val extracted = OfflineBrainArchive.extractAndStripMemoryTags(rawAiOutput)
    assertFalse(extracted.cleanReply.contains("[MEMORY|"))
    assertTrue(extracted.cleanReply.contains("چک صیادی"))
    assertEquals(2, extracted.learnedNotes.size)
    assertEquals(AiMemoryCategory.LEGAL_MATTER.code, extracted.learnedNotes[0].category)
    assertEquals("AI_LEARNED", extracted.learnedNotes[0].source)
    assertEquals("طلب کارفرمای پروژه سعادت‌آباد", extracted.learnedNotes[0].title)

    val memories = extracted.learnedNotes
    val lawyerReply =
      OfflineBrainArchive.generateOfflineReply(
        question = "چک برگشتی و صیادی دارم چکار کنم؟",
        mode = AiConsultationMode.IRANIAN_LAWYER,
        accountState = AccountUiState(isLoading = false),
        personalState = PersonalFinanceUiState(),
        memories = memories,
        liveMarket = CachedLiveRate(liraRateToman = 2500L),
        isTr = false,
      )
    assertTrue(lawyerReply.contains("ماده ۲۳"))
    assertTrue(lawyerReply.contains("طلب کارفرمای پروژه سعادت‌آباد"))

    val friendReply =
      OfflineBrainArchive.generateOfflineReply(
        question = "این ماه چقدر جای پس‌انداز دارم؟",
        mode = AiConsultationMode.FRIEND_COACH,
        accountState = AccountUiState(isLoading = false),
        personalState = PersonalFinanceUiState(),
        memories = memories,
        liveMarket = CachedLiveRate(liraRateToman = 2500L),
        isTr = false,
      )
    assertTrue(friendReply.contains("اولویت مالی"))
  }

  @Test
  fun geoSplitClassifier_andIpPacketCodec_classifyDnsSniHttpAndRoundtripPackets() {
    // 1. Domain & IP classification
    assertEquals(RouteTarget.DOMESTIC_IR, GeoSplitClassifier.classifyHost("app.kafineteiran.com"))
    assertEquals(RouteTarget.DOMESTIC_IR, GeoSplitClassifier.classifyHost("www.tgju.org"))
    assertEquals(RouteTarget.DOMESTIC_IR, GeoSplitClassifier.classifyHost("alanchand.com"))
    assertEquals(
      RouteTarget.GLOBAL_AI,
      GeoSplitClassifier.classifyHost("generativelanguage.googleapis.com"),
    )
    assertTrue(GeoSplitClassifier.isIranianIpString("185.143.233.120"))
    assertFalse(GeoSplitClassifier.isIranianIpString("8.8.8.8"))

    // 2. UDP IPv4 + DNS query roundtrip & A-record correlation
    // Minimal DNS query for tgju.org
    val dnsQuery =
      byteArrayOf(
        0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        4, 't'.code.toByte(), 'g'.code.toByte(), 'j'.code.toByte(), 'u'.code.toByte(),
        3, 'o'.code.toByte(), 'r'.code.toByte(), 'g'.code.toByte(),
        0, 0x00, 0x01, 0x00, 0x01,
      )
    val srcIp = GeoSplitClassifier.bytesToInt(byteArrayOf(10, 8, 0, 2))
    val dstIp = GeoSplitClassifier.bytesToInt(byteArrayOf(8, 8, 8, 8))
    val udpPacket = IpPacketCodec.buildUdpIpv4Packet(srcIp, dstIp, 51234, 53, dnsQuery)
    val parsedIp = IpPacketCodec.parseIpv4Header(udpPacket, udpPacket.size)
    assertNotNull(parsedIp)
    val parsedUdp = IpPacketCodec.parseUdpHeader(udpPacket, parsedIp!!)
    assertNotNull(parsedUdp)
    assertEquals(53, parsedUdp!!.dstPort)
    val extractedDomain =
      IpPacketCodec.extractDnsQueryDomain(
        udpPacket.copyOfRange(parsedUdp.payloadOffset, parsedUdp.payloadOffset + parsedUdp.payloadLength)
      )
    assertEquals("tgju.org", extractedDomain)

    // Correlate DNS response IP for an unknown edge IP -> should resolve to DOMESTIC_IR for tgju.org
    val syntheticIrIp = GeoSplitClassifier.bytesToInt(byteArrayOf(198.toByte(), 51, 100, 25))
    GeoSplitClassifier.cacheDnsResolution("tgju.org", listOf(syntheticIrIp))
    val resolvedGeo = GeoSplitClassifier.classifyDestination(syntheticIrIp)
    assertEquals(RouteTarget.DOMESTIC_IR, resolvedGeo.target)
    assertEquals("tgju.org", resolvedGeo.matchedHost)

    // 3. HTTP Host + TCP header roundtrip
    val httpBytes = "GET / HTTP/1.1\r\nHost: www.tgju.org:443\r\n\r\n".toByteArray(Charsets.US_ASCII)
    val tcpPacket =
      IpPacketCodec.buildTcpIpv4Packet(
        srcIp = srcIp,
        dstIp = dstIp,
        srcPort = 44444,
        dstPort = 80,
        seqNum = 100L,
        ackNum = 1L,
        flags = IpPacketCodec.TCP_PSH or IpPacketCodec.TCP_ACK,
        payload = httpBytes,
      )
    val tcpIpHdr = IpPacketCodec.parseIpv4Header(tcpPacket, tcpPacket.size)!!
    val parsedTcp = IpPacketCodec.parseTcpHeader(tcpPacket, tcpIpHdr)!!
    assertEquals(80, parsedTcp.dstPort)
    assertEquals(
      "www.tgju.org",
      IpPacketCodec.extractHttpHost(tcpPacket, parsedTcp.payloadOffset, parsedTcp.payloadLength),
    )

    // 4. TLS ClientHello SNI extraction
    val hostBytes = "generativelanguage.googleapis.com".toByteArray(Charsets.US_ASCII)
    val sniExtLen = 5 + hostBytes.size
    val totalExtEntryLen = 4 + sniExtLen
    val clientHello = ByteArray(5 + 4 + 2 + 32 + 1 + 2 + 2 + 1 + 1 + 2 + totalExtEntryLen)
    var p = 0
    clientHello[p++] = 0x16
    clientHello[p++] = 0x03
    clientHello[p++] = 0x01
    p += 2
    clientHello[p++] = 0x01 // ClientHello
    p += 3 + 2 + 32
    clientHello[p++] = 0 // session id len
    clientHello[p++] = 0
    clientHello[p++] = 2 // cipher len
    p += 2
    clientHello[p++] = 1 // comp len
    clientHello[p++] = 0
    clientHello[p++] = (totalExtEntryLen ushr 8).toByte()
    clientHello[p++] = totalExtEntryLen.toByte()
    clientHello[p++] = 0x00
    clientHello[p++] = 0x00 // SNI ext type
    clientHello[p++] = (sniExtLen ushr 8).toByte()
    clientHello[p++] = sniExtLen.toByte()
    val listLen = 3 + hostBytes.size
    clientHello[p++] = (listLen ushr 8).toByte()
    clientHello[p++] = listLen.toByte()
    clientHello[p++] = 0x00 // host_name
    clientHello[p++] = (hostBytes.size ushr 8).toByte()
    clientHello[p++] = hostBytes.size.toByte()
    System.arraycopy(hostBytes, 0, clientHello, p, hostBytes.size)
    assertEquals(
      "generativelanguage.googleapis.com",
      IpPacketCodec.extractTlsSni(clientHello),
    )
  }

  @Test
  fun commercialAccounting_computesMultiAccountTransfersSubLedgersAndDueAging() {
    val bankAcc =
      PersonalAccount(
        id = "acc_bank",
        name = "کارت ملت",
        accountType = PersonalAccountType.BANK.code,
        openingBalanceToman = 10_000_000L,
        isDefault = true,
      )
    val cashVault =
      PersonalAccount(
        id = "acc_cash",
        name = "صندوق نقد",
        accountType = PersonalAccountType.CASH.code,
        openingBalanceToman = 2_000_000L,
        isDefault = false,
      )

    val entries =
      listOf(
        PersonalFinanceEntry(
          id = "e1",
          entryType = PersonalEntryType.BALANCE_IN.code,
          title = "فروش نقدی پروژه",
          category = PersonalCategory.BUSINESS_SALE.code,
          amountToman = 8_000_000L,
          accountId = "acc_bank",
          counterparty = "حاج رضا",
          dateIso = "2026-12-10",
        ),
        PersonalFinanceEntry(
          id = "e2",
          entryType = PersonalEntryType.TRANSFER.code,
          title = "شارژ صندوق نقد",
          category = PersonalCategory.OTHER.code,
          amountToman = 3_000_000L,
          accountId = "acc_bank",
          toAccountId = "acc_cash",
          dateIso = "2026-12-11",
        ),
        PersonalFinanceEntry(
          id = "e3",
          entryType = PersonalEntryType.DEBT.code,
          title = "چک خرید ابزار",
          category = PersonalCategory.EQUIPMENT.code,
          amountToman = 4_000_000L,
          accountId = "acc_bank",
          counterparty = "ابزارفروشی البرز",
          dueDateIso = "2026-12-14", // overdue relative to 2026-12-17
          settled = false,
          dateIso = "2026-12-01",
        ),
        PersonalFinanceEntry(
          id = "e4",
          entryType = PersonalEntryType.RECEIVABLE.code,
          title = "طلب باقی‌مانده",
          category = PersonalCategory.BUSINESS_SALE.code,
          amountToman = 5_000_000L,
          accountId = "acc_cash",
          counterparty = "حاج رضا",
          dueDateIso = "2026-12-20", // due soon (3 days)
          settled = false,
          dateIso = "2026-12-12",
        ),
      )

    val summary =
      PersonalFinanceAnalytics.analyze(
        entries = entries,
        goals = emptyList(),
        accounts = listOf(bankAcc, cashVault),
        todayIso = "2026-12-17",
      )

    // Total opening (12M) + inflow (8M) = 20M (transfer does not inflate/deflate cash!)
    assertEquals(20_000_000L, summary.cashAvailableToman)
    assertEquals(3_000_000L, summary.transferVolumeToman)

    val bankSummary = summary.accountsBreakdown.first { it.account.id == "acc_bank" }
    val cashSummary = summary.accountsBreakdown.first { it.account.id == "acc_cash" }
    // Bank = 10M + 8M - 3M transfer = 15M
    assertEquals(15_000_000L, bankSummary.computedBalanceToman)
    // Cash = 2M + 3M transfer = 5M
    assertEquals(5_000_000L, cashSummary.computedBalanceToman)

    // Counterparty sub-ledger checks
    val alborz = summary.partyLedger.first { it.counterparty == "ابزارفروشی البرز" }
    assertEquals(4_000_000L, alborz.openDebtToman)
    val reza = summary.partyLedger.first { it.counterparty == "حاج رضا" }
    assertEquals(5_000_000L, reza.openReceivableToman)

    // Due-date aging checks
    assertEquals(1, summary.overdueCount)
    assertEquals(1, summary.dueSoonCount)
    assertEquals(DueMaturityStatus.OVERDUE, summary.dueAlerts[0].status)
    assertEquals(DueMaturityStatus.DUE_SOON, summary.dueAlerts[1].status)
    assertEquals(100, summary.savingsRatePercent)
  }

  @Test
  fun personalFinanceAnalytics_monthlyBudgetsCsvAndInvoice_computesAccurately() {
    val entries =
      listOf(
        PersonalFinanceEntry(
          id = "exp_food_1",
          entryType = PersonalEntryType.EXPENSE.code,
          title = "خرید مواد غذایی",
          category = PersonalCategory.FOOD.code,
          amountToman = 3_500_000L,
          dateIso = "2026-12-05",
        ),
        PersonalFinanceEntry(
          id = "exp_food_2",
          entryType = PersonalEntryType.EXPENSE.code,
          title = "میوه و نان",
          category = PersonalCategory.FOOD.code,
          amountToman = 2_000_000L,
          dateIso = "2026-12-12",
        ),
        PersonalFinanceEntry(
          id = "exp_old_month",
          entryType = PersonalEntryType.EXPENSE.code,
          title = "خرید ماه قبل",
          category = PersonalCategory.FOOD.code,
          amountToman = 9_000_000L,
          dateIso = "2026-11-20",
        ),
      )

    val summary =
      PersonalFinanceAnalytics.analyze(
        entries = entries,
        goals = emptyList(),
        todayIso = "2026-12-18",
        categoryBudgets = mapOf(PersonalCategory.FOOD.code to 5_000_000L, PersonalCategory.TRANSPORT.code to 2_000_000L),
      )

    assertEquals(1, summary.exceededBudgetCount)
    val foodBudget = summary.budgetStatuses.first { it.category == PersonalCategory.FOOD }
    assertEquals(5_500_000L, foodBudget.spentThisMonthToman)
    assertEquals(-500_000L, foodBudget.remainingToman)
    assertTrue(foodBudget.isOverBudget)

    val csv = PersonalFinanceAnalytics.exportEntriesToCsv(entries)
    assertTrue(csv.contains("DateISO,JalaliDate,Type"))
    assertTrue(csv.contains("خرید مواد غذایی"))

    val invoice =
      PersonalFinanceAnalytics.formatOfficialInvoice(
        invoiceNo = "77",
        customerName = "شرکت ساختمانی آریا",
        items = listOf(InvoiceLineItem(title = "نصب موزائیک", qty = 100.0, unitPriceToman = 200_000L)),
        taxPercent = 10,
        discountToman = 1_000_000L,
        liraRate = 2_500L,
        isTr = false,
      )
    assertTrue(invoice.contains("21,000,000"))
    assertTrue(invoice.contains("شرکت ساختمانی آریا"))
  }

  @Test
  fun personalFinanceAnalytics_workProjectEfficiencyAndCsvExport_computesTryPerSqm() {
    val logs =
      listOf(
        WorkLogEntry(id = "w1", dateIso = "2026-12-10", worked = true, projectTitle = "برج البرز", areaSqM = 40.0, wageLira = 2_000.0),
        WorkLogEntry(id = "w2", dateIso = "2026-12-11", worked = true, projectTitle = "برج البرز", areaSqM = 60.0, wageLira = 2_500.0),
      )
    val projects = PersonalFinanceAnalytics.analyzeWorkProjects(logs, liraRate = 2_500L)
    assertEquals(1, projects.size)
    assertEquals("برج البرز", projects[0].projectTitle)
    assertEquals(100.0, projects[0].totalAreaSqM, 0.01)
    assertEquals(4_500.0, projects[0].totalEarnedLira, 0.01)
    assertEquals(45.0, projects[0].liraPerSqm, 0.01)

    val csv = PersonalFinanceAnalytics.exportWorkLedgerToCsv(logs, emptyList(), liraRate = 2_500L)
    assertTrue(csv.contains("Kind,DateISO"))
    assertTrue(csv.contains("برج البرز"))
  }

  @Test
  fun personalFinanceViewModel_normalizeAlternatingSyncedHistory_preventsConsecutiveSameRoles() {
    val messy =
      listOf(
        AiAdvisorMessage(id = "0", isFromUser = false, text = "leading model", status = "SYNCED"),
        AiAdvisorMessage(id = "1", isFromUser = true, text = "u1", status = "SYNCED"),
        AiAdvisorMessage(id = "2", isFromUser = true, text = "u2", status = "SYNCED"),
        AiAdvisorMessage(id = "3", isFromUser = false, text = "offline", status = "OFFLINE_DRAFT"),
        AiAdvisorMessage(id = "4", isFromUser = false, text = "m2", status = "SYNCED"),
        AiAdvisorMessage(id = "5", isFromUser = false, text = "m_dup", status = "SYNCED"),
        AiAdvisorMessage(id = "6", isFromUser = true, text = "trailing_u", status = "SYNCED"),
      )
    val normalized = PersonalFinanceViewModel.normalizeAlternatingSyncedHistory(messy)
    assertEquals(2, normalized.size)
    assertTrue(normalized[0].isFromUser)
    assertEquals("u2", normalized[0].text)
    assertFalse(normalized[1].isFromUser)
    assertEquals("m2", normalized[1].text)
  }

  @Test
  fun ipPacketCodec_tcpAckPacket_buildsValidIpAndTcpChecksums() {
    val pkt =
      IpPacketCodec.buildTcpIpv4Packet(
        srcIp = GeoSplitClassifier.bytesToInt(byteArrayOf(142.toByte(), 250.toByte(), 180.toByte(), 14)),
        dstIp = GeoSplitClassifier.bytesToInt(byteArrayOf(10, 120.toByte(), 0, 2)),
        srcPort = 443,
        dstPort = 51000,
        seqNum = 1000L,
        ackNum = 500L,
        flags = IpPacketCodec.TCP_ACK,
      )
    val ip = IpPacketCodec.parseIpv4Header(pkt, pkt.size)
    assertNotNull(ip)
    val parsed = IpPacketCodec.parseTcpHeader(pkt, ip!!)
    assertNotNull(parsed)
    assertEquals(IpPacketCodec.TCP_ACK, parsed!!.flags)
    assertEquals(443, parsed.srcPort)
    assertEquals(51000, parsed.dstPort)
  }
}
