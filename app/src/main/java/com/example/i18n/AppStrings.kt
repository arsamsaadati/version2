package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
  PERSIAN("fa", "فارسی", true),
  TURKISH("tr", "Türkçe", false);

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: PERSIAN
  }
}

interface AppStrings {
  val language: AppLanguage
  val appName: String
  val versionBadge: String
  // Sync & Network Status
  val statusOnlineSynced: String
  val statusPendingSync: String
  val statusOfflineSaved: String
  // Live Exchange Rate
  val liveLiraRateTitle: String
  val liveRateAutoLabel: String
  val refreshRateBtn: String
  val fetchingRateLabel: String
  val liveTomanEquivalent: String
  val rateSourceLabel: String
  // Google Auth
  val cloudSyncTitle: String
  val cloudSyncSubtitle: String
  val signInWithGoogle: String
  val googleSignInErrorPrefix: String
  // Craftsman Login & Biometric
  val loginTitle: String
  val loginSubtitle: String
  val usernameLabel: String
  val passwordLabel: String
  val loginButton: String
  val biometricUnlockBtn: String
  val biometricPromptTitle: String
  val biometricPromptSubtitle: String
  val biometricSwitchLabel: String
  val defaultCredHint: String
  val invalidCredentialsError: String
  // Bottom Nav
  val navLayout: String
  val navAccounting: String
  val navReportsAndSite: String
  val navBanks: String
  val navSettings: String
  // Layout Sub-tabs
  val layoutSetupTab: String
  val layoutBlueprintTab: String
  val layoutCutReportTab: String
  // Accounting & Worklog (Worker Lira-first)
  val accountingHeader: String
  val logWorkDayBtn: String
  val logPaymentBtn: String
  val repeatLastDayBtn: String
  val quickSettleBtn: String
  val shareStatementBtn: String
  val quickTodayUnloggedTitle: String
  val quickLogTodayWorkBtn: String
  val quickLogTodayHolidayBtn: String
  val editWorkDayTitle: String
  val editPaymentTitle: String
  val searchLedgerHint: String
  val totalEarnedLabel: String
  val totalReceivedLabel: String
  val netBalanceLabel: String
  val totalAreaWorkedLabel: String
  val statusCreditor: String
  val statusSettled: String
  val statusDebtor: String
  val workedTodayQuestion: String
  val workedYes: String
  val workedNoHoliday: String
  val shiftFullDay: String
  val shiftHalfDay: String
  val shiftOvertime: String
  val selectDateLabel: String
  val selectCraftsmanLabel: String
  val noCraftsmenHint: String
  val dailyWageLiraLabel: String
  val bonusOrDeductionLiraLabel: String
  val dailyAreaSqmLabel: String
  val optionalWorkPhotoBtn: String
  val changeWorkPhotoBtn: String
  val removePhotoBtn: String
  val projectSiteLabel: String
  val noteLabel: String
  val saveLabel: String
  val editLabel: String
  val cancelLabel: String
  val deleteLabel: String
  val filterAll: String
  val filterWorked: String
  val filterHoliday: String
  val filterPayments: String
  val paymentAmountLiraLabel: String
  val paymentAmountTomanLabel: String
  val inputInLiraLabel: String
  val inputInTomanLabel: String
  val paymentMethodLabel: String
  val methodCash: String
  val methodCard: String
  val methodTransfer: String
  val methodLira: String
  val craftsmenBalancesTitle: String
  val workedDaysUnit: String
  val offDaysUnit: String
  val emptyLedgerText: String
  // Target Fund & Stay Countdown
  val targetFundTitle: String
  val targetFundSectionTitle: String
  val savingsGoalLiraLabel: String
  val cycleDaysLabel: String
  val cycleStartDateLabel: String
  val restartCycleTodayBtn: String
  val saveGoalSettingsBtn: String
  val daysRemainingLabel: String
  val daysElapsedLabel: String
  val dayUnit: String
  val remainingToGoalLabel: String
  val requiredDailyPaceLabel: String
  val currentDailyPaceLabel: String
  val estimatedWorkDaysNeededLabel: String
  val pacingAheadLabel: String
  val pacingOnTrackLabel: String
  val pacingBehindLabel: String
  val goalReachedLabel: String
  val goalMetricBalance: String
  val goalMetricEarned: String
  val goalMetricReceived: String
  val cycleEndLabel: String
  val goalSimulatorTitle: String
  val goalSimulatorWeeklyDaysLabel: String
  val projectedEndAmountLabel: String
  val autoCalcGoalDaysLabel: String
  val totalRequiredWorkDaysLabel: String
  val loggedWorkSummaryLabel: String
  val projectedFinishDateLabel: String
  val wageDivisionHintLabel: String
  // Dual Date Picker
  val datePickerTitle: String
  val jalaliTab: String
  val gregorianTab: String
  val todayBtn: String
  val confirmDateBtn: String
  // Reports, Monthly Attendance Calendar & Site Photos
  val reportsSubTab: String
  val attendanceSubTab: String
  val photosSubTab: String
  val allCraftsmenOption: String
  val workedVsOffTitle: String
  val earningsVsPaymentsChartTitle: String
  val shareReportBtn: String
  val monthlySummaryTitle: String
  val attendanceRateLabel: String
  val tapDayToLogHint: String
  val addSitePhotoBtn: String
  val photoTitleLabel: String
  val photoCaptionLabel: String
  val pickPhotoFromGallery: String
  val noPhotosYet: String
  // Settings & Themes
  val settingsTitle: String
  val themeSectionTitle: String
  val themeSectionSubtitle: String
  val languageSectionTitle: String
  val securitySectionTitle: String
  val newUsernameLabel: String
  val newPasswordLabel: String
  val updateCredentialsBtn: String
  val credentialsUpdatedMsg: String
  val lockAppNowBtn: String
  val appLockSwitchLabel: String
  val financeDefaultsSectionTitle: String
  val defaultWageLiraSettingLabel: String
  val liraRateSettingLabel: String
  val saveFinanceDefaultsBtn: String
  val craftsmenSectionTitle: String
  val addCraftsmanBtn: String
  val craftsmanNameLabel: String
  val craftsmanSpecialtyLabel: String
  val craftsmanPhoneLabel: String
  val craftsmanWageLiraHint: String
  val cloudAccountSectionTitle: String
  val signOutGoogleBtn: String
  // Units
  val tomanUnit: String
  val liraUnit: String
  val sqmUnit: String
  val daysUnit: String
  // Tile Calculator & Blueprint
  val calcHeroLive: String
  val calcExactTiles: String
  val calcFullCut: String
  val calcOpenBlueprint: String
  val calcRoomDimensions: String
  val calcUnitCm: String
  val calcUnitM: String
  val calcLengthLabel: String
  val calcWidthLabel: String
  val calcTileSpecs: String
  val calcTileLengthLabel: String
  val calcTileWidthLabel: String
  val calcGroutLabel: String
  val calcPatternTitle: String
  val calcOrientationTitle: String
  val calcStartStrategyTitle: String
  val calcWasteMarginTitle: String
  val blueprintUniformGrout: String
  val blueprintStartGuideToggle: String
  val blueprintCutSizeToggle: String
  val blueprintRulerToggle: String
  val blueprintPiecesCount: String
  val summaryStartCardTitle: String
  val summaryBuyExact: String
  val summaryWithWaste: String
  val summaryFullTiles: String
  val summaryCutPieces: String
  val summaryCutSchedule: String
  val summaryZeroCuts: String
  // Live CBI Bank & Branch Monitor (ve.cbi.ir)
  val cbiBanksSectionTitle: String
  val cbiBanksSectionSubtitle: String
  val cbiAutoSyncSwitchLabel: String
  val cbiIntervalLabel: String
  val cbiCheckNowBtn: String
  val cbiOpenBanksTabBtn: String
  val cbiModeListTab: String
  val cbiModeLivePortalTab: String
  val cbiSearchBankHint: String
  val cbiActiveBanksCountLabel: String
  val cbiActiveBranchesCountLabel: String
  val cbiLastCheckLabel: String
  val cbiNeverCheckedLabel: String
  val cbiSyncingNowLabel: String
  val cbiNewBankBadge: String
  val cbiSelectedBankLabel: String
  val cbiCaptchaGateTitle: String
  val cbiCaptchaGateBody: String
  val cbiOpenLivePortalBtn: String
  val cbiLivePortalHint: String
  val cbiNoBanksMatchSearch: String
  val cbiStandaloneBranchesTitle: String
  val cbiOfflineWaitingMsg: String
  val cbiErrorRetryMsg: String
  val cbiDisclaimerText: String
  // Market Ticker & Source Selection
  val liveMarketPulseTitle: String
  val liveTryLabel: String
  val liveUsdLabel: String
  val liveGold18Label: String
  val rateSourceSelectorTitle: String
  val rateSourceBothLabel: String
  val rateSourceTgjuLabel: String
  val rateSourceAlanchandLabel: String
  val savingsGoalTomanLabel: String
  val liveLiraEquivalent: String
  // Navigation & Dashboard (connected to everything except Tile Layout)
  val navDashboard: String
  val navPersonalFinance: String
  val dashExecutiveBadge: String
  val dashSubtitle: String
  val dashWorkLedgerTitle: String
  val dashPersonalNetTitle: String
  val dashQuickHubTitle: String
  val dashAiShortcutTitle: String
  val dashAiShortcutSubtitle: String
  val dashReportsShortcutTitle: String
  val dashBanksShortcutTitle: String
  val dashSettingsShortcutTitle: String
  val dashOpenModuleBtn: String
  // Mastermind Personal Accounting & Purchase Goals
  val personalHeaderTitle: String
  val personalIndependentNote: String
  val personalSubOverview: String
  val personalSubBrain: String
  val personalSubAiChat: String
  val personalCashLabel: String
  val personalNetWorthLabel: String
  val personalDebtsLabel: String
  val personalReceivablesLabel: String
  val personalExpensesLabel: String
  val personalInflowLabel: String
  val personalTypeBalanceIn: String
  val personalTypeExpense: String
  val personalTypeDebt: String
  val personalTypeReceivable: String
  val personalAddEntryBtn: String
  val personalEditEntryTitle: String
  val personalEntryTitleHint: String
  val personalCounterpartyHint: String
  val personalCategoryLabel: String
  val personalAmountTomanHint: String
  val personalSettledBadge: String
  val personalOpenBadge: String
  val personalMarkSettledLabel: String
  val personalGoalsTitle: String
  val personalAddGoalBtn: String
  val personalGoalTitleHint: String
  val personalGoalTargetHint: String
  val personalGoalSavedHint: String
  val personalAddSavingsBtn: String
  val personalMastermindTitle: String
  val personalMastermindPotentialLabel: String
  val personalTrimSuggestionPrefix: String
  val personalReadyToBuyBadge: String
  val personalPaceCurrentLabel: String
  val personalPaceOptimizedLabel: String
  val personalNoEntriesText: String
  val personalNoGoalsText: String
  val catFood: String
  val catHousing: String
  val catTransport: String
  val catBills: String
  val catFamily: String
  val catHealth: String
  val catLeisure: String
  val catSavings: String
  val catOther: String
  // AI Career & Finance Counselor
  val aiCounselorTitle: String
  val aiCounselorSubtitle: String
  val aiQuickAnalyzeGoal: String
  val aiQuickCareerAdvice: String
  val aiQuickDebtPlan: String
  val aiInputPlaceholder: String
  val aiSendBtnLabel: String
  val aiClearChatLabel: String
  val aiThinkingLabel: String
  // AI Modes, Teachable Memory, Offline Queue & Legal Consultation
  val aiModeFriendLabel: String
  val aiModeFinanceLabel: String
  val aiModeLawyerLabel: String
  val aiModeCareerLabel: String
  val aiTeachMemoryBtn: String
  val aiMemorySheetTitle: String
  val aiMemorySheetSubtitle: String
  val aiMemoryTitleHint: String
  val aiMemoryContentHint: String
  val aiMemorySaveBtn: String
  val aiMemoryUserTaughtBadge: String
  val aiMemoryAutoLearnedBadge: String
  val aiMemoryEmptyText: String
  val aiCatTrait: String
  val aiCatBehavior: String
  val aiCatTaughtRule: String
  val aiCatLegalMatter: String
  val aiCatPersonalFact: String
  val aiOfflineDraftBadge: String
  val aiPendingQueueBadge: String
  val aiQuickLawyerContract: String
  val aiQuickLawyerCheck: String
  val aiQuickFriendAnalyze: String
  // Smart IP & Clean Endpoint Interaction
  val ipRouterTitle: String
  val ipRouterSubtitle: String
  val ipAutoMaintainSwitch: String
  val ipModeAutoSmart: String
  val ipModeDirectNonVpn: String
  val ipModeCleanProxy: String
  val ipModeSystemDefault: String
  val ipVpnDetectedBadge: String
  val ipDirectNetworkBadge: String
  val ipIranPortalRouteLabel: String
  val ipGlobalAiRouteLabel: String
  val ipRouteReachable: String
  val ipRouteBlocked: String
  val ipRefreshProbeBtn: String
  val ipAddCustomNodeBtn: String
  val ipOpenDeviceVpnBtn: String
  val ipCustomHostHint: String
  val ipCustomPortHint: String
  val ipRoleIranLabel: String
  val ipRoleGlobalLabel: String
  val ipHealthyNodesCountLabel: String
  val ipNoNodesText: String
  // Granular Offline Section Downloads
  val offlineArchiveTitle: String
  val offlineArchiveSubtitle: String
  val offlineDownloadAllBtn: String
  val offlineDownloadingLabel: String
  val offlineSectionWork: String
  val offlineSectionPersonal: String
  val offlineSectionMarketBanks: String
  val offlineSectionAiLegal: String
  val offlineReadyBadge: String
  val offlineNotDownloadedBadge: String
  val offlineItemsUnit: String
  val offlineLastSavedLabel: String
  // Smart Auto-Geo VPN & CBI Portal Fallback
  val vpnTunnelConnectedTitle: String
  val vpnTunnelDisconnectedTitle: String
  val vpnAutoGeoSubtitle: String
  val vpnConnectBtn: String
  val vpnDisconnectBtn: String
  val vpnIrDirectCountLabel: String
  val vpnGlobalRoutedCountLabel: String
  val vpnLastDecisionLabel: String
  val vpnQuickPillLabel: String
  val cbiPortalLoadErrorTitle: String
  val cbiPortalLoadErrorBody: String
  // Commercial Personal Accounting
  val personalSubAccounts: String
  val personalSearchHint: String
  val catSalary: String
  val catBusinessSale: String
  val catInventory: String
  val catEquipment: String
  val catRent: String
  val catTaxFee: String
  val personalTypeTransfer: String
  val accTypeCash: String
  val accTypeBank: String
  val accTypeVault: String
  val accTypeGoldFund: String
  val instCash: String
  val instCard: String
  val instTransfer: String
  val instCheque: String
  val instPromissory: String
  val commFromAccountLabel: String
  val commToAccountLabel: String
  val commAccountLabel: String
  val commInstrumentLabel: String
  val commReferenceNoHint: String
  val commDueDateLabel: String
  val commDueDateOptionalHint: String
  val commAddAccountBtn: String
  val commAccountNameHint: String
  val commOpeningBalanceHint: String
  val commBankNameHint: String
  val commCardLast4Hint: String
  val commDefaultAccountLabel: String
  val commTransferActionBtn: String
  val commNoAccountsText: String
  val commDueAlertsTitle: String
  val commNoDueAlertsText: String
  val commOverdueBadge: String
  val commDueSoonBadge: String
  val commUpcomingBadge: String
  val commPartyLedgerTitle: String
  val commNoPartiesText: String
  val commNewVoucherShort: String
  val commBalanceSheetTitle: String
  val commShareStatementBtn: String
  val commSavingsRateLabel: String
  val commLiquidityRatioLabel: String
  val commMonthlyTrendTitle: String
  // Voice AI & Downloadable Specialty Offline Packs
  val aiVoiceMicHint: String
  val aiVoiceListeningLabel: String
  val aiVoiceHandsFreeLabel: String
  val aiVoiceSpeakBtn: String
  val aiVoiceStopBtn: String
  val aiSpecialtyPacksBtn: String
  val aiSpecialtyPacksTitle: String
  val aiSpecialtyPacksSubtitle: String
  val aiPackLawTitle: String
  val aiPackLawDesc: String
  val aiPackAccTitle: String
  val aiPackAccDesc: String
  val aiPackTileTitle: String
  val aiPackTileDesc: String
  val aiPackCoachTitle: String
  val aiPackCoachDesc: String
  val aiPackTradeTitle: String
  val aiPackTradeDesc: String
  val aiPackDownloadBtn: String
  val aiPackUpdateBtn: String
  val aiPackDeleteBtn: String
  val aiPackDownloadAllBtn: String
  val aiPackArticlesUnit: String
  // AI Retry & Commercial Accounting Powerhouse
  val aiRetryBtn: String
  val aiErrorOnlineHint: String
  val aiErrorTimeoutMsg: String
  val aiErrorAppCheckMsg: String
  val aiErrorNetworkMsg: String
  val commMultiCurrencyWorthTitle: String
  val commGold18GramUnit: String
  val commExportCsvBtn: String
  val commOfficialInvoiceBtn: String
  val commInvoiceTitle: String
  val commInvoiceNoLabel: String
  val commInvoiceCustomerHint: String
  val commInvoiceItemTitleHint: String
  val commInvoiceQtyHint: String
  val commInvoiceUnitPriceHint: String
  val commInvoiceAddItemBtn: String
  val commInvoiceTaxPctHint: String
  val commInvoiceDiscountHint: String
  val commInvoiceNetTotalLabel: String
  val commShareInvoiceBtn: String
  val commPartyStatementBtn: String
  val commPartyStatementTitle: String
  val commBudgetsTitle: String
  val commBudgetsManageBtn: String
  val commBudgetsEmptyHint: String
  val commBudgetOverBadge: String
  val commBudgetRemainingLabel: String
  val commBudgetCapHint: String
  val workPeriodThisMonth: String
  val workPeriodLast30Days: String
  val workProjectProfitTitle: String
  val workSharePayrollBtn: String
  val workExportCsvBtn: String
  // Top-level Navigation, KeepAlive, Wi-Fi->4G+ Aura, TRY Purchase Rates
  val navFinance: String
  val navAiStudio: String
  val navVpn: String
  val navKafinet: String
  val onlineBadge: String
  val offlineBadge: String
  val wifiMaskedAs4GDesc: String
  val alwaysRunningSectionTitle: String
  val alwaysRunningSwitchLabel: String
  val alwaysRunningSwitchDesc: String
  val hideWifiAs4GSwitchLabel: String
  val hideWifiAs4GSwitchDesc: String
  val globalOverlaySwitchLabel: String
  val globalOverlaySwitchDesc: String
  val globalOverlayPermBtn: String
  val globalOverlayActiveBadge: String
  val tgjuBuyPriceLabel: String
  val alanchandBuyPriceLabel: String
  val dashVpnShortcutTitle: String
  val dashKafinetShortcutTitle: String
  val dashLayoutShortcutTitle: String
  // Standalone Trainable AI Studio + Part-by-Part Offline Download
  val aiStudioTitle: String
  val aiTabChatTest: String
  val aiTabTrainStudio: String
  val aiTabDownloadParts: String
  val aiModelScoreLabel: String
  val aiPartsShortLabel: String
  val aiTrainingExamplesUnit: String
  val aiOfflineModeOnBadge: String
  val aiCloudHybridBadge: String
  val aiStarterTitle: String
  val aiBaseRuleTitle: String
  val aiBaseRuleHint: String
  val aiTempStrict: String
  val aiTempBalanced: String
  val aiTempCreative: String
  val aiAddSampleTitle: String
  val aiSamplePromptHint: String
  val aiSampleIdealHint: String
  val aiSampleNoteHint: String
  val aiSampleWeightLabel: String
  val aiTrainExampleBtn: String
  val aiReinforceGoodDesc: String
  val aiReinforceBadDesc: String
  val aiPartsOverviewTitle: String
  val aiPartsOverviewSubtitle: String
  val aiPartsReadyLabel: String
  val aiDownloadedSizeLabel: String
  val aiDownloadAllPartsBtn: String
  val aiPart1Title: String
  val aiPart1Desc: String
  val aiPart2Title: String
  val aiPart2Desc: String
  val aiPart3Title: String
  val aiPart3Desc: String
  val aiPart4Title: String
  val aiPart4Desc: String
  val aiPart5Title: String
  val aiPart5Desc: String
  // MLM VPN Suite
  val vpnTabConnectLabel: String
  val vpnTabNodesLabel: String
  val vpnTabConfigStudioLabel: String
  val vpnTabServerStudioLabel: String
  val vpnConnectedTitle: String
  val vpnDisconnectedTitle: String
  val vpnDefaultProfileHint: String
  val vpnTrafficLabel: String
  val vpnSplitModeTitle: String
  val vpnSplitAutoGeoLabel: String
  val vpnSplitGlobalLabel: String
  val vpnSplitIranBypassLabel: String
  val vpnEnginesTitle: String
  val vpnScanPingBtn: String
  val vpnAddCustomNodeBtn: String
  val vpnNoNodesText: String
  val vpnSubscriptionTitle: String
  val vpnSubUrlHint: String
  val vpnSyncSubBtn: String
  val vpnImportUriTitle: String
  val vpnImportUriHint: String
  val vpnImportBtn: String
  val vpnExportProfileTitle: String
  val vpnCopyUriBtn: String
  val vpnExportJsonBtn: String
  val vpnExportJsonTitle: String
  val vpnCopyBtn: String
  val vpnStudioControlTitle: String
  val vpnStudioControlSubtitle: String
  val vpnStudioUrlHint: String
  val vpnStudioTokenHint: String
  val vpnConnectStudioBtn: String
  val vpnBypassDomainsTitle: String
  val vpnBypassDomainsHint: String
  val vpnNodeNameHint: String
  // Kafinet Man
  val kafinetHeroTitle: String
  val kafinetHeroSubtitle: String
  val kafinetOpenSiteBtn: String
  val kafinetSubCatalog: String
  val kafinetSubOrders: String
  val kafinetSearchHint: String
  val kafinetDocsNeededLabel: String
  val kafinetHoursUnit: String
  val kafinetRequestServiceBtn: String
  val kafinetNoOrdersText: String
  val kafinetAdminReplyLabel: String
  val kafinetStatusPending: String
  val kafinetStatusInProgress: String
  val kafinetStatusNeedsInfo: String
  val kafinetStatusCompleted: String
  val kafinetStatusRejected: String
  val kafinetApplicantHint: String
  val kafinetNationalIdHint: String
  val kafinetDescriptionHint: String
  val kafinetAttachPhotoBtn: String
  val kafinetAttachDocBtn: String
  val kafinetSubmitOrderBtn: String
}

object FaStrings : AppStrings {
  override val language = AppLanguage.PERSIAN
  override val appName = "ابزار من"
  override val versionBadge = "نسخه ۳"
  override val statusOnlineSynced = "متصل و همگام"
  override val statusPendingSync = "در انتظار همگام‌سازی..."
  override val statusOfflineSaved = "حالت آفلاین • ذخیره روی گوشی"
  override val liveLiraRateTitle = "نرخ لحظه‌ای لیر (TGJU و الان‌چند)"
  override val liveRateAutoLabel = "دریافت خودکار نرخ لحظه‌ای از TGJU و الان‌چند"
  override val refreshRateBtn = "به‌روزرسانی لحظه‌ای"
  override val fetchingRateLabel = "در حال دریافت..."
  override val liveTomanEquivalent = "معادل لحظه‌ای به تومان"
  override val rateSourceLabel = "منبع نرخ"
  override val cloudSyncTitle = "همگام‌سازی ابری ابزار من"
  override val cloudSyncSubtitle = "یک بار با گوگل وارد شوید؛ پس از آن برنامه کاملاً آفلاین هم کار می‌کند و با اینترنت خودکار سینک می‌شود."
  override val signInWithGoogle = "ورود با حساب گوگل"
  override val googleSignInErrorPrefix = "خطا در ورود گوگل: "
  override val loginTitle = "ورود به ابزار من"
  override val loginSubtitle = "دستیار هوشمند چیدمان، کارکرد و صندوق هدف لیر و تومان"
  override val usernameLabel = "نام کاربری"
  override val passwordLabel = "رمز عبور"
  override val loginButton = "ورود به برنامه"
  override val biometricUnlockBtn = "ورود سریع با اثرانگشت"
  override val biometricPromptTitle = "ورود امن با اثرانگشت"
  override val biometricPromptSubtitle = "انگشت خود را روی حسگر قرار دهید تا وارد ابزار من شوید"
  override val biometricSwitchLabel = "ورود سریع با اثرانگشت / چهره"
  override val defaultCredHint = "پیش‌فرض: نام کاربری admin و رمز عبور admin"
  override val invalidCredentialsError = "نام کاربری یا رمز عبور اشتباه است."
  override val navLayout = "چیدمان"
  override val navAccounting = "حسابداری"
  override val navReportsAndSite = "گزارش و هدف"
  override val navBanks = "بانک‌ها"
  override val navSettings = "تنظیمات"
  override val layoutSetupTab = "ابعاد"
  override val layoutBlueprintTab = "دموی نقشه"
  override val layoutCutReportTab = "لیست برش"
  override val accountingHeader = "دفتر کارکرد و حسابداری"
  override val logWorkDayBtn = "ثبت روز کاری"
  override val logPaymentBtn = "ثبت دریافتی"
  override val repeatLastDayBtn = "تکرار آخرین روز"
  override val quickSettleBtn = "تسویه حساب"
  override val shareStatementBtn = "فیش حساب"
  override val quickTodayUnloggedTitle = "امروز هنوز ثبت نشده است"
  override val quickLogTodayWorkBtn = "ثبت سریع کارکرد امروز"
  override val quickLogTodayHolidayBtn = "ثبت تعطیلی امروز"
  override val editWorkDayTitle = "ویرایش روز کاری"
  override val editPaymentTitle = "ویرایش دریافتی"
  override val searchLedgerHint = "جستجو نام استادکار، پروژه یا توضیح..."
  override val totalEarnedLabel = "جمع کارکرد"
  override val totalReceivedLabel = "جمع دریافتی"
  override val netBalanceLabel = "مانده حساب"
  override val totalAreaWorkedLabel = "متراژ کل کارکرد"
  override val statusCreditor = "طلبکار"
  override val statusSettled = "تسویه کامل"
  override val statusDebtor = "بدهکار / پیش‌پرداخت"
  override val workedTodayQuestion = "وضعیت کاری این روز را مشخص کنید:"
  override val workedYes = "کار کردیم"
  override val workedNoHoliday = "تعطیل بودیم"
  override val shiftFullDay = "تمام‌روز"
  override val shiftHalfDay = "نیمه‌روز"
  override val shiftOvertime = "اضافه‌کار (۱.۵×)"
  override val selectDateLabel = "تاریخ (شمسی و میلادی)"
  override val selectCraftsmanLabel = "انتخاب استادکار / صاحب‌کار"
  override val noCraftsmenHint = "از تنظیمات استادکار اضافه کنید یا نام بنویسید"
  override val dailyWageLiraLabel = "دستمزد امروز (لیر ترکیه)"
  override val bonusOrDeductionLiraLabel = "پاداش / مساعده کسری (لیر)"
  override val dailyAreaSqmLabel = "متراژ کارشده امروز (متر مربع - اختیاری)"
  override val optionalWorkPhotoBtn = "افزودن عکس محل کار امروز (اختیاری)"
  override val changeWorkPhotoBtn = "تغییر عکس محل کار"
  override val removePhotoBtn = "حذف عکس"
  override val projectSiteLabel = "نام پروژه / ساختمان"
  override val noteLabel = "توضیحات"
  override val saveLabel = "ثبت و ذخیره"
  override val editLabel = "ویرایش"
  override val cancelLabel = "انصراف"
  override val deleteLabel = "حذف"
  override val filterAll = "همه"
  override val filterWorked = "روزهای کاری"
  override val filterHoliday = "تعطیلی‌ها"
  override val filterPayments = "دریافتی‌ها"
  override val paymentAmountLiraLabel = "مبلغ دریافتی (لیر ترکیه)"
  override val paymentAmountTomanLabel = "مبلغ دریافتی (تومان)"
  override val inputInLiraLabel = "به لیر"
  override val inputInTomanLabel = "به تومان"
  override val paymentMethodLabel = "نحوه دریافت"
  override val methodCash = "نقدی"
  override val methodCard = "کارت‌خوان"
  override val methodTransfer = "کارت به کارت"
  override val methodLira = "لیر ترکیه"
  override val craftsmenBalancesTitle = "وضعیت حساب به تفکیک استادکار"
  override val workedDaysUnit = "روز کار"
  override val offDaysUnit = "روز تعطیل"
  override val emptyLedgerText = "هنوز موردی ثبت نشده است. با دکمه «ثبت روز کاری» شروع کنید."
  override val targetFundTitle = "صندوق هدف و شمارشگر زمان"
  override val targetFundSectionTitle = "هدف صندوق (دخل هدف) و مدت دوره"
  override val savingsGoalLiraLabel = "مبلغ هدف صندوق (لیر ترکیه)"
  override val cycleDaysLabel = "مدت هدف‌گذاری / اقامت (روز)"
  override val cycleStartDateLabel = "تاریخ شروع دوره"
  override val restartCycleTodayBtn = "شروع دوره جدید از امروز"
  override val saveGoalSettingsBtn = "ذخیره هدف صندوق و زمان"
  override val daysRemainingLabel = "روز باقی‌مانده"
  override val daysElapsedLabel = "روز سپری‌شده"
  override val dayUnit = "روز"
  override val remainingToGoalLabel = "مانده تا هدف"
  override val requiredDailyPaceLabel = "میانگین لازم روزانه"
  override val currentDailyPaceLabel = "روند فعلی شما"
  override val estimatedWorkDaysNeededLabel = "روز کاری لازم تا هدف"
  override val pacingAheadLabel = "جلوتر از برنامه"
  override val pacingOnTrackLabel = "همگام با برنامه"
  override val pacingBehindLabel = "نیاز به جبران"
  override val goalReachedLabel = "هدف صندوق تکمیل شد!"
  override val goalMetricBalance = "مانده حساب"
  override val goalMetricEarned = "جمع کارکرد"
  override val goalMetricReceived = "جمع دریافتی"
  override val cycleEndLabel = "پایان دوره"
  override val goalSimulatorTitle = "شبیه‌ساز هوشمند رسیدن به هدف"
  override val goalSimulatorWeeklyDaysLabel = "تعداد روز کار در هفته:"
  override val projectedEndAmountLabel = "پیش‌بینی صندوق در پایان دوره"
  override val autoCalcGoalDaysLabel = "محاسبه خودکار روزها بر اساس دستمزد پیش‌فرض"
  override val totalRequiredWorkDaysLabel = "کل روز کاری لازم برای هدف"
  override val loggedWorkSummaryLabel = "کارکرد و تعطیلی ثبت‌شده"
  override val projectedFinishDateLabel = "تاریخ تخمینی رسیدن به هدف"
  override val wageDivisionHintLabel = "بر اساس دستمزد روزانه پیش‌فرض تنظیمات"
  override val datePickerTitle = "انتخاب تاریخ حرفه‌ای"
  override val jalaliTab = "تقویم شمسی"
  override val gregorianTab = "تقویم میلادی"
  override val todayBtn = "امروز"
  override val confirmDateBtn = "تأیید تاریخ"
  override val reportsSubTab = "گزارش و هدف"
  override val attendanceSubTab = "تقویم کارکرد"
  override val photosSubTab = "گالری کارگاه"
  override val allCraftsmenOption = "همه استادکاران"
  override val workedVsOffTitle = "نسبت روزهای کاری و تعطیل"
  override val earningsVsPaymentsChartTitle = "نمودار کارکرد در برابر دریافتی (لیر)"
  override val shareReportBtn = "ارسال گزارش کامل"
  override val monthlySummaryTitle = "نمای ماهانه کارکرد و پرداخت"
  override val attendanceRateLabel = "نرخ حضور کاری"
  override val tapDayToLogHint = "روی هر روز بزنید تا جزئیات را ببینید یا کارکرد ثبت کنید"
  override val addSitePhotoBtn = "افزودن عکس ساختمان / کارگاه"
  override val photoTitleLabel = "عنوان ساختمان یا پروژه"
  override val photoCaptionLabel = "توضیحات عکس"
  override val pickPhotoFromGallery = "انتخاب عکس از گالری"
  override val noPhotosYet = "هنوز عکسی ثبت نشده است. هنگام ثبت روز کاری یا از اینجا می‌توانید عکس اضافه کنید."
  override val settingsTitle = "تنظیمات و مدیریت"
  override val themeSectionTitle = "انتخاب تم و ظاهر برنامه"
  override val themeSectionSubtitle = "ظاهر مورد علاقه خود را انتخاب کنید تا بلافاصله با انیمیشن تغییر کند"
  override val languageSectionTitle = "زبان برنامه (دوزبانه)"
  override val securitySectionTitle = "امنیت، رمز عبور و اثرانگشت"
  override val newUsernameLabel = "نام کاربری جدید"
  override val newPasswordLabel = "رمز عبور جدید"
  override val updateCredentialsBtn = "به‌روزرسانی نام کاربری و رمز"
  override val credentialsUpdatedMsg = "نام کاربری و رمز عبور با موفقیت تغییر یافت."
  override val lockAppNowBtn = "قفل و خروج به صفحه ورود"
  override val appLockSwitchLabel = "نمایش صفحه ورود هنگام باز کردن برنامه"
  override val financeDefaultsSectionTitle = "دستمزد پیش‌فرض (لیر) و نرخ لحظه‌ای"
  override val defaultWageLiraSettingLabel = "دستمزد روزانه پیش‌فرض (لیر ترکیه)"
  override val liraRateSettingLabel = "نرخ فعلی هر ۱ لیر به تومان"
  override val saveFinanceDefaultsBtn = "ذخیره تنظیمات مالی"
  override val craftsmenSectionTitle = "مدیریت لیست استادکاران"
  override val addCraftsmanBtn = "افزودن استادکار"
  override val craftsmanNameLabel = "نام و نام خانوادگی استادکار"
  override val craftsmanSpecialtyLabel = "تخصص (مثلاً موزائیک‌کار)"
  override val craftsmanPhoneLabel = "شماره تماس"
  override val craftsmanWageLiraHint = "دستمزد روزانه اختصاصی به لیر (۰ = پیش‌فرض)"
  override val cloudAccountSectionTitle = "حساب ابری گوگل"
  override val signOutGoogleBtn = "خروج از حساب گوگل"
  override val tomanUnit = "تومان"
  override val liraUnit = "لیر"
  override val sqmUnit = "متر مربع"
  override val daysUnit = "روز"
  override val calcHeroLive = "محاسبه لحظه‌ای پروژه"
  override val calcExactTiles = "موزائیک دقیق"
  override val calcFullCut = "سالم / برشی"
  override val calcOpenBlueprint = "مشاهده دموی تصویری و نقشه بندکشی"
  override val calcRoomDimensions = "ابعاد محیط (اتاق یا فضای کار)"
  override val calcUnitCm = "سانتی‌متر"
  override val calcUnitM = "متر"
  override val calcLengthLabel = "طول محیط"
  override val calcWidthLabel = "عرض محیط"
  override val calcTileSpecs = "ابعاد موزائیک و فاصله بندها"
  override val calcTileLengthLabel = "طول موزائیک (سم)"
  override val calcTileWidthLabel = "عرض موزائیک (سم)"
  override val calcGroutLabel = "عرض بندکشی / فاصله بین موزائیک‌ها (میلی‌متر)"
  override val calcPatternTitle = "الگوی چینش موزائیک"
  override val calcOrientationTitle = "جهت قرارگیری موزائیک"
  override val calcStartStrategyTitle = "نقطه شروع چیدمان"
  override val calcWasteMarginTitle = "حاشیه اطمینان / پرتی شکست هنگام خرید:"
  override val blueprintUniformGrout = "بندکشی یکنواخت"
  override val blueprintStartGuideToggle = "نقطه شروع"
  override val blueprintCutSizeToggle = "اندازه برش"
  override val blueprintRulerToggle = "خط‌کش محیط"
  override val blueprintPiecesCount = "قطعه"
  override val summaryStartCardTitle = "نقطه شروع و راهنمای اجرا"
  override val summaryBuyExact = "تعداد دقیق خرید"
  override val summaryWithWaste = "پیشنهاد خرید"
  override val summaryFullTiles = "موزائیک سالم (بی‌برش)"
  override val summaryCutPieces = "قطعات برش‌خورده"
  override val summaryCutSchedule = "لیست دقیق برش‌کاری"
  override val summaryZeroCuts = "عالی! هیچ نیازی به برش‌کاری نیست و تمام موزائیک‌ها کامل نصب می‌شوند."
  override val cbiBanksSectionTitle = "پایش لحظه‌ای بانک‌های فعال (ve.cbi.ir)"
  override val cbiBanksSectionSubtitle = "بررسی خودکار و لحظه‌ای لیست بانک‌ها و شعب فعال ثبت‌نام وام از سامانه ve.cbi.ir"
  override val cbiAutoSyncSwitchLabel = "همگام‌سازی خودکار و لحظه‌ای (Auto-Sync)"
  override val cbiIntervalLabel = "بازه بررسی خودکار:"
  override val cbiCheckNowBtn = "بررسی الان"
  override val cbiOpenBanksTabBtn = "باز کردن مشاهده بانک ها"
  override val cbiModeListTab = "لیست بانک‌ها و شعب"
  override val cbiModeLivePortalTab = "مرورگر زنده ve.cbi.ir"
  override val cbiSearchBankHint = "جستجوی نام بانک یا شعبه..."
  override val cbiActiveBanksCountLabel = "بانک‌های فعال"
  override val cbiActiveBranchesCountLabel = "شعب استخراج‌شده"
  override val cbiLastCheckLabel = "آخرین بررسی:"
  override val cbiNeverCheckedLabel = "هنوز بررسی نشده"
  override val cbiSyncingNowLabel = "در حال بررسی ve.cbi.ir..."
  override val cbiNewBankBadge = "جدید"
  override val cbiSelectedBankLabel = "بانک انتخابی در سامانه:"
  override val cbiCaptchaGateTitle = "به‌روزرسانی لیست عمومی بانک‌های فعال ve.cbi.ir"
  override val cbiCaptchaGateBody = "برای جلوگیری از محدودیت کد ملی و کد امنیتی، برنامه مستقیماً سرویس‌های عمومی بانک مرکزی را بررسی می‌کند. اگر لیست عمومی در سرور باز نباشد، می‌توانید با دکمه زیر صفحه عمومی سامانه را بدون وارد کردن کد ملی بررسی و همگام کنید."
  override val cbiOpenLivePortalBtn = "باز کردن صفحه عمومی ve.cbi.ir و بررسی"
  override val cbiLivePortalHint = "لیست بانک‌ها از جداول و فهرست‌های عمومی صفحه هر ۲ ثانیه خودکار خوانده می‌شود (بدون نیاز به کد ملی)."
  override val cbiNoBanksMatchSearch = "بانک یا شعبه‌ای با این نام یافت نشد."
  override val cbiStandaloneBranchesTitle = "شعب فعال شناسایی‌شده"
  override val cbiOfflineWaitingMsg = "اینترنت قطع است؛ به محض اتصال بررسی خودکار از سر گرفته می‌شود."
  override val cbiErrorRetryMsg = "سرور ve.cbi.ir اکنون پاسخ مستقیم نداد؛ چند لحظه بعد دوباره بررسی می‌شود."
  override val cbiDisclaimerText = "نمایش اطلاعات عمومی دریافتی مستقیم از درگاه رسمی ve.cbi.ir"
  override val liveMarketPulseTitle = "نبض لحظه‌ای ارز و طلا"
  override val liveTryLabel = "لیر ترکیه"
  override val liveUsdLabel = "دلار آزاد"
  override val liveGold18Label = "طلا ۱۸ عیار"
  override val rateSourceSelectorTitle = "منبع دریافت قیمت لحظه‌ای"
  override val rateSourceBothLabel = "هر دو (میانگین)"
  override val rateSourceTgjuLabel = "TGJU"
  override val rateSourceAlanchandLabel = "الان‌چند"
  override val savingsGoalTomanLabel = "مبلغ هدف صندوق (تومان)"
  override val liveLiraEquivalent = "معادل به لیر"
  override val navDashboard = "داشبورد"
  override val navPersonalFinance = "شخصی و AI"
  override val dashExecutiveBadge = "مدیریت یکپارچه"
  override val dashSubtitle = "نمای تجاری و لحظه‌ای مالی، اهداف خرید، بازار، بانک‌ها و مشاور شغلی"
  override val dashWorkLedgerTitle = "کارکرد و طلب کارگاهی"
  override val dashPersonalNetTitle = "خالص شخصی (مغز متفکر)"
  override val dashQuickHubTitle = "دسترسی سریع به بخش‌ها"
  override val dashAiShortcutTitle = "مشاور شغلی و مالی هوشمند"
  override val dashAiShortcutSubtitle = "تحلیل مخارج، برنامه خرید هدف و رشد درآمد موزائیک‌کاری"
  override val dashReportsShortcutTitle = "گزارش، تقویم و گالری کارگاه"
  override val dashBanksShortcutTitle = "پایش بانک‌های فعال ve.cbi.ir"
  override val dashSettingsShortcutTitle = "تنظیمات، تم و نرخ ارز"
  override val dashOpenModuleBtn = "مدیریت"
  override val personalHeaderTitle = "حسابداری شخصی و مغز متفکر"
  override val personalIndependentNote = "کاملاً مستقل از دفتر کارکرد روزانه — ویژه موجودی، بدهی، طلب، مخارج و اهداف خرید شخصی"
  override val personalSubOverview = "دفتر شخصی"
  override val personalSubBrain = "مغز متفکر و اهداف"
  override val personalSubAiChat = "مشاور شغلی AI"
  override val personalCashLabel = "موجودی نقدی در دسترس"
  override val personalNetWorthLabel = "خالص دارایی شخصی"
  override val personalDebtsLabel = "بدهی‌های باز"
  override val personalReceivablesLabel = "طلب‌های باز"
  override val personalExpensesLabel = "جمع مخارج"
  override val personalInflowLabel = "جمع ورودی"
  override val personalTypeBalanceIn = "ورودی / موجودی"
  override val personalTypeExpense = "هزینه / خرج"
  override val personalTypeDebt = "بدهی من"
  override val personalTypeReceivable = "طلب من"
  override val personalAddEntryBtn = "ثبت تراکنش شخصی"
  override val personalEditEntryTitle = "ویرایش تراکنش شخصی"
  override val personalEntryTitleHint = "عنوان (مثلاً خرید منزل، موجودی کارت، قرض)"
  override val personalCounterpartyHint = "طرف حساب (اختیاری)"
  override val personalCategoryLabel = "دسته‌بندی"
  override val personalAmountTomanHint = "مبلغ (تومان)"
  override val personalSettledBadge = "تسویه شد"
  override val personalOpenBadge = "باز"
  override val personalMarkSettledLabel = "تغییر وضعیت تسویه"
  override val personalGoalsTitle = "اهداف خرید شخصی"
  override val personalAddGoalBtn = "افزودن هدف خرید (مثلاً یخچال)"
  override val personalGoalTitleHint = "عنوان هدف (مثلاً خرید یخچال)"
  override val personalGoalTargetHint = "قیمت هدف (تومان)"
  override val personalGoalSavedHint = "مبلغ پس‌انداز فعلی (تومان)"
  override val personalAddSavingsBtn = "+ افزایش پس‌انداز"
  override val personalMastermindTitle = "تحلیلگر مغز متفکر و مسیر رسیدن به هدف"
  override val personalMastermindPotentialLabel = "پتانسیل صرفه‌جویی ماهانه پیشنهادی:"
  override val personalTrimSuggestionPrefix = "کاهش هدفمند"
  override val personalReadyToBuyBadge = "قابل خرید با موجودی فعلی!"
  override val personalPaceCurrentLabel = "روند فعلی"
  override val personalPaceOptimizedLabel = "با الگوی صرفه‌جویی"
  override val personalNoEntriesText = "هنوز ورودی، هزینه، بدهی یا طلب شخصی ثبت نکرده‌اید."
  override val personalNoGoalsText = "یک هدف خرید (مثلاً خرید یخچال) اضافه کنید تا مغز متفکر برنامه صرفه‌جویی بسازد."
  override val catFood = "خوراک و خرید روزانه"
  override val catHousing = "مسکن و اجاره"
  override val catTransport = "رفت‌وآمد و سوخت"
  override val catBills = "قبوض و اینترنت"
  override val catFamily = "خانواده"
  override val catHealth = "درمان و سلامت"
  override val catLeisure = "تفریح و متفرقه قابل کاهش"
  override val catSavings = "پس‌انداز و سرمایه‌گذاری"
  override val catOther = "سایر هزینه‌ها"
  override val aiCounselorTitle = "همراه و مشاور هوشمند مالی و شغلی"
  override val aiCounselorSubtitle = "متصل به الگوی مخارج و اهداف شما برای پیشنهاد صرفه‌جویی و رشد درآمد"
  override val aiQuickAnalyzeGoal = "چطور سریع‌تر به هدف خریدم برسم؟"
  override val aiQuickCareerAdvice = "مشاوره رشد درآمد در شغل موزائیک‌کاری"
  override val aiQuickDebtPlan = "بهترین ترتیب تصفیه بدهی و پیگیری طلب"
  override val aiInputPlaceholder = "سوال خود درباره مخارج، پس‌انداز یا پیشرفت شغلی را بنویسید..."
  override val aiSendBtnLabel = "ارسال"
  override val aiClearChatLabel = "شروع گفتگوی جدید"
  override val aiThinkingLabel = "مشاور در حال تحلیل اطلاعات شماست..."
  override val aiModeFriendLabel = "رفیق و تحلیلگر"
  override val aiModeFinanceLabel = "مغز متفکر مالی"
  override val aiModeLawyerLabel = "وکیل زرنگ ایرانی"
  override val aiModeCareerLabel = "مشاور شغلی"
  override val aiTeachMemoryBtn = "آموزش و حافظه AI"
  override val aiMemorySheetTitle = "حافظه هوشمند و آموزش به AI"
  override val aiMemorySheetSubtitle = "هر قانون، اخلاق، رفتار یا موضوع شخصی و حقوقی یادش بدهید؛ علاوه بر این خود AI هم به‌مرور از گفتگوهای شما ویژگی‌هایتان را یاد می‌گیرد."
  override val aiMemoryTitleHint = "عنوان (مثلاً نحوه برخورد، سابقه کاری، پرونده چک)"
  override val aiMemoryContentHint = "توضیح دقیق برای اینکه رفیق هوشمندت همیشه یادش بماند..."
  override val aiMemorySaveBtn = "ذخیره در حافظه دائمی"
  override val aiMemoryUserTaughtBadge = "آموزش داده‌شده توسط شما"
  override val aiMemoryAutoLearnedBadge = "یادگرفته خودکار AI"
  override val aiMemoryEmptyText = "هنوز نکته‌ای آموزش نداده‌اید. بنویسید تا همیشه یادش بماند!"
  override val aiCatTrait = "اخلاق و شخصیت"
  override val aiCatBehavior = "عادت و رفتار"
  override val aiCatTaughtRule = "قانون / دستور به AI"
  override val aiCatLegalMatter = "موضوع حقوقی"
  override val aiCatPersonalFact = "اطلاعات شخصی"
  override val aiOfflineDraftBadge = "پاسخ آفلاین سریع • در صف تکمیل آنلاین"
  override val aiPendingQueueBadge = "در صف پاسخ آنلاین به محض اتصال"
  override val aiQuickLawyerContract = "بندهای طلایی قرارداد پیمانکاری موزائیک‌کاری"
  override val aiQuickLawyerCheck = "چک صیادی برگشتی و گرفتن اجراییه فوری"
  override val aiQuickFriendAnalyze = "مثل یک رفیق اخلاق، کار و وضعیت مالی منو تحلیل کن"
  override val ipRouterTitle = "مدیریت هوشمند IP و آی‌پی‌های تمیز"
  override val ipRouterSubtitle = "عبور خودکار از VPN برای سایت‌های ایران (ve.cbi.ir / TGJU)، تست پینگ واقعی و نگهداری لیست آی‌پی‌های تمیز و سالم"
  override val ipAutoMaintainSwitch = "دریافت و پایش خودکار لیست آی‌پی‌های تمیز"
  override val ipModeAutoSmart = "هوشمند خودکار"
  override val ipModeDirectNonVpn = "ایران مستقیم"
  override val ipModeCleanProxy = "پروکسی تمیز"
  override val ipModeSystemDefault = "پیش‌فرض سیستم"
  override val ipVpnDetectedBadge = "VPN فعال • تفکیک مسیر ایران"
  override val ipDirectNetworkBadge = "شبکه مستقیم عادی"
  override val ipIranPortalRouteLabel = "مسیر پرتال‌های ایران"
  override val ipGlobalAiRouteLabel = "مسیر سرویس جهانی و AI"
  override val ipRouteReachable = "برقرار"
  override val ipRouteBlocked = "نیازمند مسیر کمکی"
  override val ipRefreshProbeBtn = "آپدیت و تست آی‌پی‌ها"
  override val ipAddCustomNodeBtn = "افزودن آی‌پی / پورت"
  override val ipOpenDeviceVpnBtn = "تنظیمات VPN گوشی"
  override val ipCustomHostHint = "آدرس IP یا هاست (مثلاً 185.x.x.x)"
  override val ipCustomPortHint = "پورت (مثلاً 8080 یا 1080)"
  override val ipRoleIranLabel = "درگاه ایران (CBI / TGJU)"
  override val ipRoleGlobalLabel = "مسیر جهانی / AI"
  override val ipHealthyNodesCountLabel = "آی‌پی سالم فعال"
  override val ipNoNodesText = "برای پیدا کردن و پینگ گرفتن لیست بروز آی‌پی‌های تمیز دکمه آپدیت را بزنید یا آی‌پی دلخواه اضافه کنید."
  override val offlineArchiveTitle = "دانلود ریزبه‌ریز بخش‌ها و نسخه آفلاین"
  override val offlineArchiveSubtitle = "ذخیره کامل دفتر کار، حسابداری شخصی، بازار و بانک‌ها و بسته دانش حقوقی و حافظه AI برای کار بدون اینترنت"
  override val offlineDownloadAllBtn = "دانلود و ذخیره همه بخش‌ها"
  override val offlineDownloadingLabel = "در حال بسته‌بندی آفلاین..."
  override val offlineSectionWork = "کارکرد، استادکاران و پرداخت‌ها"
  override val offlineSectionPersonal = "حسابداری شخصی و اهداف خرید"
  override val offlineSectionMarketBanks = "بازار ارز، بانک‌های CBI و آی‌پی‌های تمیز"
  override val offlineSectionAiLegal = "حافظه AI، گفتگوها و بسته حقوقی ایران"
  override val offlineReadyBadge = "آماده آفلاین"
  override val offlineNotDownloadedBadge = "ذخیره نشده"
  override val offlineItemsUnit = "مورد"
  override val offlineLastSavedLabel = "آخرین دانلود کامل:"
  override val vpnTunnelConnectedTitle = "VPN هوشمند دوگانه متصل است"
  override val vpnTunnelDisconnectedTitle = "تونل VPN هوشمند خاموش است"
  override val vpnAutoGeoSubtitle = "سایت‌های ایران (CBI و TGJU) مستقیم با آی‌پی ایران • هوش مصنوعی و گوگل با آی‌پی تمیز"
  override val vpnConnectBtn = "اتصال خودکار"
  override val vpnDisconnectBtn = "قطع VPN"
  override val vpnIrDirectCountLabel = "ایران مستقیم"
  override val vpnGlobalRoutedCountLabel = "مسیر جهانی"
  override val vpnLastDecisionLabel = "آخرین مسیر"
  override val vpnQuickPillLabel = "تونل هوشمند دوگانه IP"
  override val cbiPortalLoadErrorTitle = "درگاه ve.cbi.ir مسدود یا در دسترس نیست"
  override val cbiPortalLoadErrorBody = "اگر VPN خارجی روی گوشی روشن است آن را خاموش کنید یا «VPN هوشمند دوگانه» را روشن کنید تا سایت‌های ایران با آی‌پی مستقیم ایران باز شوند."
  override val personalSubAccounts = "صندوق و اشخاص"
  override val personalSearchHint = "جستجو در عنوان، طرف‌حساب، شماره پیگیری یا شرح..."
  override val catSalary = "حقوق و دستمزد"
  override val catBusinessSale = "فروش و درآمد پروژه"
  override val catInventory = "مصالح و کالا"
  override val catEquipment = "ابزار و تجهیزات"
  override val catRent = "اجاره کارگاه/انبار"
  override val catTaxFee = "عوارض، بیمه و کارمزد"
  override val personalTypeTransfer = "انتقال بین حساب‌ها"
  override val accTypeCash = "صندوق نقد"
  override val accTypeBank = "کارت / حساب بانکی"
  override val accTypeVault = "گاوصندوق"
  override val accTypeGoldFund = "صندوق طلا و ارز"
  override val instCash = "نقدی"
  override val instCard = "کارت به کارت"
  override val instTransfer = "پایا / شبا"
  override val instCheque = "چک صیادی"
  override val instPromissory = "سفته"
  override val commFromAccountLabel = "از حساب / صندوق مبدأ"
  override val commToAccountLabel = "به حساب / صندوق مقصد"
  override val commAccountLabel = "حساب / صندوق مرتبط"
  override val commInstrumentLabel = "ابزار پرداخت"
  override val commReferenceNoHint = "شماره سند / پیگیری / صیادی (اختیاری)"
  override val commDueDateLabel = "تاریخ سررسید"
  override val commDueDateOptionalHint = "تنظیم سررسید چک یا قسط (اختیاری)"
  override val commAddAccountBtn = "افزودن صندوق یا کارت"
  override val commAccountNameHint = "نام صندوق یا بانک (مثلاً کارت ملت)"
  override val commOpeningBalanceHint = "مانده اول دوره (تومان)"
  override val commBankNameHint = "نام بانک (اختیاری)"
  override val commCardLast4Hint = "۴ رقم آخر کارت (اختیاری)"
  override val commDefaultAccountLabel = "حساب پیش‌فرض"
  override val commTransferActionBtn = "انتقال بین صندوق"
  override val commNoAccountsText = "هنوز صندوق نقد یا حساب بانکی تعریف نکرده‌اید؛ با دکمه بالا اضافه کنید تا مانده دقیق هر صندوق محاسبه شود."
  override val commDueAlertsTitle = "هشدار سررسید چک‌ها و اقساط"
  override val commNoDueAlertsText = "چک یا بدهی سررسیددار باز ثبت نشده است."
  override val commOverdueBadge = "سررسید گذشته"
  override val commDueSoonBadge = "سررسید نزدیک"
  override val commUpcomingBadge = "در پیش رو"
  override val commPartyLedgerTitle = "دفتر معین اشخاص (طرف‌حساب‌ها)"
  override val commNoPartiesText = "با ثبت «طرف حساب» روی بدهی و طلب، مانده هر شخص اینجا تجمیع می‌شود."
  override val commNewVoucherShort = "سند جدید"
  override val commBalanceSheetTitle = "ترازنامه و صورت سود و زیان تجاری"
  override val commShareStatementBtn = "اشتراک ترازنامه"
  override val commSavingsRateLabel = "نرخ پس‌انداز"
  override val commLiquidityRatioLabel = "نسبت نقدینگی"
  override val commMonthlyTrendTitle = "روند ماهانه ورودی و مخارج"
  override val aiVoiceMicHint = "صحبت با هوش مصنوعی (ورودی صوتی)"
  override val aiVoiceListeningLabel = "در حال گوش دادن... فارسی یا ترکی صحبت کنید"
  override val aiVoiceHandsFreeLabel = "پخش صوتی خودکار"
  override val aiVoiceSpeakBtn = "پخش صدا"
  override val aiVoiceStopBtn = "توقف صدا"
  override val aiSpecialtyPacksBtn = "بسته‌های تخصصی"
  override val aiSpecialtyPacksTitle = "دانلود بسته‌های تخصصی هوش مصنوعی آفلاین"
  override val aiSpecialtyPacksSubtitle = "هر بخش تخصصی را جداگانه دانلود کنید تا هوش مصنوعی بدون اینترنت هم با عمق بالا راهنمایی کند."
  override val aiPackLawTitle = "وکیل تخصصی ایران (چک، سفته، کار)"
  override val aiPackLawDesc = "ماده ۲۳ چک صیادی، واخواست سفته، ماده ۱۴۸ قانون کار، قرارداد پیمانکاری و ثنا"
  override val aiPackAccTitle = "حسابدار تجاری و مالیات"
  override val aiPackAccDesc = "چندصندوقی، انتقال داخلی، کنترل سررسید چک و تحلیل ترازنامه و نقدینگی"
  override val aiPackTileTitle = "مهندس و استادکار موزائیک و سرامیک"
  override val aiPackTileDesc = "ملات استاندارد، شیب‌بندی، درز انبساط و قیمت‌گذاری متراژی"
  override val aiPackCoachTitle = "مربی زندگی، تورم و کنترل بدهی"
  override val aiPackCoachDesc = "محافظت از قدرت خرید، گلوله‌برفی بدهی و تعادل کار و زندگی"
  override val aiPackTradeTitle = "فرهنگ تجاری و کارگاهی ایران و ترکیه"
  override val aiPackTradeDesc = "اصطلاحات فنی ترکی/فارسی و مدیریت ریسک تبدیل لیر و تومان"
  override val aiPackDownloadBtn = "دانلود"
  override val aiPackUpdateBtn = "بروزرسانی"
  override val aiPackDeleteBtn = "حذف بسته"
  override val aiPackDownloadAllBtn = "دانلود همه بسته‌های تخصصی"
  override val aiPackArticlesUnit = "مقاله تخصصی"
  override val aiRetryBtn = "تلاش مجدد"
  override val aiErrorOnlineHint = "پاسخ آفلاین ثبت شد؛ برای دریافت پاسخ آنلاین جمنای دوباره امتحان کنید:"
  override val aiErrorTimeoutMsg = "پاسخ هوش مصنوعی آنلاین زمان‌بر شد. پیش‌نویس آفلاین ثبت شد و با اینترنت بعدی خودکار سینک می‌شود."
  override val aiErrorAppCheckMsg = "تایید امنیتی App Check برای هوش مصنوعی در انتظار بررسی است؛ پاسخ آفلاین آماده شد."
  override val aiErrorNetworkMsg = "ارتباط با سرور جمنای برقرار نشد (فیلتر یا قطعی مسیر). پیش‌نویس آفلاین ذخیره شد."
  override val commMultiCurrencyWorthTitle = "ارزش خالص چندارزی (قدرت خرید لحظه‌ای)"
  override val commGold18GramUnit = "گرم طلا ۱۸ عیار"
  override val commExportCsvBtn = "خروجی اکسل CSV"
  override val commOfficialInvoiceBtn = "صدور فاکتور رسمی"
  override val commInvoiceTitle = "صدور فاکتور فروش و پیمانکاری"
  override val commInvoiceNoLabel = "شماره فاکتور"
  override val commInvoiceCustomerHint = "نام کارفرما / مشتری"
  override val commInvoiceItemTitleHint = "شرح کالا یا خدمات (مثلاً موزائیک‌کاری کف)"
  override val commInvoiceQtyHint = "تعداد / متراژ"
  override val commInvoiceUnitPriceHint = "فی واحد (تومان)"
  override val commInvoiceAddItemBtn = "افزودن ردیف"
  override val commInvoiceTaxPctHint = "مالیات / ارزش افزوده (٪)"
  override val commInvoiceDiscountHint = "تخفیف (تومان)"
  override val commInvoiceNetTotalLabel = "جمع کل قابل پرداخت"
  override val commShareInvoiceBtn = "اشتراک‌گذاری فاکتور"
  override val commPartyStatementBtn = "ریزگردش حساب"
  override val commPartyStatementTitle = "صورت‌حساب معین طرف‌حساب"
  override val commBudgetsTitle = "سقف بودجه ماهانه مخارج"
  override val commBudgetsManageBtn = "تنظیم بودجه‌ها"
  override val commBudgetsEmptyHint = "برای کنترل خرج، سقف ماهانه هر دسته را تعیین کنید تا هنگام نزدیک شدن هشدار دهد."
  override val commBudgetOverBadge = "عبور از سقف!"
  override val commBudgetRemainingLabel = "مانده بودجه ماه"
  override val commBudgetCapHint = "سقف ماهانه (تومان)"
  override val workPeriodThisMonth = "این ماه"
  override val workPeriodLast30Days = "۳۰ روز اخیر"
  override val workProjectProfitTitle = "سودآوری و راندمان پروژه‌ها"
  override val workSharePayrollBtn = "صورت‌وضعیت کامل کارکرد"
  override val workExportCsvBtn = "خروجی کارکرد CSV"
  override val navFinance = "مالی و کارگاه"
  override val navAiStudio = "هوش مصنوعی"
  override val navVpn = "VPN"
  override val navKafinet = "کافی نت من"
  override val onlineBadge = "آنلاین"
  override val offlineBadge = "آفلاین"
  override val wifiMaskedAs4GDesc = "اتصال واقعی وای‌فای با نمایش 4G+ نورانی"
  override val alwaysRunningSectionTitle = "اجرای همیشگی و ظاهر اتصال شبکه"
  override val alwaysRunningSwitchLabel = "اجرای همیشگی اپلیکیشن در پس‌زمینه"
  override val alwaysRunningSwitchDesc = "برنامه با سرویس پایدار همیشه فعال می‌ماند."
  override val hideWifiAs4GSwitchLabel = "مخفی کردن آیکن وای‌فای و تبدیل به 4G+ با هاله نورانی"
  override val hideWifiAs4GSwitchDesc = "علاوه بر داخل برنامه، در نوار اعلان بالای گوشی و کاشی تنظیمات سریع آیکن 4G+ نمایش داده می‌شود (تغییر مستقیم آیکن پیش‌فرض سیستم اندروید بدون روت ممکن نیست، ولی با حالت شناور زیر روی کل صفحات گوشی نمایش داده می‌شود)."
  override val globalOverlaySwitchLabel = "نمایش 4G+ نورانی روی کل صفحات گوشی (حتی با برنامه بسته)"
  override val globalOverlaySwitchDesc = "نشانگر 4G+ با هاله نور و ذرات متحرک روی همه برنامه‌ها و صفحه اصلی کشیده و قابل جابجایی است."
  override val globalOverlayPermBtn = "تأیید مجوز نمایش روی همه برنامه‌ها"
  override val globalOverlayActiveBadge = "روی کل صفحات گوشی فعال است (نوار بالا + نشانگر شناور)"
  override val tgjuBuyPriceLabel = "قیمت خرید TGJU"
  override val alanchandBuyPriceLabel = "قیمت خرید الان‌چند"
  override val dashVpnShortcutTitle = "VPN اختصاصی (MLM)"
  override val dashKafinetShortcutTitle = "کافی نت من"
  override val dashLayoutShortcutTitle = "چیدمان و برش موزائیک"
  override val aiStudioTitle = "استودیو تربیت مدل هوش مصنوعی"
  override val aiTabChatTest = "گفتگو و تست"
  override val aiTabTrainStudio = "تربیت مدل"
  override val aiTabDownloadParts = "دانلود پارت‌ها"
  override val aiModelScoreLabel = "آمادگی مدل"
  override val aiPartsShortLabel = "پارت آفلاین"
  override val aiTrainingExamplesUnit = "نمونه آموزشی"
  override val aiOfflineModeOnBadge = "حالت آفلاین روی گوشی"
  override val aiCloudHybridBadge = "مدل پایه قوی ابری + آموزش شخصی"
  override val aiStarterTitle = "با مدل اختصاصی خودتان گفتگو کنید"
  override val aiBaseRuleTitle = "قانون اصلی و رفتار مدل شما (System Prompt)"
  override val aiBaseRuleHint = "مثلاً: همیشه دقیق، کوتاه، با ارقام و منطبق با قوانین ایران و کار موزائیک جواب بده..."
  override val aiTempStrict = "دقیق"
  override val aiTempBalanced = "متعادل"
  override val aiTempCreative = "خلاق"
  override val aiAddSampleTitle = "آموزش زوج سؤال و جواب به مدل"
  override val aiSamplePromptHint = "وقتی پرسیده شد (سؤال نمونه)..."
  override val aiSampleIdealHint = "مدل چطور جواب دهد؟"
  override val aiSampleNoteHint = "توضیح یا برچسب (اختیاری)"
  override val aiSampleWeightLabel = "اولویت"
  override val aiTrainExampleBtn = "ثبت در آموزش مدل"
  override val aiReinforceGoodDesc = "تقویت مثبت پاسخ"
  override val aiReinforceBadDesc = "پاسخ نیاز به اصلاح دارد"
  override val aiPartsOverviewTitle = "دانلود پارت به پارت مدل روی گوشی"
  override val aiPartsOverviewSubtitle = "تمام پارت‌های دانشی و وزن‌های شخصی شما روی حافظه گوشی ذخیره می‌شود تا بدون اینترنت پاسخ دهد."
  override val aiPartsReadyLabel = "پارت آماده"
  override val aiDownloadedSizeLabel = "حجم دانلودشده"
  override val aiDownloadAllPartsBtn = "دانلود ترتیبی همه ۵ پارت روی گوشی"
  override val aiPart1Title = "پارت ۱: هسته زبان و محاوره"
  override val aiPart1Desc = "ساختار درک پیام فارسی/ترکی و تطبیق لحن"
  override val aiPart2Title = "پارت ۲: حسابداری، کارکرد و نرخ ارز"
  override val aiPart2Desc = "منطق تحلیل سود و زیان، چک و تبدیل لیر"
  override val aiPart3Title = "پارت ۳: بسته حقوقی و قضایی ایران"
  override val aiPart3Desc = "ماده ۲۳ چک صیادی، سفته، قانون کار و ثنا"
  override val aiPart4Title = "پارت ۴: مهندسی موزائیک و اجرا"
  override val aiPart4Desc = "استاندارد ملات، شیب‌بندی، برش و متراژ"
  override val aiPart5Title = "پارت ۵: وزن‌ها و آموزش‌های شخصی شما"
  override val aiPart5Desc = "ذخیره قوانین و زوج‌های آموزشی خودتان برای اجرای آفلاین"
  override val vpnTabConnectLabel = "اتصال"
  override val vpnTabNodesLabel = "سرورها"
  override val vpnTabConfigStudioLabel = "استودیو"
  override val vpnTabServerStudioLabel = "سرور"
  override val vpnConnectedTitle = "متصل است"
  override val vpnDisconnectedTitle = "متصل نیست"
  override val vpnDefaultProfileHint = "مسیریاب هوشمند MLM آماده اتصال"
  override val vpnTrafficLabel = "ترافیک"
  override val vpnSplitModeTitle = "حالت تفکیک ترافیک (Split-Tunnel)"
  override val vpnSplitAutoGeoLabel = "ایران مستقیم + جهان"
  override val vpnSplitGlobalLabel = "همه از تونل"
  override val vpnSplitIranBypassLabel = "بای‌پس ایران"
  override val vpnEnginesTitle = "موتورهای اختصاصی MLM VPN"
  override val vpnScanPingBtn = "اسکن پینگ واقعی"
  override val vpnAddCustomNodeBtn = "افزودن سرور"
  override val vpnNoNodesText = "هنوز سروری اضافه نشده؛ از تب استودیو لینک اشتراک یا کانفیگ وارد کنید یا سرور دستی بسازید."
  override val vpnSubscriptionTitle = "همگام‌سازی لینک اشتراک (Subscription)"
  override val vpnSubUrlHint = "لینک اشتراک (https://...)"
  override val vpnSyncSubBtn = "دریافت سرورهای اشتراک"
  override val vpnImportUriTitle = "ورود کانفیگ (VLESS / VMess / Trojan / SS / WG)"
  override val vpnImportUriHint = "لینک کانفیگ، متن Base64 یا تنظیمات WireGuard را اینجا بچسبانید..."
  override val vpnImportBtn = "ذخیره کانفیگ‌ها"
  override val vpnExportProfileTitle = "خروجی اختصاصی سرور انتخابی"
  override val vpnCopyUriBtn = "کپی URI"
  override val vpnExportJsonBtn = "خروجی JSON"
  override val vpnExportJsonTitle = "تنظیمات JSON و Fragment"
  override val vpnCopyBtn = "کپی"
  override val vpnStudioControlTitle = "کنترل‌پنل سرور MLM Studio"
  override val vpnStudioControlSubtitle = "فایل‌های پوشه server/vpn-studio را روی Cloudflare Worker دیپلو کرده و به این بخش وصل کنید."
  override val vpnStudioUrlHint = "آدرس سرور Studio (مثلاً https://.../mlmvpn)"
  override val vpnStudioTokenHint = "توکن Bearer (اختیاری)"
  override val vpnConnectStudioBtn = "اتصال و همگام‌سازی نودهای استودیو"
  override val vpnBypassDomainsTitle = "دامنه‌های مستقیم ایران (Bypass)"
  override val vpnBypassDomainsHint = "دامنه‌ها با کاما (مثلاً tgju.org,alanchand.com)"
  override val vpnNodeNameHint = "نام سرور"
  override val kafinetHeroTitle = "پیشخوان خدمات آنلاین کافی نت من"
  override val kafinetHeroSubtitle = "ثبت خدمات قضایی ثنا، مالیات، خودرو، سجام و پیگیری زنده با پنل مدیریت وب"
  override val kafinetOpenSiteBtn = "سایت مرجع"
  override val kafinetSubCatalog = "میز خدمات"
  override val kafinetSubOrders = "سفارش‌های من"
  override val kafinetSearchHint = "جستجو در خدمات (ثنا، خلافی، مالیات...)"
  override val kafinetDocsNeededLabel = "مدارک لازم"
  override val kafinetHoursUnit = "ساعت"
  override val kafinetRequestServiceBtn = "ثبت سفارش"
  override val kafinetNoOrdersText = "هنوز سفارشی ثبت نشده است. از میز خدمات یک سرویس انتخاب کنید."
  override val kafinetAdminReplyLabel = "پاسخ پنل مدیریت کافی‌نت:"
  override val kafinetStatusPending = "در انتظار بررسی"
  override val kafinetStatusInProgress = "در حال انجام"
  override val kafinetStatusNeedsInfo = "نیاز به مدرک"
  override val kafinetStatusCompleted = "تکمیل شده"
  override val kafinetStatusRejected = "رد شده"
  override val kafinetApplicantHint = "نام و نام خانوادگی متقاضی"
  override val kafinetNationalIdHint = "کد ملی یا شماره پیگیری"
  override val kafinetDescriptionHint = "توضیحات درخواست"
  override val kafinetAttachPhotoBtn = "عکس مدرک"
  override val kafinetAttachDocBtn = "فایل PDF/سند"
  override val kafinetSubmitOrderBtn = "ثبت نهایی سفارش"
}

object TrStrings : AppStrings {
  override val language = AppLanguage.TURKISH
  override val appName = "Araçlarım"
  override val versionBadge = "Sürüm 3"
  override val statusOnlineSynced = "Çevrimiçi ve Senkron"
  override val statusPendingSync = "Senkronizasyon bekleniyor..."
  override val statusOfflineSaved = "Çevrimdışı Mod • Cihaza Kayıtlı"
  override val liveLiraRateTitle = "Canlı TL Kuru (TGJU & Alanchand)"
  override val liveRateAutoLabel = "TGJU ve Alanchand'dan canlı kuru otomatik güncelle"
  override val refreshRateBtn = "Anlık Güncelle"
  override val fetchingRateLabel = "Alınıyor..."
  override val liveTomanEquivalent = "Anlık Toman Karşılığı"
  override val rateSourceLabel = "Kur Kaynağı"
  override val cloudSyncTitle = "Araçlarım Bulut Yedekleme"
  override val cloudSyncSubtitle = "Google ile bir kez giriş yapın; ardından tamamen çevrimdışı çalışın, internet gelince veriler otomatik senkronize olur."
  override val signInWithGoogle = "Google ile Giriş Yap"
  override val googleSignInErrorPrefix = "Google giriş hatası: "
  override val loginTitle = "Araçlarım Giriş"
  override val loginSubtitle = "Döşeme planlama, puantaj ve hedef kasa asistanı"
  override val usernameLabel = "Kullanıcı Adı"
  override val passwordLabel = "Şifre"
  override val loginButton = "Uygulamaya Gir"
  override val biometricUnlockBtn = "Parmak İzi ile Hızlı Giriş"
  override val biometricPromptTitle = "Biyometrik Güvenli Giriş"
  override val biometricPromptSubtitle = "Araçlarım kilidini açmak için parmağınızı okutun"
  override val biometricSwitchLabel = "Parmak izi / Yüz tanıma ile giriş"
  override val defaultCredHint = "Varsayılan: Kullanıcı adı admin, Şifre admin"
  override val invalidCredentialsError = "Kullanıcı adı veya şifre hatalı."
  override val navLayout = "Döşeme"
  override val navAccounting = "İş Muhasebesi"
  override val navReportsAndSite = "Rapor & Hedef"
  override val navBanks = "Bankalar"
  override val navSettings = "Ayarlar"
  override val layoutSetupTab = "Ölçüler"
  override val layoutBlueprintTab = "Canlı Plan"
  override val layoutCutReportTab = "Kesim Listesi"
  override val accountingHeader = "İşçi Puantajı ve Muhasebe"
  override val logWorkDayBtn = "İş Günü Ekle"
  override val logPaymentBtn = "Ödeme Alındı"
  override val repeatLastDayBtn = "Son Günü Tekrarla"
  override val quickSettleBtn = "Hızlı Kapat"
  override val shareStatementBtn = "Hesap Özeti"
  override val quickTodayUnloggedTitle = "Bugün henüz kaydedilmedi"
  override val quickLogTodayWorkBtn = "Bugünü Çalışıldı Kaydet"
  override val quickLogTodayHolidayBtn = "Bugünü Tatil Kaydet"
  override val editWorkDayTitle = "İş Gününü Düzenle"
  override val editPaymentTitle = "Ödemeyi Düzenle"
  override val searchLedgerHint = "Usta, şantiye veya not ara..."
  override val totalEarnedLabel = "Toplam Hakediş"
  override val totalReceivedLabel = "Toplam Tahsilat"
  override val netBalanceLabel = "Kalan Bakiye"
  override val totalAreaWorkedLabel = "Toplam Döşenen Alan"
  override val statusCreditor = "Alacaklı"
  override val statusSettled = "Hesap Kapalı"
  override val statusDebtor = "Avans / Fazla Ödeme"
  override val workedTodayQuestion = "Bu günün çalışma durumunu seçin:"
  override val workedYes = "Çalışıldı"
  override val workedNoHoliday = "Tatil / Boş Gün"
  override val shiftFullDay = "Tam Gün"
  override val shiftHalfDay = "Yarım Gün"
  override val shiftOvertime = "Mesai (1.5×)"
  override val selectDateLabel = "Tarih (Şemsi & Miladi)"
  override val selectCraftsmanLabel = "Usta / İşveren Seçimi"
  override val noCraftsmenHint = "Ayarlardan usta ekleyin veya isim yazın"
  override val dailyWageLiraLabel = "Bugünkü Yevmiye (TL)"
  override val bonusOrDeductionLiraLabel = "Prim / Avans Kesinti (TL)"
  override val dailyAreaSqmLabel = "Bugünkü Metraj (m² - isteğe bağlı)"
  override val optionalWorkPhotoBtn = "Bugünkü Şantiye Fotoğrafı Ekle (İsteğe Bağlı)"
  override val changeWorkPhotoBtn = "Fotoğrafı Değiştir"
  override val removePhotoBtn = "Fotoğrafı Kaldır"
  override val projectSiteLabel = "Proje / Şantiye Adı"
  override val noteLabel = "Açıklama"
  override val saveLabel = "Kaydet"
  override val editLabel = "Düzenle"
  override val cancelLabel = "İptal"
  override val deleteLabel = "Sil"
  override val filterAll = "Tümü"
  override val filterWorked = "İş Günleri"
  override val filterHoliday = "Tatiller"
  override val filterPayments = "Ödemeler"
  override val paymentAmountLiraLabel = "Alınan Tutar (TL)"
  override val paymentAmountTomanLabel = "Alınan Tutar (Toman)"
  override val inputInLiraLabel = "TL ile"
  override val inputInTomanLabel = "Toman ile"
  override val paymentMethodLabel = "Ödeme Yöntemi"
  override val methodCash = "Nakit"
  override val methodCard = "Kart"
  override val methodTransfer = "Havale / EFT"
  override val methodLira = "Türk Lirası"
  override val craftsmenBalancesTitle = "Usta Bazlı Hesap Durumu"
  override val workedDaysUnit = "İş günü"
  override val offDaysUnit = "Tatil"
  override val emptyLedgerText = "Henüz kayıt yok. 'İş Günü Ekle' düğmesiyle başlayın."
  override val targetFundTitle = "Hedef Kasa ve Süre Sayacı"
  override val targetFundSectionTitle = "Kasa Hedefi ve Kalış Süresi"
  override val savingsGoalLiraLabel = "Kasa Hedefi (Türk Lirası)"
  override val cycleDaysLabel = "Hedef / Kalış Süresi (Gün)"
  override val cycleStartDateLabel = "Dönem Başlangıç Tarihi"
  override val restartCycleTodayBtn = "Bugünden Yeni Dönem Başlat"
  override val saveGoalSettingsBtn = "Hedef ve Süreyi Kaydet"
  override val daysRemainingLabel = "Kalan Gün"
  override val daysElapsedLabel = "Geçen Gün"
  override val dayUnit = "gün"
  override val remainingToGoalLabel = "Hedefe Kalan"
  override val requiredDailyPaceLabel = "Gereken Günlük Ort."
  override val currentDailyPaceLabel = "Mevcut Günlük Hız"
  override val estimatedWorkDaysNeededLabel = "Gereken İş Günü"
  override val pacingAheadLabel = "Planın Önünde"
  override val pacingOnTrackLabel = "Planla Uyumlu"
  override val pacingBehindLabel = "Hızlanmak Gerekiyor"
  override val goalReachedLabel = "Kasa Hedefine Ulaşıldı!"
  override val goalMetricBalance = "Kalan Bakiye"
  override val goalMetricEarned = "Toplam Hakediş"
  override val goalMetricReceived = "Tahsilat"
  override val cycleEndLabel = "Dönem Sonu"
  override val goalSimulatorTitle = "Hedef Kasa Simülatörü"
  override val goalSimulatorWeeklyDaysLabel = "Haftalık Çalışma Günü:"
  override val projectedEndAmountLabel = "Dönem Sonu Tahmini Kasa"
  override val autoCalcGoalDaysLabel = "Gün sayısını varsayılan yevmiyeye göre otomatik hesapla"
  override val totalRequiredWorkDaysLabel = "Hedef İçin Toplam İş Günü"
  override val loggedWorkSummaryLabel = "Kayıtlı İş & Tatil Günü"
  override val projectedFinishDateLabel = "Tahmini Hedefe Ulaşma Tarihi"
  override val wageDivisionHintLabel = "Ayarlardaki varsayılan günlük yevmiyeye göre"
  override val datePickerTitle = "Profesyonel Tarih Seçici"
  override val jalaliTab = "Şemsi Takvim"
  override val gregorianTab = "Miladi Takvim"
  override val todayBtn = "Bugün"
  override val confirmDateBtn = "Tarihi Onayla"
  override val reportsSubTab = "Rapor & Hedef"
  override val attendanceSubTab = "Puantaj Takvimi"
  override val photosSubTab = "Şantiye Galeri"
  override val allCraftsmenOption = "Tüm Ustalar"
  override val workedVsOffTitle = "Çalışma ve Tatil Oranı"
  override val earningsVsPaymentsChartTitle = "Ustalara Göre Hakediş ve Tahsilat (TL)"
  override val shareReportBtn = "Raporu Paylaş"
  override val monthlySummaryTitle = "Aylık Puantaj ve Ödeme Görünümü"
  override val attendanceRateLabel = "Çalışma Oranı"
  override val tapDayToLogHint = "Detayları görmek veya puantaj girmek için güne dokunun"
  override val addSitePhotoBtn = "Bina / Şantiye Fotoğrafı Ekle"
  override val photoTitleLabel = "Bina veya Proje Başlığı"
  override val photoCaptionLabel = "Fotoğraf Açıklaması"
  override val pickPhotoFromGallery = "Galeriden Fotoğraf Seç"
  override val noPhotosYet = "Henüz fotoğraf yok. İş günü eklerken veya buradan fotoğraf ekleyebilirsiniz."
  override val settingsTitle = "Ayarlar ve Yönetim"
  override val themeSectionTitle = "Tema ve Görünüm Seçimi"
  override val themeSectionSubtitle = "Beğendiğiniz temayı seçin; tüm ekranlar animasyonla güncellenir"
  override val languageSectionTitle = "Uygulama Dili (Çift Dilli)"
  override val securitySectionTitle = "Güvenlik, Şifre ve Parmak İzi"
  override val newUsernameLabel = "Yeni Kullanıcı Adı"
  override val newPasswordLabel = "Yeni Şifre"
  override val updateCredentialsBtn = "Kullanıcı Adı ve Şifreyi Güncelle"
  override val credentialsUpdatedMsg = "Kullanıcı adı ve şifre güncellendi."
  override val lockAppNowBtn = "Kilitle ve Giriş Ekranına Dön"
  override val appLockSwitchLabel = "Açılışta giriş ekranını göster"
  override val financeDefaultsSectionTitle = "Varsayılan Yevmiye (TL) ve Canlı Kur"
  override val defaultWageLiraSettingLabel = "Varsayılan Günlük Yevmiye (TL)"
  override val liraRateSettingLabel = "Güncel 1 TL = Toman Kuru"
  override val saveFinanceDefaultsBtn = "Finansal Ayarları Kaydet"
  override val craftsmenSectionTitle = "Usta Listesi Yönetimi"
  override val addCraftsmanBtn = "Usta Ekle"
  override val craftsmanNameLabel = "Usta Adı Soyadı"
  override val craftsmanSpecialtyLabel = "Uzmanlık (örn. Mozaik Ustası)"
  override val craftsmanPhoneLabel = "Telefon"
  override val craftsmanWageLiraHint = "Özel Yevmiye TL (0 = Varsayılan)"
  override val cloudAccountSectionTitle = "Google Bulut Hesabı"
  override val signOutGoogleBtn = "Google Hesabından Çıkış"
  override val tomanUnit = "Toman"
  override val liraUnit = "TL"
  override val sqmUnit = "m²"
  override val daysUnit = "gün"
  override val calcHeroLive = "Anlık Proje Hesabı"
  override val calcExactTiles = "Net Mozaik"
  override val calcFullCut = "Tam / Kesim"
  override val calcOpenBlueprint = "Canlı Döşeme ve Derz Planını Gör"
  override val calcRoomDimensions = "Alan Ölçüleri (Oda veya Zemin)"
  override val calcUnitCm = "Santimetre"
  override val calcUnitM = "Metre"
  override val calcLengthLabel = "Uzunluk"
  override val calcWidthLabel = "Genişlik"
  override val calcTileSpecs = "Mozaik Ölçüleri ve Derz Aralığı"
  override val calcTileLengthLabel = "Mozaik Boyu (cm)"
  override val calcTileWidthLabel = "Mozaik Eni (cm)"
  override val calcGroutLabel = "Derz Aralığı (Milimetre)"
  override val calcPatternTitle = "Döşeme Deseni"
  override val calcOrientationTitle = "Mozaik Yönü"
  override val calcStartStrategyTitle = "Başlangıç Noktası Stratejisi"
  override val calcWasteMarginTitle = "Satın Alma Fire / Güvenlik Payı:"
  override val blueprintUniformGrout = "Eşit Derz"
  override val blueprintStartGuideToggle = "Başlangıç"
  override val blueprintCutSizeToggle = "Kesim Ölçüsü"
  override val blueprintRulerToggle = "Cetvel"
  override val blueprintPiecesCount = "parça"
  override val summaryStartCardTitle = "En Az Kesim İçin Başlangıç Noktası"
  override val summaryBuyExact = "Net Gerekli"
  override val summaryWithWaste = "Önerilen Alım"
  override val summaryFullTiles = "Tam Mozaik"
  override val summaryCutPieces = "Kesilecek Parça"
  override val summaryCutSchedule = "Detaylı Kesim Listesi"
  override val summaryZeroCuts = "Harika! Kesim gerekmiyor, tüm mozaikler tam olarak sığıyor."
  override val cbiBanksSectionTitle = "Canlı Aktif Banka Takibi (ve.cbi.ir)"
  override val cbiBanksSectionSubtitle = "ve.cbi.ir üzerinden aktif kredi kayıt banka ve şubelerini otomatik takip edin"
  override val cbiAutoSyncSwitchLabel = "Otomatik Canlı Senkronizasyon (Auto-Sync)"
  override val cbiIntervalLabel = "Otomatik kontrol sıklığı:"
  override val cbiCheckNowBtn = "Şimdi Kontrol Et"
  override val cbiOpenBanksTabBtn = "Bankaları Gör Sekmesini Aç"
  override val cbiModeListTab = "Banka ve Şube Listesi"
  override val cbiModeLivePortalTab = "Canlı ve.cbi.ir Tarayıcı"
  override val cbiSearchBankHint = "Banka veya şube adı ara..."
  override val cbiActiveBanksCountLabel = "Aktif Banka"
  override val cbiActiveBranchesCountLabel = "Şube Sayısı"
  override val cbiLastCheckLabel = "Son Kontrol:"
  override val cbiNeverCheckedLabel = "Henüz kontrol edilmedi"
  override val cbiSyncingNowLabel = "ve.cbi.ir kontrol ediliyor..."
  override val cbiNewBankBadge = "Yeni"
  override val cbiSelectedBankLabel = "Sistemde seçilen banka:"
  override val cbiCaptchaGateTitle = "ve.cbi.ir Genel Banka Durumu Kontrolü"
  override val cbiCaptchaGateBody = "Kimlik ve güvenlik kodu sınırlamasına takılmamak için uygulama doğrudan genel banka servislerini tarar. Gerekirse aşağıdaki düğme ile kimlik bilgisi girmeden genel sayfayı canlı kontrol edebilirsiniz."
  override val cbiOpenLivePortalBtn = "Genel ve.cbi.ir Sayfasını Aç"
  override val cbiLivePortalHint = "Sayfadaki açık banka listeleri ve tablolar her 2 saniyede otomatik taranır (kimlik gerekmez)."
  override val cbiNoBanksMatchSearch = "Aramanızla eşleşen banka veya şube bulunamadı."
  override val cbiStandaloneBranchesTitle = "Tespit Edilen Aktif Şubeler"
  override val cbiOfflineWaitingMsg = "İnternet bağlantısı yok; bağlanınca otomatik kontrol devam eder."
  override val cbiErrorRetryMsg = "ve.cbi.ir doğrudan yanıt vermedi; otomatik denemeler sürüyor."
  override val cbiDisclaimerText = "Veriler doğrudan https://ve.cbi.ir adresinden okunmaktadır"
  override val liveMarketPulseTitle = "Canlı Piyasa (TL / USD / Altın)"
  override val liveTryLabel = "Türk Lirası"
  override val liveUsdLabel = "ABD Doları"
  override val liveGold18Label = "18 Ayar Altın"
  override val rateSourceSelectorTitle = "Canlı Fiyat Kaynağı"
  override val rateSourceBothLabel = "İkisi (Ortalama)"
  override val rateSourceTgjuLabel = "TGJU"
  override val rateSourceAlanchandLabel = "Alanchand"
  override val savingsGoalTomanLabel = "Kasa Hedefi (Toman)"
  override val liveLiraEquivalent = "TL Karşılığı"
  override val navDashboard = "Panel"
  override val navPersonalFinance = "Kişisel & AI"
  override val dashExecutiveBadge = "Yönetim Merkezi"
  override val dashSubtitle = "Finans, kişisel hedefler, canlı piyasa, bankalar ve yapay zeka danışmanı"
  override val dashWorkLedgerTitle = "Şantiye İş Alacağı"
  override val dashPersonalNetTitle = "Kişisel Net Varlık"
  override val dashQuickHubTitle = "Hızlı Erişim Modülleri"
  override val dashAiShortcutTitle = "Yapay Zeka Kariyer & Finans Koçu"
  override val dashAiShortcutSubtitle = "Harcama analizi, satın alma planı ve mesleki gelir artışı"
  override val dashReportsShortcutTitle = "Rapor, Takvim ve Şantiye Galeri"
  override val dashBanksShortcutTitle = "Canlı Aktif Bankalar (ve.cbi.ir)"
  override val dashSettingsShortcutTitle = "Ayarlar, Tema ve Kur Kaynağı"
  override val dashOpenModuleBtn = "Aç"
  override val personalHeaderTitle = "Kişisel Akıllı Muhasebe"
  override val personalIndependentNote = "Günlük iş yevmiyesinden tamamen bağımsız — nakit bakiye, borç, alacak, harcama ve satın alma hedefleri"
  override val personalSubOverview = "Kişisel Defter"
  override val personalSubBrain = "Akıllı Analiz & Hedef"
  override val personalSubAiChat = "AI Koç"
  override val personalCashLabel = "Mevcut Nakit Bakiye"
  override val personalNetWorthLabel = "Net Kişisel Varlık"
  override val personalDebtsLabel = "Açık Borçlar"
  override val personalReceivablesLabel = "Açık Alacaklar"
  override val personalExpensesLabel = "Toplam Harcama"
  override val personalInflowLabel = "Toplam Giriş"
  override val personalTypeBalanceIn = "Nakit Girişi / Bakiye"
  override val personalTypeExpense = "Harcama / Gider"
  override val personalTypeDebt = "Borcum"
  override val personalTypeReceivable = "Alacağım"
  override val personalAddEntryBtn = "Kişisel Kayıt Ekle"
  override val personalEditEntryTitle = "Kişisel Kaydı Düzenle"
  override val personalEntryTitleHint = "Başlık (ör. Market, Kart bakiyesi, Borç)"
  override val personalCounterpartyHint = "Karşı Taraf (İsteğe Bağlı)"
  override val personalCategoryLabel = "Kategori"
  override val personalAmountTomanHint = "Tutar (Toman)"
  override val personalSettledBadge = "Kapandı"
  override val personalOpenBadge = "Açık"
  override val personalMarkSettledLabel = "Durumu Değiştir"
  override val personalGoalsTitle = "Kişisel Satın Alma Hedefleri"
  override val personalAddGoalBtn = "Satın Alma Hedefi Ekle (ör. Buzdolabı)"
  override val personalGoalTitleHint = "Hedef Başlığı (ör. Buzdolabı Alımı)"
  override val personalGoalTargetHint = "Hedef Fiyat (Toman)"
  override val personalGoalSavedHint = "Biriktirilen Tutar (Toman)"
  override val personalAddSavingsBtn = "+ Birikim Ekle"
  override val personalMastermindTitle = "Akıllı Harcama Analizi ve Hedef Rotası"
  override val personalMastermindPotentialLabel = "Aylık Önerilen Tasarruf Potansiyeli:"
  override val personalTrimSuggestionPrefix = "Hedefli azaltma"
  override val personalReadyToBuyBadge = "Mevcut nakit ile alınabilir!"
  override val personalPaceCurrentLabel = "Mevcut Hız"
  override val personalPaceOptimizedLabel = "Tasarruf Planıyla"
  override val personalNoEntriesText = "Henüz kişisel gelir, harcama, borç veya alacak kaydı yok."
  override val personalNoGoalsText = "Akıllı tasarruf planı oluşturmak için bir satın alma hedefi ekleyin."
  override val catFood = "Gıda & Market"
  override val catHousing = "Konut & Kira"
  override val catTransport = "Ulaşım & Yakıt"
  override val catBills = "Faturalar"
  override val catFamily = "Aile"
  override val catHealth = "Sağlık"
  override val catLeisure = "Keyfi & Azaltılabilir"
  override val catSavings = "Birikim & Yatırım"
  override val catOther = "Diğer Giderler"
  override val aiCounselorTitle = "Yapay Zeka Finans ve Kariyer Danışmanı"
  override val aiCounselorSubtitle = "Harcama alışkanlıklarınıza göre tasarruf ve mesleki gelişim rehberi"
  override val aiQuickAnalyzeGoal = "Satın alma hedefime nasıl daha hızlı ulaşırım?"
  override val aiQuickCareerAdvice = "Mozaik ustalığında gelirimi nasıl artırırım?"
  override val aiQuickDebtPlan = "Borç kapatma ve alacak tahsilat planı öner"
  override val aiInputPlaceholder = "Harcama, tasarruf veya kariyer sorunuzu yazın..."
  override val aiSendBtnLabel = "Gönder"
  override val aiClearChatLabel = "Yeni Sohbet"
  override val aiThinkingLabel = "Danışman verilerinizi analiz ediyor..."
  override val aiModeFriendLabel = "Dost & Analist"
  override val aiModeFinanceLabel = "Finans Dehası"
  override val aiModeLawyerLabel = "İranlı Avukat"
  override val aiModeCareerLabel = "Kariyer Koçu"
  override val aiTeachMemoryBtn = "AI Eğitim & Hafıza"
  override val aiMemorySheetTitle = "Öğretilebilir Yapay Zeka Hafızası"
  override val aiMemorySheetSubtitle = "Yapay zekaya kişisel kurallar, alışkanlıklar veya hukuki durumlar öğretin; ayrıca sohbetlerden kişiliğinizi otomatik öğrenir."
  override val aiMemoryTitleHint = "Başlık (ör. Konuşma tarzım, İş hedefim, Çek davası)"
  override val aiMemoryContentHint = "Akıllı dostunun her zaman hatırlaması gereken detay..."
  override val aiMemorySaveBtn = "Kalıcı Hafızaya Kaydet"
  override val aiMemoryUserTaughtBadge = "Sizin Öğrettiğiniz"
  override val aiMemoryAutoLearnedBadge = "AI Tarafından Öğrenildi"
  override val aiMemoryEmptyText = "Henüz öğretilmiş bir not yok. Aşağıdan ekleyebilirsiniz."
  override val aiCatTrait = "Kişilik & Özellik"
  override val aiCatBehavior = "Alışkanlık & Davranış"
  override val aiCatTaughtRule = "AI Kuralı / Öğreti"
  override val aiCatLegalMatter = "Hukuki Konu"
  override val aiCatPersonalFact = "Kişisel Bilgi"
  override val aiOfflineDraftBadge = "Hızlı Çevrimdışı Yanıt • Online Eşitlenecek"
  override val aiPendingQueueBadge = "İnternet gelince canlı yanıt için sırada"
  override val aiQuickLawyerContract = "Mozaik taşeronluk sözleşmesinde kritik maddeler"
  override val aiQuickLawyerCheck = "Karşılıksız Sayyad çeki ve hızlı icra takibi"
  override val aiQuickFriendAnalyze = "Beni tanıyan bir dost gibi finansal ve iş durumumu analiz et"
  override val ipRouterTitle = "Akıllı IP Yönlendirici ve Temiz IP Listesi"
  override val ipRouterSubtitle = "VPN açıkken İran siteleri için akıllı bypass, canlı temiz IP listesi indirme ve gerçek gecikme testi"
  override val ipAutoMaintainSwitch = "Temiz IP listesini otomatik güncelle ve test et"
  override val ipModeAutoSmart = "Akıllı Oto"
  override val ipModeDirectNonVpn = "Doğrudan İran"
  override val ipModeCleanProxy = "Temiz Proxy"
  override val ipModeSystemDefault = "Sistem"
  override val ipVpnDetectedBadge = "VPN Açık • İran Ayrımı Aktif"
  override val ipDirectNetworkBadge = "Doğrudan Ağ"
  override val ipIranPortalRouteLabel = "İran Portalları (CBI/TGJU)"
  override val ipGlobalAiRouteLabel = "Küresel & AI Hattı"
  override val ipRouteReachable = "Erişilebilir"
  override val ipRouteBlocked = "Alternatif Gerekli"
  override val ipRefreshProbeBtn = "Temiz IP Tara & Test Et"
  override val ipAddCustomNodeBtn = "Özel IP:Port Ekle"
  override val ipOpenDeviceVpnBtn = "Cihaz VPN Ayarları"
  override val ipCustomHostHint = "IP adresi (ör. 185.x.x.x)"
  override val ipCustomPortHint = "Port (ör. 8080 veya 1080)"
  override val ipRoleIranLabel = "İran Portalı"
  override val ipRoleGlobalLabel = "Küresel / AI"
  override val ipHealthyNodesCountLabel = "Aktif Sağlıklı IP"
  override val ipNoNodesText = "Canlı listeden temiz IP taramak için Tara düğmesine basın veya kendi IP adresinizi ekleyin."
  override val offlineArchiveTitle = "Parça Parça Çevrimdışı İndirme"
  override val offlineArchiveSubtitle = "İş defteri, kişisel finans, piyasa/bankalar ve AI + hukuk paketini internetsiz kullanım için indirin"
  override val offlineDownloadAllBtn = "Tüm Bölümleri Çevrimdışı İndir"
  override val offlineDownloadingLabel = "Paketler kaydediliyor..."
  override val offlineSectionWork = "İş Puantajı ve Ödemeler"
  override val offlineSectionPersonal = "Kişisel Muhasebe ve Hedefler"
  override val offlineSectionMarketBanks = "Canlı Kur, CBI Bankalar ve Temiz IP"
  override val offlineSectionAiLegal = "AI Hafıza, Sohbet ve Hukuk Paketi"
  override val offlineReadyBadge = "Çevrimdışı Hazır"
  override val offlineNotDownloadedBadge = "İndirilmedi"
  override val offlineItemsUnit = "kayıt"
  override val offlineLastSavedLabel = "Son tam indirme:"
  override val vpnTunnelConnectedTitle = "Akıllı Bölünmüş VPN Bağlı"
  override val vpnTunnelDisconnectedTitle = "Akıllı VPN Tüneli Kapalı"
  override val vpnAutoGeoSubtitle = "İran siteleri (CBI & TGJU) doğrudan İran IP • AI & Global temiz IP üzerinden"
  override val vpnConnectBtn = "Akıllı Bağlan"
  override val vpnDisconnectBtn = "VPN Kes"
  override val vpnIrDirectCountLabel = "İran Doğrudan"
  override val vpnGlobalRoutedCountLabel = "Küresel Hat"
  override val vpnLastDecisionLabel = "Son Karar"
  override val vpnQuickPillLabel = "Akıllı Bölünmüş IP Tüneli"
  override val cbiPortalLoadErrorTitle = "ve.cbi.ir şu an yüklenemedi"
  override val cbiPortalLoadErrorBody = "Yabancı VPN açıksa kapatın veya İran sitelerini doğrudan geçirmek için Akıllı Bölünmüş VPN'i açın."
  override val personalSubAccounts = "Kasa & Cari"
  override val personalSearchHint = "Başlık, cari kişi, belge no veya not ara..."
  override val catSalary = "Maaş / Gelir"
  override val catBusinessSale = "Proje / Satış Geliri"
  override val catInventory = "Malzeme & Stok"
  override val catEquipment = "Alet & Ekipman"
  override val catRent = "Atölye / Depo Kirası"
  override val catTaxFee = "Vergi, Sigorta & Komisyon"
  override val personalTypeTransfer = "Hesaplar Arası Virman"
  override val accTypeCash = "Nakit Kasa"
  override val accTypeBank = "Banka / Kart"
  override val accTypeVault = "Çelik Kasa"
  override val accTypeGoldFund = "Altın / Döviz Kasası"
  override val instCash = "Nakit"
  override val instCard = "Kart"
  override val instTransfer = "Havale / EFT"
  override val instCheque = "Çek (Sayyad)"
  override val instPromissory = "Senet"
  override val commFromAccountLabel = "Çıkış Hesabı / Kasa"
  override val commToAccountLabel = "Hedef Hesap / Kasa"
  override val commAccountLabel = "İlgili Kasa / Banka"
  override val commInstrumentLabel = "Ödeme Aracı"
  override val commReferenceNoHint = "Belge / Dekont / Çek No (İsteğe Bağlı)"
  override val commDueDateLabel = "Vade Tarihi"
  override val commDueDateOptionalHint = "Çek veya taksit vadesi seç (İsteğe Bağlı)"
  override val commAddAccountBtn = "Kasa veya Banka Ekle"
  override val commAccountNameHint = "Kasa / Banka Adı (ör. Nakit Kasa)"
  override val commOpeningBalanceHint = "Açılış Bakiyesi (Toman)"
  override val commBankNameHint = "Banka Adı (İsteğe Bağlı)"
  override val commCardLast4Hint = "Kart Son 4 Hane"
  override val commDefaultAccountLabel = "Varsayılan Hesap"
  override val commTransferActionBtn = "Virman Yap"
  override val commNoAccountsText = "Henüz nakit kasa veya banka hesabı eklenmedi; her kasanın net bakiyesini görmek için yukarıdan ekleyin."
  override val commDueAlertsTitle = "Çek & Taksit Vade Uyarıları"
  override val commNoDueAlertsText = "Açık vadeli çek veya taksit bulunmuyor."
  override val commOverdueBadge = "Vadesi Geçti"
  override val commDueSoonBadge = "Yaklaşıyor"
  override val commUpcomingBadge = "İleri Vade"
  override val commPartyLedgerTitle = "Cari Hesaplar (Kişi Bazlı)"
  override val commNoPartiesText = "Borç veya alacaklarda karşı taraf adı girdikçe kişi bazlı bakiye burada birikir."
  override val commNewVoucherShort = "Yeni Fiş"
  override val commBalanceSheetTitle = "Ticari Bilanço & Gelir Tablosu"
  override val commShareStatementBtn = "Özeti Paylaş"
  override val commSavingsRateLabel = "Tasarruf Oranı"
  override val commLiquidityRatioLabel = "Likidite Oranı"
  override val commMonthlyTrendTitle = "Aylık Nakit Akış Trendi"
  override val aiVoiceMicHint = "Yapay Zeka ile Sesli Konuş"
  override val aiVoiceListeningLabel = "Dinleniyor... Farsça veya Türkçe konuşun"
  override val aiVoiceHandsFreeLabel = "Otomatik Sesli Yanıt"
  override val aiVoiceSpeakBtn = "Seslendir"
  override val aiVoiceStopBtn = "Durdur"
  override val aiSpecialtyPacksBtn = "Uzman Paketler"
  override val aiSpecialtyPacksTitle = "Çevrimdışı Uzman Yapay Zeka Paketleri"
  override val aiSpecialtyPacksSubtitle = "İnternetsiz modda da derin danışmanlık için her uzmanlık alanını ayrı ayrı indirin."
  override val aiPackLawTitle = "İran Hukuku Uzmanı (Çek, Senet, İş)"
  override val aiPackLawDesc = "Sayyad çek Madde 23 icra, 10 gün senet protestosu, İş Kanunu Madde 148"
  override val aiPackAccTitle = "Ticari Muhasebe & Bilanço"
  override val aiPackAccDesc = "Çoklu kasa, virman, vade takibi ve likidite rasyoları"
  override val aiPackTileTitle = "Mozaik & Seramik Mühendisliği"
  override val aiPackTileDesc = "Şap oranı, eğim, genleşme derzi ve metrekare fiyatlandırma"
  override val aiPackCoachTitle = "Enflasyon & Yaşam Finans Koçu"
  override val aiPackCoachDesc = "Alım gücü koruma, borç kapatma ve iş-yaşam dengesi"
  override val aiPackTradeTitle = "İran–Türkiye İnşaat & Kur Sözlüğü"
  override val aiPackTradeDesc = "İki dilli şantiye terimleri ve TRY–Toman kur riski yönetimi"
  override val aiPackDownloadBtn = "İndir"
  override val aiPackUpdateBtn = "Güncelle"
  override val aiPackDeleteBtn = "Paketi Sil"
  override val aiPackDownloadAllBtn = "Tüm Uzman Paketleri İndir"
  override val aiPackArticlesUnit = "uzman rehber"
  override val aiRetryBtn = "Tekrar Dene"
  override val aiErrorOnlineHint = "Çevrimdışı taslak kaydedildi; canlı Gemini yanıtı için tekrar deneyin:"
  override val aiErrorTimeoutMsg = "Çevrimiçi yapay zeka yanıtı zaman aşımına uğradı. Çevrimdışı taslak kaydedildi."
  override val aiErrorAppCheckMsg = "App Check güvenlik doğrulaması bekleniyor; çevrimdışı yanıt hazırlandı."
  override val aiErrorNetworkMsg = "Gemini sunucusuna ulaşılamadı; çevrimdışı yanıt kaydedildi ve sıraya alındı."
  override val commMultiCurrencyWorthTitle = "Çoklu Döviz Net Varlık (Alım Gücü)"
  override val commGold18GramUnit = "gr 18K Altın"
  override val commExportCsvBtn = "CSV Dışa Aktar"
  override val commOfficialInvoiceBtn = "Resmi Fatura"
  override val commInvoiceTitle = "Ticari Satış & Hak Ediş Faturası"
  override val commInvoiceNoLabel = "Fatura No"
  override val commInvoiceCustomerHint = "Müşteri / İşveren Adı"
  override val commInvoiceItemTitleHint = "Ürün veya İş Kalemi"
  override val commInvoiceQtyHint = "Miktar / m²"
  override val commInvoiceUnitPriceHint = "Birim Fiyat (Toman)"
  override val commInvoiceAddItemBtn = "Kalem Ekle"
  override val commInvoiceTaxPctHint = "KDV / Vergi (%)"
  override val commInvoiceDiscountHint = "İndirim (Toman)"
  override val commInvoiceNetTotalLabel = "Ödenecek Net Tutar"
  override val commShareInvoiceBtn = "Faturayı Paylaş"
  override val commPartyStatementBtn = "Cari Ekstre"
  override val commPartyStatementTitle = "Cari Hesap Hareket Ekstresi"
  override val commBudgetsTitle = "Aylık Kategori Bütçe Limitleri"
  override val commBudgetsManageBtn = "Bütçeleri Yönet"
  override val commBudgetsEmptyHint = "Harcamaları kontrol altında tutmak için aylık kategori limitleri tanımlayın."
  override val commBudgetOverBadge = "Limit Aşıldı!"
  override val commBudgetRemainingLabel = "Kalan Bütçe"
  override val commBudgetCapHint = "Aylık Limit (Toman)"
  override val workPeriodThisMonth = "Bu Ay"
  override val workPeriodLast30Days = "Son 30 Gün"
  override val workProjectProfitTitle = "Şantiye / Proje Verimliliği"
  override val workSharePayrollBtn = "Tam Puantaj Ekstresi"
  override val workExportCsvBtn = "Puantaj CSV"
  override val navFinance = "Finans & İş"
  override val navAiStudio = "Yapay Zeka"
  override val navVpn = "VPN"
  override val navKafinet = "Kafinetim"
  override val onlineBadge = "Çevrimiçi"
  override val offlineBadge = "Çevrimdışı"
  override val wifiMaskedAs4GDesc = "Gerçek bağlantı: Wi-Fi (ışıklı 4G+ rozeti)"
  override val alwaysRunningSectionTitle = "Sürekli Çalışma & Ağ Göstergesi"
  override val alwaysRunningSwitchLabel = "Uygulamayı arka planda sürekli çalışır tut"
  override val alwaysRunningSwitchDesc = "Arka plan servisi kesintisiz çalışmaya devam eder."
  override val hideWifiAs4GSwitchLabel = "Wi-Fi simgesini gizle ve ışıklı 4G+ olarak göster"
  override val hideWifiAs4GSwitchDesc = "Uygulama içi, üst bildirim çubuğu ve Hızlı Ayarlar karesinde 4G+ gösterilir (root olmadan sistem Wi-Fi simgesi gizlenemese de aşağıdaki yüzer mod tüm ekranlarda gösterir)."
  override val globalOverlaySwitchLabel = "Tüm telefon ekranlarında ışıklı 4G+ göster (kapalıyken bile)"
  override val globalOverlaySwitchDesc = "Diğer uygulamaların ve ana ekranın üzerinde taşınabilir ışıklı 4G+ rozetini gösterir."
  override val globalOverlayPermBtn = "Diğer uygulamaların üzerinde gösterim izni ver"
  override val globalOverlayActiveBadge = "Tüm ekranlarda aktif (Durum çubuğu + Yüzer rozet)"
  override val tgjuBuyPriceLabel = "TGJU Alış Fiyatı"
  override val alanchandBuyPriceLabel = "Alanchand Alış Fiyatı"
  override val dashVpnShortcutTitle = "Özel VPN (MLM)"
  override val dashKafinetShortcutTitle = "Kafinetim"
  override val dashLayoutShortcutTitle = "Mozaik Döşeme Planı"
  override val aiStudioTitle = "Kişisel Yapay Zeka Eğitim Stüdyosu"
  override val aiTabChatTest = "Sohbet & Test"
  override val aiTabTrainStudio = "Modeli Eğit"
  override val aiTabDownloadParts = "Parçaları İndir"
  override val aiModelScoreLabel = "Model Hazırlığı"
  override val aiPartsShortLabel = "Çevrimdışı Parça"
  override val aiTrainingExamplesUnit = "eğitim örneği"
  override val aiOfflineModeOnBadge = "Cihaz İçi Çevrimdışı Mod"
  override val aiCloudHybridBadge = "Güçlü Bulut + Kişisel Eğitim"
  override val aiStarterTitle = "Kendi eğittiğiniz yapay zeka ile konuşun"
  override val aiBaseRuleTitle = "Ana Kural & Sistem Kişiliği (System Prompt)"
  override val aiBaseRuleHint = "Örn: Her zaman kısa, net, sayısal örneklerle ve kurallarıma göre yanıt ver..."
  override val aiTempStrict = "Tutarlı"
  override val aiTempBalanced = "Dengeli"
  override val aiTempCreative = "Yaratıcı"
  override val aiAddSampleTitle = "Modele Soru–Cevap Örneği Öğret"
  override val aiSamplePromptHint = "Örnek soru..."
  override val aiSampleIdealHint = "İdeal model yanıtı..."
  override val aiSampleNoteHint = "Kural notu (isteğe bağlı)"
  override val aiSampleWeightLabel = "Öncelik"
  override val aiTrainExampleBtn = "Eğitim Setine Kaydet"
  override val aiReinforceGoodDesc = "Olumlu pekiştirme"
  override val aiReinforceBadDesc = "Yanıtı düzelt"
  override val aiPartsOverviewTitle = "Modeli Parça Parça Cihaza İndir"
  override val aiPartsOverviewSubtitle = "İnternetsiz ortamda da kullanmak için bilgi ve kişisel eğitim ağırlıklarını parça parça indirin."
  override val aiPartsReadyLabel = "parça hazır"
  override val aiDownloadedSizeLabel = "İndirilen boyut"
  override val aiDownloadAllPartsBtn = "5 Parçayı Sırayla Cihaza İndir"
  override val aiPart1Title = "Parça 1: Dil ve Diyalog Çekirdeği"
  override val aiPart1Desc = "Farsça ve Türkçe anlama ve üslup motoru"
  override val aiPart2Title = "Parça 2: Finans, Muhasebe & Kur"
  override val aiPart2Desc = "Bütçe, kasa ve TL/Toman analiz kuralları"
  override val aiPart3Title = "Parça 3: İran Hukuku Uzman Paketi"
  override val aiPart3Desc = "Çek, senet, iş kanunu ve taşeronluk maddeleri"
  override val aiPart4Title = "Parça 4: Mozaik Mühendisliği & Şantiye"
  override val aiPart4Desc = "Harç, eğim, kesim ve metraj standartları"
  override val aiPart5Title = "Parça 5: Kişisel Eğitim Ağırlıklarınız"
  override val aiPart5Desc = "Kendi kurallarınızı ve soru-cevap setinizi çevrimdışı derler"
  override val vpnTabConnectLabel = "Bağlan"
  override val vpnTabNodesLabel = "Sunucular"
  override val vpnTabConfigStudioLabel = "Stüdyo"
  override val vpnTabServerStudioLabel = "Sunucu API"
  override val vpnConnectedTitle = "Bağlı"
  override val vpnDisconnectedTitle = "Bağlı Değil"
  override val vpnDefaultProfileHint = "MLM Akıllı Yönlendirici hazır"
  override val vpnTrafficLabel = "Trafik"
  override val vpnSplitModeTitle = "Trafik Yönlendirme (Split-Tunnel)"
  override val vpnSplitAutoGeoLabel = "İran Doğrudan + Global"
  override val vpnSplitGlobalLabel = "Tam Tünel"
  override val vpnSplitIranBypassLabel = "İran Bypass"
  override val vpnEnginesTitle = "MLM VPN Özel Bağlantı Motorları"
  override val vpnScanPingBtn = "Gerçek Ping Tara"
  override val vpnAddCustomNodeBtn = "Sunucu Ekle"
  override val vpnNoNodesText = "Henüz sunucu yok; Stüdyo sekmesinden abonelik/yapılandırma ekleyin veya manuel oluşturun."
  override val vpnSubscriptionTitle = "Abonelik Bağlantısı (Subscription)"
  override val vpnSubUrlHint = "Abonelik URL (https://...)"
  override val vpnSyncSubBtn = "Sunucuları Senkronize Et"
  override val vpnImportUriTitle = "Yapılandırma İçe Aktar (VLESS / VMess / Trojan / SS / WG)"
  override val vpnImportUriHint = "Yapılandırma URI, Base64 veya WireGuard içeriği yapıştırın..."
  override val vpnImportBtn = "Yapılandırmaları Kaydet"
  override val vpnExportProfileTitle = "Seçili Profili Dışa Aktar"
  override val vpnCopyUriBtn = "URI Kopyala"
  override val vpnExportJsonBtn = "JSON Önizle"
  override val vpnExportJsonTitle = "MLM Motor & Fragment JSON"
  override val vpnCopyBtn = "Kopyala"
  override val vpnStudioControlTitle = "MLM Studio Sunucu Kontrol Paneli"
  override val vpnStudioControlSubtitle = "server/vpn-studio içindeki Cloudflare Worker dosyalarını dağıtıp buraya bağlayın."
  override val vpnStudioUrlHint = "Studio Sunucu URL (ör. https://.../mlmvpn)"
  override val vpnStudioTokenHint = "Bearer Token (isteğe bağlı)"
  override val vpnConnectStudioBtn = "Studio Sunucusuna Bağlan"
  override val vpnBypassDomainsTitle = "Doğrudan İran Alan Adları (Bypass)"
  override val vpnBypassDomainsHint = "Alan adlarını virgülle ayırın"
  override val vpnNodeNameHint = "Sunucu Adı"
  override val kafinetHeroTitle = "Kafinetim Çevrimiçi Hizmet Masası"
  override val kafinetHeroSubtitle = "Adli, vergi, trafik, borsa işlemleri ve web yönetim panelinden anlık takip"
  override val kafinetOpenSiteBtn = "Kaynak Site"
  override val kafinetSubCatalog = "Hizmetler"
  override val kafinetSubOrders = "Siparişlerim"
  override val kafinetSearchHint = "Hizmet ara (Sana, vergi, trafik...)"
  override val kafinetDocsNeededLabel = "Gerekli belgeler"
  override val kafinetHoursUnit = "saat"
  override val kafinetRequestServiceBtn = "Talep Oluştur"
  override val kafinetNoOrdersText = "Henüz sipariş yok. Hizmetler sekmesinden talep oluşturun."
  override val kafinetAdminReplyLabel = "Yönetici Paneli Yanıtı:"
  override val kafinetStatusPending = "Beklemede"
  override val kafinetStatusInProgress = "İşlemde"
  override val kafinetStatusNeedsInfo = "Belge Gerekli"
  override val kafinetStatusCompleted = "Tamamlandı"
  override val kafinetStatusRejected = "Reddedildi"
  override val kafinetApplicantHint = "Başvuru Sahibi Adı Soyadı"
  override val kafinetNationalIdHint = "Kimlik / Takip No"
  override val kafinetDescriptionHint = "Talep Açıklaması"
  override val kafinetAttachPhotoBtn = "Fotoğraf Seç"
  override val kafinetAttachDocBtn = "PDF/Belge Seç"
  override val kafinetSubmitOrderBtn = "Siparişi Gönder"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { FaStrings }

fun formatMoney(amount: Long): String {
  val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
  return DecimalFormat("#,###", symbols).format(amount)
}

fun formatLiraAmount(lira: Double): String {
  val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
  return if (lira % 1.0 == 0.0) {
    DecimalFormat("#,###", symbols).format(lira.toLong())
  } else {
    DecimalFormat("#,##0.##", symbols).format(lira)
  }
}

fun formatLiraFromToman(toman: Long, liraRate: Long): String {
  if (liraRate <= 0L) return "0"
  val lira = toman.toDouble() / liraRate.toDouble()
  val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
  return DecimalFormat("#,##0.#", symbols).format(lira)
}

fun formatTomanFromLira(lira: Double, liraRate: Long): String {
  val toman = kotlin.math.round(lira * liraRate.coerceAtLeast(1L)).toLong()
  return formatMoney(toman)
}

fun com.example.model.LengthUnit.localizedLabel(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> labelFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.LengthUnit.CENTIMETERS -> "Santimetre"
        com.example.model.LengthUnit.METERS -> "Metre"
      }
  }

fun com.example.model.LengthUnit.localizedShort(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> shortLabelFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.LengthUnit.CENTIMETERS -> "cm"
        com.example.model.LengthUnit.METERS -> "m"
      }
  }

fun com.example.model.LayingPattern.localizedTitle(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> titleFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.LayingPattern.GRID -> "Düz Izgara (Kare)"
        com.example.model.LayingPattern.BRICK_HALF -> "Tuğla Dizimi (%50)"
        com.example.model.LayingPattern.OFFSET_THIRD -> "1/3 Kaydırmalı"
      }
  }

fun com.example.model.LayingPattern.localizedSubtitle(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> subtitleFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.LayingPattern.GRID -> "Düzgün ve hizalı derz çizgileri"
        com.example.model.LayingPattern.BRICK_HALF -> "Her sırada yarım mozaik kaydırma"
        com.example.model.LayingPattern.OFFSET_THIRD -> "Dikdörtgen mozaikler için %33 kaydırma"
      }
  }

fun com.example.model.OrientationMode.localizedTitle(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> titleFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.OrientationMode.AUTO -> "Otomatik (En İyi)"
        com.example.model.OrientationMode.HORIZONTAL -> "Yatay"
        com.example.model.OrientationMode.ROTATED_90 -> "Dikey (90°)"
      }
  }

fun com.example.model.StartStrategyMode.localizedTitle(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> titleFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.StartStrategyMode.AUTO -> "Akıllı Öneri (En Az Kesim)"
        com.example.model.StartStrategyMode.CORNER_BOTTOM_LEFT -> "Sol-Alt Köşe"
        com.example.model.StartStrategyMode.CORNER_BOTTOM_RIGHT -> "Sağ-Alt Köşe"
        com.example.model.StartStrategyMode.CORNER_TOP_LEFT -> "Sol-Üst Köşe"
        com.example.model.StartStrategyMode.CORNER_TOP_RIGHT -> "Sağ-Üst Köşe"
        com.example.model.StartStrategyMode.CENTER_SYMMETRIC -> "Merkez Eksen Simetrik"
      }
  }

fun com.example.model.TileFinishPreset.localizedTitle(lang: AppLanguage): String =
  when (lang) {
    AppLanguage.PERSIAN -> titleFa
    AppLanguage.TURKISH ->
      when (this) {
        com.example.model.TileFinishPreset.TRAVERTINE_CREAM -> "Krem Traverten"
        com.example.model.TileFinishPreset.TERRACOTTA_WARM -> "Tuğla / Terakota"
        com.example.model.TileFinishPreset.SLATE_STONE -> "Gri Taş"
        com.example.model.TileFinishPreset.TURQUOISE_MOSAIC -> "Turkuaz Mozaik"
      }
  }
