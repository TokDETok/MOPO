package com.sentatsentut.mopo.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.MealSlot
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.model.ValidationError

/**
 * Kamus dwibahasa MOPO. Berbentuk interface (bukan data class) agar tidak melampaui
 * batas 255 slot parameter konstruktor JVM. Implementasi: [IndonesianStrings] & [EnglishStrings].
 */
interface MopoStrings {
    val language: AppLanguage

    // Navigation & Common
    val appName: String
    val navSolo: String
    val navGroup: String
    val navExpenses: String
    val navProfile: String
    val actionSave: String
    val actionCancel: String
    val actionDelete: String
    val actionEdit: String
    val actionSkip: String
    val actionDone: String
    val actionUndo: String
    val actionClose: String
    val actionResetFilter: String
    val badgeOffline: String
    val badgeRealPrice: String
    val badgeCatalogJogja: String

    // Categories, Areas & Meal Slots
    val catAll: String
    val catSoupy: String
    val catFried: String
    val catBoiled: String
    val catGrilled: String
    val catOther: String
    val areaAllDiy: String
    val mealSlotBreakfast: String
    val mealSlotLunch: String
    val mealSlotSnack: String
    val mealSlotDinner: String
    val mealSlotLateNight: String

    // SCR-00 Authentication (Login / Register)
    val authTitleLogin: String
    val authTitleRegister: String
    val authSubtitle: String
    val authTabLogin: String
    val authTabRegister: String
    val authUsernameLabel: String
    val authUsernamePlaceholder: String
    val authPasswordLabel: String
    val authPasswordPlaceholder: String
    val authEmailLabel: String
    val authEmailPlaceholder: String
    val authCtaLogin: String
    val authCtaRegister: String
    val authBackendConnectedBadge: String
    val authOfflineBadge: String
    val authSecurityNote: String
    val authShowPassword: String
    val authHidePassword: String

    // SCR-01 Onboarding
    val onboardingTitle: String
    val onboardingSubtitle: String
    val onboardingChooseLang: String
    val onboardingProfileSection: String
    val onboardingNameLabel: String
    val onboardingNamePlaceholder: String
    val onboardingAreaLabel: String
    val onboardingDailyBudgetLabel: String
    val onboardingMonthlyBudgetLabel: String
    val onboardingCtaStart: String
    val onboardingPrivacyNote: String

    // SCR-02 Solo Quick Decision
    val homeGreetingPrefix: String
    val homeBudgetRemainingLabel: String
    val homeBudgetExceededLabel: String
    val filterCategoryTitle: String
    val filterBudgetTitle: String
    val filterBudgetAll: String
    val filterAreaTitle: String
    val sortNearest: String
    val sortCheapest: String
    val btnQuickPick: String
    val btnQuickPickSub: String
    val quickPickSheetTitle: String
    val btnReroll: String
    val btnViewDetail: String
    val btnPickPlace: String
    val btnPickAndLog: String
    val homeResultCountPrefix: String
    val spotsUnit: String
    val tiktokReviewChip: String
    val emptyHomeTitle: String
    val emptyHomeDesc: String
    val btnIncreaseBudget: String

    // SCR-03 Restaurant Detail
    val detailTitle: String
    val detailOpenHoursPrefix: String
    val detailPriceRangePrefix: String
    val detailMenuSection: String
    val detailMenuHint: String
    val detailMenuSignature: String
    val detailMenuSelected: String
    val detailReviewSection: String
    val detailReviewHint: String
    val detailOpenOnTikTok: String
    val emptyDetailMenu: String
    val emptyDetailReview: String
    val snackDecisionSaved: String
    val snackNoBrowser: String
    val snackLinkInvalid: String

    // SCR-04..06 Group Poll
    val groupSetupTitle: String
    val groupOfflineInfo: String
    val groupRecentSessions: String
    val groupNewTitle: String
    val groupSessionNameLabel: String
    val groupSessionPlaceholder: String
    val groupMembersLabel: String
    val groupMemberPlaceholder: String
    val groupBtnAddMember: String
    val groupQuickCountLabel: String
    val groupPeopleUnit: String
    val groupBudgetLabel: String
    val groupAreaLabel: String
    val groupCategoryLabel: String
    val groupCandidatesLabel: String
    val groupBtnStart: String
    val groupTurnOf: String
    val groupHandoffInstruction: String
    val groupHandoffPrivacy: String
    val groupHandoffReadyPrefix: String
    val groupVoteInstruction: String
    val groupVoteSurprise: String
    val groupVoteSubmitNextPrefix: String
    val groupVoteSubmitFinish: String
    val groupWinnerTitle: String
    val groupWinnerBanner: String
    val groupWinnerAgreedSuffix: String
    val groupWinnerSavedNote: String
    val groupTieTitle: String
    val groupTieDesc: String
    val groupTieSpinBtn: String
    val groupTieResolvedRandom: String
    val groupTieResolvedHost: String
    val groupVoteBreakdown: String
    val groupVotesUnit: String
    val groupCtaLogMyExpense: String
    val groupCtaNewPoll: String
    val groupResumeOngoing: String
    val dialogCancelPollTitle: String
    val dialogCancelPollMsg: String
    val dialogCancelPollConfirm: String
    val dialogCancelPollDismiss: String

    // SCR-07 Expenses
    val expenseTitle: String
    val expenseEditBudget: String
    val periodDaily: String
    val periodWeekly: String
    val periodMonthly: String
    val totalDailyLabel: String
    val totalWeeklyLabel: String
    val totalMonthlyLabel: String
    val limitLabel: String
    val leftLabel: String
    val statusSafe: String
    val statusWarning: String
    val statusOverPrefix: String
    val categoryBreakdownTitle: String
    val expenseListTitle: String
    val entriesUnit: String
    val fabAddExpense: String
    val sourceSolo: String
    val sourceGroup: String
    val sourceManual: String
    val formAddTitle: String
    val formEditTitle: String
    val formAmountLabel: String
    val formQuickAddLabel: String
    val formFoodLabel: String
    val formFoodPlaceholder: String
    val formPlaceLabel: String
    val formPlacePlaceholder: String
    val formCategoryLabel: String
    val formDateTimeLabel: String
    val formNotesLabel: String
    val formNotesPlaceholder: String
    val formSaveNew: String
    val formSaveChanges: String
    val formFromDecisionPrefix: String
    val emptyExpenseTitle: String
    val emptyExpenseDesc: String
    val emptyExpenseCta: String
    val dialogDeleteExpenseTitle: String
    val dialogDeleteExpenseMsg: String
    val dialogEditBudgetTitle: String
    val snackExpenseSaved: String
    val snackExpenseUpdated: String
    val snackExpenseDeleted: String

    // SCR-08 Favorites & History
    val favHistTitle: String
    val tabFavorites: String
    val tabHistory: String
    val filterAllModes: String
    val clearAll: String
    val emptyFavTitle: String
    val emptyFavDesc: String
    val exploreEateriesCta: String
    val emptyHistTitle: String
    val emptyHistDesc: String
    val logFromHistoryCta: String
    val loggedBadge: String
    val dialogDeleteHistoryTitle: String
    val dialogDeleteHistoryMsg: String
    val dialogClearHistoryTitle: String
    val dialogClearHistoryMsg: String
    val snackHistoryDeleted: String
    val snackHistoryCleared: String

    // SCR-09 Profile, Habits, Sync & Logout
    val profileTitle: String
    val profileOfflineBadge: String
    val profileShortcutTitle: String
    val profileLangTitle: String
    val profileThemeTitle: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val profileEditSectionTitle: String
    val profileGpsToggleLabel: String
    val profileGpsToggleSub: String
    val profileSaveBtn: String
    val profileReopenOnboarding: String
    val profilePerDaySuffix: String
    val profilePerMonthSuffix: String
    val profileLogoutBtn: String
    val dialogLogoutTitle: String
    val dialogLogoutMsg: String
    val dialogLogoutConfirm: String
    val habitsCardTitle: String
    val habitsEmptyHint: String
    val habitsTopCategoryLabel: String
    val habitsFavoriteAreaLabel: String
    val habitsAvgSpendLabel: String
    val habitsPeakSlotLabel: String
    val habitsTopPlaceLabel: String
    val habitsSoloLabel: String
    val habitsGroupLabel: String
    val habitsTxLabel: String
    val syncCardTitle: String
    val syncStatusConnected: String
    val syncStatusOffline: String
    val syncStatusSyncing: String
    val syncUrlLabel: String
    val syncSaveUrlBtn: String
    val syncNowBtn: String
    val syncLastSyncLabel: String
    val syncNeverLabel: String
    val snackSyncSuccess: String
    val snackSyncOffline: String
    val syncAuthRequired: String
    val syncFailed: String
    val syncOffline: String
    val snackBackendUrlSaved: String
    val snackLoggedOut: String
    val snackFavAdded: String
    val snackFavRemoved: String
    val snackProfileSaved: String
    val snackTieWinnerPicked: String
    val footerAppInfo: String

    // Validation Errors
    val errBudgetMin: String
    val errBudgetTooHigh: String
    val errMonthlyLessDaily: String
    val errAmountRequired: String
    val errAmountTooLarge: String
    val errFoodNameRequired: String
    val errProfileNameEmpty: String
    val errGroupMinMembers: String
    val errGroupMaxMembers: String
    val errGroupDuplicateMember: String
    val errGroupMinCandidates: String
    val errGroupMaxCandidates: String
    val errGroupMinVotePick: String
    val errGroupMaxVotePick: String
    val errUsernameInvalid: String
    val errPasswordInvalid: String
    val errEmailInvalid: String
    val errUsernameTaken: String
    val errInvalidCredentials: String
    val errBackendUrlInvalid: String

    fun categoryLabel(category: FoodCategory): String = when (category) {
        FoodCategory.SOUPY -> catSoupy
        FoodCategory.FRIED -> catFried
        FoodCategory.BOILED -> catBoiled
        FoodCategory.GRILLED -> catGrilled
        FoodCategory.OTHER -> catOther
    }

    fun sourceLabel(source: ExpenseSource): String = when (source) {
        ExpenseSource.SOLO -> sourceSolo
        ExpenseSource.GROUP -> sourceGroup
        ExpenseSource.MANUAL -> sourceManual
    }

    fun themeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.LIGHT -> themeLight
        ThemeMode.DARK -> themeDark
        ThemeMode.SYSTEM -> themeSystem
    }

    fun mealSlotLabel(slot: MealSlot): String = when (slot) {
        MealSlot.BREAKFAST -> mealSlotBreakfast
        MealSlot.LUNCH -> mealSlotLunch
        MealSlot.SNACK -> mealSlotSnack
        MealSlot.DINNER -> mealSlotDinner
        MealSlot.LATE_NIGHT -> mealSlotLateNight
    }

    fun syncStatusLabel(status: BackendSyncStatus): String = when (status) {
        BackendSyncStatus.CONNECTED -> syncStatusConnected
        BackendSyncStatus.OFFLINE_LOCAL -> syncStatusOffline
        BackendSyncStatus.SYNCING -> syncStatusSyncing
    }

    fun validationMessage(error: ValidationError): String = when (error) {
        ValidationError.BudgetTooLow -> errBudgetMin
        ValidationError.BudgetTooHigh -> errBudgetTooHigh
        ValidationError.MonthlyLessThanDaily -> errMonthlyLessDaily
        ValidationError.AmountNotPositive -> errAmountRequired
        ValidationError.AmountTooLarge -> errAmountTooLarge
        ValidationError.FoodNameEmpty -> errFoodNameRequired
        ValidationError.ProfileNameEmpty -> errProfileNameEmpty
        ValidationError.GroupMinMembers -> errGroupMinMembers
        ValidationError.GroupMaxMembers -> errGroupMaxMembers
        ValidationError.GroupDuplicateMember -> errGroupDuplicateMember
        ValidationError.GroupMinCandidates -> errGroupMinCandidates
        ValidationError.GroupMinVotePick -> errGroupMinVotePick
        ValidationError.GroupMaxVotePick -> errGroupMaxVotePick
        ValidationError.UsernameInvalid -> errUsernameInvalid
        ValidationError.PasswordInvalid -> errPasswordInvalid
        ValidationError.EmailInvalid -> errEmailInvalid
        ValidationError.UsernameTaken -> errUsernameTaken
        ValidationError.InvalidCredentials -> errInvalidCredentials
        ValidationError.BackendUrlInvalid -> errBackendUrlInvalid
    }
}

object IndonesianStrings : MopoStrings {
    override val language: AppLanguage = AppLanguage.INDONESIAN
    override val appName = "MOPO"
    override val navSolo = "Solo"
    override val navGroup = "Grup"
    override val navExpenses = "Pengeluaran"
    override val navProfile = "Profil"
    override val actionSave = "Simpan"
    override val actionCancel = "Batal"
    override val actionDelete = "Hapus"
    override val actionEdit = "Edit"
    override val actionSkip = "Lewati"
    override val actionDone = "Selesai"
    override val actionUndo = "Urungkan"
    override val actionClose = "Tutup"
    override val actionResetFilter = "Reset Filter"
    override val badgeOffline = "100% Offline"
    override val badgeRealPrice = "Harga Riil Warung"
    override val badgeCatalogJogja = "Katalog Kuliner Jogja"
    override val catAll = "Semua"
    override val catSoupy = "Berkuah"
    override val catFried = "Gorengan"
    override val catBoiled = "Rebusan"
    override val catGrilled = "Bakaran"
    override val catOther = "Lainnya"
    override val areaAllDiy = "Semua DIY"
    override val mealSlotBreakfast = "Sarapan (05–10)"
    override val mealSlotLunch = "Makan Siang (11–14)"
    override val mealSlotSnack = "Sore (15–17)"
    override val mealSlotDinner = "Makan Malam (18–21)"
    override val mealSlotLateNight = "Larut Malam (22–04)"
    override val authTitleLogin = "Masuk ke MOPO"
    override val authTitleRegister = "Daftar Akun MOPO"
    override val authSubtitle = "Simpan preferensi, kebiasaan makan, dan pengeluaranmu secara terpisah per akun."
    override val authTabLogin = "Masuk"
    override val authTabRegister = "Daftar"
    override val authUsernameLabel = "Username"
    override val authUsernamePlaceholder = "contoh: rina_ugm"
    override val authPasswordLabel = "Kata Sandi"
    override val authPasswordPlaceholder = "Minimal 6 karakter"
    override val authEmailLabel = "Email (Opsional)"
    override val authEmailPlaceholder = "contoh: rina@mopo.local"
    override val authCtaLogin = "Masuk"
    override val authCtaRegister = "Daftar & Masuk"
    override val authBackendConnectedBadge = "Backend Lokal Terhubung"
    override val authOfflineBadge = "Mode Offline Lokal • 100% Aktif"
    override val authSecurityNote = "Kata sandi dilindungi PBKDF2-SHA256. Tanpa Firebase atau server cloud publik."
    override val authShowPassword = "Tampilkan kata sandi"
    override val authHidePassword = "Sembunyikan kata sandi"
    override val onboardingTitle = "Bingung Mau Makan Apa di Jogja?"
    override val onboardingSubtitle = "Putuskan tempat makan cepat & catat uang makanmu — tersimpan aman untuk akunmu."
    override val onboardingChooseLang = "Pilih Bahasa / Choose Language"
    override val onboardingProfileSection = "Preferensi Akun (Bisa diubah kapan saja)"
    override val onboardingNameLabel = "Nama Panggilan"
    override val onboardingNamePlaceholder = "Contoh: Rina"
    override val onboardingAreaLabel = "Area Kampus / Jogja Default"
    override val onboardingDailyBudgetLabel = "Batas Bujet Makan Harian (Rp)"
    override val onboardingMonthlyBudgetLabel = "Batas Bujet Makan Bulanan (Rp)"
    override val onboardingCtaStart = "Mulai Gunakan MOPO"
    override val onboardingPrivacyNote = "Tersimpan lokal di Room v2 & opsional sinkron ke backend lokal."
    override val homeGreetingPrefix = "Halo"
    override val homeBudgetRemainingLabel = "Sisa bujet hari ini"
    override val homeBudgetExceededLabel = "Bujet hari ini terlampaui"
    override val filterCategoryTitle = "Kategori Makanan"
    override val filterBudgetTitle = "Anggaran Maks / Porsi"
    override val filterBudgetAll = "Semua Bujet"
    override val filterAreaTitle = "Area DIY & Urutkan"
    override val sortNearest = "Terdekat"
    override val sortCheapest = "Termurah"
    override val btnQuickPick = "Pilihkan Untukku!"
    override val btnQuickPickSub = "Keputusan solo < 60 detik sesuai filter aktif"
    override val quickPickSheetTitle = "Rekomendasi Cepat Untukmu!"
    override val btnReroll = "Acak Lagi"
    override val btnViewDetail = "Lihat Detail"
    override val btnPickPlace = "Pilih Tempat Ini"
    override val btnPickAndLog = "Pilih Ini & Catat Pengeluaran"
    override val homeResultCountPrefix = "Rekomendasi Jogja"
    override val spotsUnit = "tempat"
    override val tiktokReviewChip = "Review TikTok"
    override val emptyHomeTitle = "Belum ada tempat cocok dengan filtermu"
    override val emptyHomeDesc = "Coba naikkan batas bujet atau pilih area Yogyakarta lain."
    override val btnIncreaseBudget = "Bujet +Rp 10rb"
    override val detailTitle = "Detail Tempat Makan"
    override val detailOpenHoursPrefix = "Buka"
    override val detailPriceRangePrefix = "Kisaran harga riil"
    override val detailMenuSection = "Pilihan Menu Makanan"
    override val detailMenuHint = "Ketuk menu untuk hitung otomatis nominal saat catat pengeluaran"
    override val detailMenuSignature = "Unggulan"
    override val detailMenuSelected = "Dipilih"
    override val detailReviewSection = "Review TikTok Kuliner Jogja"
    override val detailReviewHint = "Ketuk untuk membuka langsung di TikTok atau browser perangkat"
    override val detailOpenOnTikTok = "Buka di TikTok"
    override val emptyDetailMenu = "Daftar menu rinci belum tersedia untuk tempat ini."
    override val emptyDetailReview = "Belum ada tautan review TikTok untuk tempat ini."
    override val snackDecisionSaved = "Keputusan disimpan ke Riwayat!"
    override val snackNoBrowser = "Tidak ditemukan aplikasi browser/TikTok di perangkat ini."
    override val snackLinkInvalid = "Tautan review tidak valid."
    override val groupSetupTitle = "Group Poll (Oper Ponsel)"
    override val groupOfflineInfo = "100% offline di 1 HP! Tiap teman vote bergiliran secara privat. Sepakat dalam < 3 menit."
    override val groupRecentSessions = "Riwayat Sesi Grup Terakhir"
    override val groupNewTitle = "Buat Sesi Group Poll Baru"
    override val groupSessionNameLabel = "Nama Sesi / Acara"
    override val groupSessionPlaceholder = "Contoh: Makan Siang Panitia"
    override val groupMembersLabel = "Anggota Grup (2–12 orang)"
    override val groupMemberPlaceholder = "Ketik nama teman lalu tekan +"
    override val groupBtnAddMember = "+ Tambah"
    override val groupQuickCountLabel = "Atau atur cepat:"
    override val groupPeopleUnit = "orang"
    override val groupBudgetLabel = "Batas Bujet Grup / Orang"
    override val groupAreaLabel = "Area Yogyakarta yang Disepakati"
    override val groupCategoryLabel = "Kategori yang Ikut Voting"
    override val groupCandidatesLabel = "Pilih 3–5 Tempat Kandidat"
    override val groupBtnStart = "Mulai Voting Oper Ponsel"
    override val groupTurnOf = "dari"
    override val groupHandoffInstruction = "Oper ponsel sekarang ke:"
    override val groupHandoffPrivacy = "Suara anggota sebelumnya sudah disimpan dan disembunyikan agar tetap adil."
    override val groupHandoffReadyPrefix = "Saya siap memilih —"
    override val groupVoteInstruction = "Pilih 1 sampai 2 tempat yang kamu setujui:"
    override val groupVoteSurprise = "Terserah / Pilihkan Acak"
    override val groupVoteSubmitNextPrefix = "Kirim & Oper ke"
    override val groupVoteSubmitFinish = "Kirim & Lihat Pemenang"
    override val groupWinnerTitle = "Hasil Group Poll"
    override val groupWinnerBanner = "PEMENANG VOTING GRUP!"
    override val groupWinnerAgreedSuffix = "anggota menyetujui"
    override val groupWinnerSavedNote = "Otomatis tersimpan ke Riwayat Keputusan"
    override val groupTieTitle = "HASIL SERI! (Suara Tertinggi Imbang)"
    override val groupTieDesc = "Putar undian Tie-Breaker yang adil atau ketuk salah satu tempat seri untuk memilih pemenang."
    override val groupTieSpinBtn = "Putar Undian Tie-Breaker (Acak Adil)"
    override val groupTieResolvedRandom = "Diputuskan lewat Undian Tie-Breaker Adil"
    override val groupTieResolvedHost = "Dipilih Manual oleh Host"
    override val groupVoteBreakdown = "Grafik Perolehan Suara"
    override val groupVotesUnit = "suara"
    override val groupCtaLogMyExpense = "Catat Pengeluaran Saya di Sini"
    override val groupCtaNewPoll = "Poll Baru"
    override val groupResumeOngoing = "Lanjutkan Sesi Voting Aktif"
    override val dialogCancelPollTitle = "Batalkan Sesi Group Poll?"
    override val dialogCancelPollMsg = "Suara yang sudah masuk pada sesi ini tidak akan disimpan."
    override val dialogCancelPollConfirm = "Ya, Batalkan"
    override val dialogCancelPollDismiss = "Lanjut Voting"
    override val expenseTitle = "Pengeluaran Makan"
    override val expenseEditBudget = "Ubah Bujet"
    override val periodDaily = "Harian"
    override val periodWeekly = "Mingguan"
    override val periodMonthly = "Bulanan"
    override val totalDailyLabel = "Total Pengeluaran Hari Ini"
    override val totalWeeklyLabel = "Total Pengeluaran Minggu Ini"
    override val totalMonthlyLabel = "Total Pengeluaran Bulan Ini"
    override val limitLabel = "Batas"
    override val leftLabel = "Sisa"
    override val statusSafe = "Bujet makanmu masih aman"
    override val statusWarning = "Mendekati batas bujet makan!"
    override val statusOverPrefix = "Melebihi batas bujet sebesar"
    override val categoryBreakdownTitle = "Ringkasan per Kategori"
    override val expenseListTitle = "Riwayat Pengeluaran"
    override val entriesUnit = "transaksi"
    override val fabAddExpense = "Catat Makan"
    override val sourceSolo = "Solo"
    override val sourceGroup = "Grup"
    override val sourceManual = "Manual"
    override val formAddTitle = "Catat Pengeluaran Makan"
    override val formEditTitle = "Edit Pengeluaran Makan"
    override val formAmountLabel = "Harga yang Dibayar (Rp • Wajib)"
    override val formQuickAddLabel = "Tambah cepat:"
    override val formFoodLabel = "Nama Makanan / Menu (Wajib)"
    override val formFoodPlaceholder = "Contoh: Soto Ayam Kampung"
    override val formPlaceLabel = "Nama Tempat Makan (Opsional)"
    override val formPlacePlaceholder = "Contoh: Warung Soto Pogung Sari"
    override val formCategoryLabel = "Kategori Makanan"
    override val formDateTimeLabel = "Tanggal & Waktu Makan"
    override val formNotesLabel = "Catatan Tambahan (Opsional)"
    override val formNotesPlaceholder = "Contoh: Tambah es teh + mendoan"
    override val formSaveNew = "Simpan Pengeluaran"
    override val formSaveChanges = "Simpan Perubahan"
    override val formFromDecisionPrefix = "Dari keputusan"
    override val emptyExpenseTitle = "Belum ada pengeluaran makan tercatat"
    override val emptyExpenseDesc = "Catat setiap makananmu agar uang saku harian tetap terkontrol."
    override val emptyExpenseCta = "+ Catat Makan Pertama"
    override val dialogDeleteExpenseTitle = "Hapus Catatan Pengeluaran?"
    override val dialogDeleteExpenseMsg = "Catatan pengeluaran ini akan dihapus permanen dari perangkat."
    override val dialogEditBudgetTitle = "Ubah Batas Bujet Makan"
    override val snackExpenseSaved = "Pengeluaran berhasil dicatat!"
    override val snackExpenseUpdated = "Perubahan pengeluaran disimpan."
    override val snackExpenseDeleted = "Catatan pengeluaran dihapus."
    override val favHistTitle = "Favorit & Riwayat Keputusan"
    override val tabFavorites = "Favorit"
    override val tabHistory = "Riwayat Keputusan"
    override val filterAllModes = "Semua"
    override val clearAll = "Hapus Semua"
    override val emptyFavTitle = "Belum ada tempat makan favorit"
    override val emptyFavDesc = "Ketuk ikon hati pada tempat makan untuk menyimpannya di sini."
    override val exploreEateriesCta = "Jelajahi Tempat Makan"
    override val emptyHistTitle = "Belum ada riwayat keputusan makan"
    override val emptyHistDesc = "Coba Solo Quick Decision atau Group Poll untuk memulai."
    override val logFromHistoryCta = "+ Catat Pengeluaran"
    override val loggedBadge = "Sudah dicatat"
    override val dialogDeleteHistoryTitle = "Hapus Riwayat Keputusan?"
    override val dialogDeleteHistoryMsg = "Item riwayat ini akan dihapus. Catatan pengeluaranmu tetap aman."
    override val dialogClearHistoryTitle = "Hapus Semua Riwayat Keputusan?"
    override val dialogClearHistoryMsg = "Seluruh riwayat keputusan Solo & Grup akan dihapus. Catatan pengeluaranmu tetap aman."
    override val snackHistoryDeleted = "Riwayat dihapus."
    override val snackHistoryCleared = "Semua riwayat keputusan dihapus."
    override val profileTitle = "Profil & Pengaturan"
    override val profileOfflineBadge = "Lokal-First • Katalog Kuliner Jogja"
    override val profileShortcutTitle = "Favorit & Riwayat Keputusan"
    override val profileLangTitle = "Bahasa Aplikasi / App Language"
    override val profileThemeTitle = "Tampilan Tema"
    override val themeLight = "Terang"
    override val themeDark = "Gelap"
    override val themeSystem = "Sistem"
    override val profileEditSectionTitle = "Edit Profil & Batas Bujet Akun"
    override val profileGpsToggleLabel = "Gunakan GPS Lokal jika tersedia"
    override val profileGpsToggleSub = "Koordinat hanya dipakai sesaat di RAM, tidak pernah disimpan."
    override val profileSaveBtn = "Simpan Profil"
    override val profileReopenOnboarding = "Buka Ulang Layar Pengaturan Awal"
    override val profilePerDaySuffix = "/hari"
    override val profilePerMonthSuffix = "/bln"
    override val profileLogoutBtn = "Keluar Akun"
    override val dialogLogoutTitle = "Keluar dari Akun?"
    override val dialogLogoutMsg = "Sesi aktif akan ditutup. Seluruh pengeluaran, favorit, pengaturan, dan kebiasaan akunmu tetap aman tersimpan."
    override val dialogLogoutConfirm = "Ya, Keluar"
    override val habitsCardTitle = "Kebiasaan Makan Saya"
    override val habitsEmptyHint = "Belum ada aktivitas makan. Mulai pilih tempat makan atau catat pengeluaran agar kebiasaanmu terekam otomatis."
    override val habitsTopCategoryLabel = "Kategori Favorit"
    override val habitsFavoriteAreaLabel = "Area Tersering"
    override val habitsAvgSpendLabel = "Rata-rata / Makan"
    override val habitsPeakSlotLabel = "Jam Makan Tersering"
    override val habitsTopPlaceLabel = "Tempat Makan Tersering"
    override val habitsSoloLabel = "Solo"
    override val habitsGroupLabel = "Grup"
    override val habitsTxLabel = "Transaksi"
    override val syncCardTitle = "Sinkronisasi Backend Lokal"
    override val syncStatusConnected = "Terhubung"
    override val syncStatusOffline = "Mode Offline Lokal"
    override val syncStatusSyncing = "Menyinkronkan..."
    override val syncUrlLabel = "Alamat Server Lokal"
    override val syncSaveUrlBtn = "Simpan URL"
    override val syncNowBtn = "Sinkronkan Sekarang"
    override val syncLastSyncLabel = "Sinkronisasi terakhir"
    override val syncNeverLabel = "Belum pernah disinkronkan"
    override val snackSyncSuccess = "Data akun & kebiasaan berhasil disinkronkan!"
    override val snackSyncOffline = "Server lokal tidak aktif — data tetap aman di perangkat."
    override val syncAuthRequired = "Akun ini belum terhubung ke server lokal. Keluar lalu masuk ulang saat server aktif untuk mengaktifkan sinkronisasi."
    override val syncFailed = "Sinkronisasi gagal. Data tetap aman di perangkat, coba lagi nanti."
    override val syncOffline = "Server lokal tidak aktif — data tetap aman di perangkat."
    override val snackBackendUrlSaved = "Alamat backend lokal diperbarui."
    override val snackLoggedOut = "Berhasil keluar akun."
    override val snackFavAdded = "Disimpan ke Favorit"
    override val snackFavRemoved = "Dihapus dari Favorit"
    override val snackProfileSaved = "Profil & batas bujet disimpan!"
    override val snackTieWinnerPicked = "Pemenang Tie-Breaker telah ditentukan!"
    override val footerAppInfo = "MOPO v1.0 • Room v2 Lokal & Backend Lokal • Katalog Kuliner Jogja"
    override val errBudgetMin = "Masukkan batas bujet minimal Rp 5.000."
    override val errBudgetTooHigh = "Bujet terlalu besar. Maksimal Rp 50.000.000 per hari atau Rp 500.000.000 per bulan."
    override val errMonthlyLessDaily = "Bujet bulanan tidak boleh lebih kecil dari bujet harian."
    override val errAmountRequired = "Masukkan nominal harga lebih dari Rp 0."
    override val errAmountTooLarge = "Nominal terlalu besar, periksa kembali angka Rupiah."
    override val errFoodNameRequired = "Nama makanan wajib diisi."
    override val errProfileNameEmpty = "Nama panggilan minimal 1 karakter."
    override val errGroupMinMembers = "Tambahkan minimal 2 anggota untuk memulai Group Poll."
    override val errGroupMaxMembers = "Maksimal 12 anggota per sesi Group Poll."
    override val errGroupDuplicateMember = "Nama anggota sudah ada, tambahkan pembeda."
    override val errGroupMinCandidates = "Pilih minimal 2 tempat kandidat (disarankan 3–5 tempat)."
    override val errGroupMaxCandidates = "Maksimal 5 kandidat agar voting selesai < 3 menit."
    override val errGroupMinVotePick = "Pilih minimal 1 tempat atau ketuk 'Terserah / Pilihkan Acak'."
    override val errGroupMaxVotePick = "Maksimal 2 pilihan per anggota."
    override val errUsernameInvalid = "Username 3–30 karakter (huruf kecil, angka, titik, atau underscore)."
    override val errPasswordInvalid = "Kata sandi minimal 6 karakter (maks. 72) dan tidak boleh kosong."
    override val errEmailInvalid = "Format email tidak valid."
    override val errUsernameTaken = "Username sudah digunakan. Pilih username lain."
    override val errInvalidCredentials = "Username atau kata sandi salah."
    override val errBackendUrlInvalid = "Gunakan alamat lokal valid (mis. http://10.0.2.2:8085 atau http://127.0.0.1:8085)."
}

object EnglishStrings : MopoStrings {
    override val language: AppLanguage = AppLanguage.ENGLISH
    override val appName = "MOPO"
    override val navSolo = "Solo"
    override val navGroup = "Group"
    override val navExpenses = "Expenses"
    override val navProfile = "Profile"
    override val actionSave = "Save"
    override val actionCancel = "Cancel"
    override val actionDelete = "Delete"
    override val actionEdit = "Edit"
    override val actionSkip = "Skip"
    override val actionDone = "Done"
    override val actionUndo = "Undo"
    override val actionClose = "Close"
    override val actionResetFilter = "Reset Filters"
    override val badgeOffline = "100% Offline"
    override val badgeRealPrice = "Real Local Price"
    override val badgeCatalogJogja = "Yogyakarta Local Catalog"
    override val catAll = "All"
    override val catSoupy = "Soupy"
    override val catFried = "Fried"
    override val catBoiled = "Boiled"
    override val catGrilled = "Grilled"
    override val catOther = "Other"
    override val areaAllDiy = "All DIY"
    override val mealSlotBreakfast = "Breakfast (05–10)"
    override val mealSlotLunch = "Lunch (11–14)"
    override val mealSlotSnack = "Afternoon (15–17)"
    override val mealSlotDinner = "Dinner (18–21)"
    override val mealSlotLateNight = "Late Night (22–04)"
    override val authTitleLogin = "Sign In to MOPO"
    override val authTitleRegister = "Create MOPO Account"
    override val authSubtitle = "Keep your preferences, eating habits, and food expenses neatly separated per account."
    override val authTabLogin = "Sign In"
    override val authTabRegister = "Register"
    override val authUsernameLabel = "Username"
    override val authUsernamePlaceholder = "e.g., rina_ugm"
    override val authPasswordLabel = "Password"
    override val authPasswordPlaceholder = "At least 6 characters"
    override val authEmailLabel = "Email (Optional)"
    override val authEmailPlaceholder = "e.g., rina@mopo.local"
    override val authCtaLogin = "Sign In"
    override val authCtaRegister = "Create Account"
    override val authBackendConnectedBadge = "Local Backend Connected"
    override val authOfflineBadge = "Local Offline Mode • 100% Active"
    override val authSecurityNote = "Passwords protected with PBKDF2-SHA256. Zero Firebase or public cloud servers."
    override val authShowPassword = "Show password"
    override val authHidePassword = "Hide password"
    override val onboardingTitle = "Not Sure What to Eat in Jogja?"
    override val onboardingSubtitle = "Decide where to eat fast & track your food spending — saved safely under your account."
    override val onboardingChooseLang = "Choose Language / Pilih Bahasa"
    override val onboardingProfileSection = "Account Preferences (Editable anytime)"
    override val onboardingNameLabel = "Nickname"
    override val onboardingNamePlaceholder = "e.g., Rina"
    override val onboardingAreaLabel = "Default Campus / Jogja Area"
    override val onboardingDailyBudgetLabel = "Daily Food Budget Limit (Rp)"
    override val onboardingMonthlyBudgetLabel = "Monthly Food Budget Limit (Rp)"
    override val onboardingCtaStart = "Start Using MOPO"
    override val onboardingPrivacyNote = "Stored locally in Room v2 & optionally synced with Local Backend."
    override val homeGreetingPrefix = "Hi"
    override val homeBudgetRemainingLabel = "Today's remaining budget"
    override val homeBudgetExceededLabel = "Today's budget exceeded by"
    override val filterCategoryTitle = "Food Category"
    override val filterBudgetTitle = "Max Budget / Meal"
    override val filterBudgetAll = "Any Budget"
    override val filterAreaTitle = "DIY Area & Sort"
    override val sortNearest = "Nearest"
    override val sortCheapest = "Cheapest"
    override val btnQuickPick = "Pick For Me!"
    override val btnQuickPickSub = "Solo decision in < 60s matching active filters"
    override val quickPickSheetTitle = "Quick Recommendation for You!"
    override val btnReroll = "Pick Again"
    override val btnViewDetail = "View Details"
    override val btnPickPlace = "Pick This Place"
    override val btnPickAndLog = "Pick This & Log Expense"
    override val homeResultCountPrefix = "Jogja Picks"
    override val spotsUnit = "spots"
    override val tiktokReviewChip = "TikTok Review"
    override val emptyHomeTitle = "No spots match your current filters"
    override val emptyHomeDesc = "Try raising your budget limit or picking another Yogyakarta area."
    override val btnIncreaseBudget = "Budget +Rp 10k"
    override val detailTitle = "Eatery Details"
    override val detailOpenHoursPrefix = "Open"
    override val detailPriceRangePrefix = "Real price range"
    override val detailMenuSection = "Food Menu Choice Cards"
    override val detailMenuHint = "Tap menu items to auto-sum your amount when logging expenses"
    override val detailMenuSignature = "Signature"
    override val detailMenuSelected = "Selected"
    override val detailReviewSection = "Jogja Food TikTok Reviews"
    override val detailReviewHint = "Tap any card to open directly on TikTok or your device browser"
    override val detailOpenOnTikTok = "Open on TikTok"
    override val emptyDetailMenu = "Detailed menu list is not available for this spot yet."
    override val emptyDetailReview = "No TikTok review links available for this spot yet."
    override val snackDecisionSaved = "Decision saved to History!"
    override val snackNoBrowser = "No browser or TikTok app found on this device."
    override val snackLinkInvalid = "Invalid review link."
    override val groupSetupTitle = "Group Poll (Pass-the-Phone)"
    override val groupOfflineInfo = "100% offline on 1 phone! Each friend votes privately in turns. Agree in < 3 min."
    override val groupRecentSessions = "Recent Group Poll Sessions"
    override val groupNewTitle = "Create New Group Poll"
    override val groupSessionNameLabel = "Session / Event Name"
    override val groupSessionPlaceholder = "e.g., Committee Lunch"
    override val groupMembersLabel = "Group Members (2–12 people)"
    override val groupMemberPlaceholder = "Type friend's name and tap +"
    override val groupBtnAddMember = "+ Add"
    override val groupQuickCountLabel = "Or quick-set:"
    override val groupPeopleUnit = "people"
    override val groupBudgetLabel = "Group Max Budget / Person"
    override val groupAreaLabel = "Agreed Yogyakarta Area"
    override val groupCategoryLabel = "Categories Included in Poll"
    override val groupCandidatesLabel = "Select 3–5 Candidate Eateries"
    override val groupBtnStart = "Start Pass-the-Phone Poll"
    override val groupTurnOf = "of"
    override val groupHandoffInstruction = "Pass the phone now to:"
    override val groupHandoffPrivacy = "Previous voter's choices are saved and hidden to keep voting fair."
    override val groupHandoffReadyPrefix = "I'm ready to vote —"
    override val groupVoteInstruction = "Pick 1 to 2 spots you'd love to eat at:"
    override val groupVoteSurprise = "Any / Surprise Me"
    override val groupVoteSubmitNextPrefix = "Submit & Pass to"
    override val groupVoteSubmitFinish = "Submit & See Winner"
    override val groupWinnerTitle = "Group Poll Result"
    override val groupWinnerBanner = "GROUP POLL WINNER!"
    override val groupWinnerAgreedSuffix = "members agreed"
    override val groupWinnerSavedNote = "Automatically saved to Decision History"
    override val groupTieTitle = "IT'S A TIE! (Top Votes Tied)"
    override val groupTieDesc = "Spin the fair Tie-Breaker or tap any tied spot to choose 1 winner."
    override val groupTieSpinBtn = "Spin Fair Tie-Breaker (Random)"
    override val groupTieResolvedRandom = "Decided by Fair Tie-Breaker Draw"
    override val groupTieResolvedHost = "Manually Selected by Host"
    override val groupVoteBreakdown = "Vote Breakdown"
    override val groupVotesUnit = "votes"
    override val groupCtaLogMyExpense = "Log My Expense Here"
    override val groupCtaNewPoll = "New Poll"
    override val groupResumeOngoing = "Resume Active Poll Session"
    override val dialogCancelPollTitle = "Cancel Group Poll Session?"
    override val dialogCancelPollMsg = "Votes entered in this session will not be saved."
    override val dialogCancelPollConfirm = "Yes, Cancel"
    override val dialogCancelPollDismiss = "Keep Voting"
    override val expenseTitle = "Food Expenses"
    override val expenseEditBudget = "Edit Budget"
    override val periodDaily = "Daily"
    override val periodWeekly = "Weekly"
    override val periodMonthly = "Monthly"
    override val totalDailyLabel = "Today's Total Spending"
    override val totalWeeklyLabel = "This Week's Total Spending"
    override val totalMonthlyLabel = "This Month's Total Spending"
    override val limitLabel = "Limit"
    override val leftLabel = "Left"
    override val statusSafe = "Your food budget is on track"
    override val statusWarning = "Approaching your budget limit!"
    override val statusOverPrefix = "Over budget by"
    override val categoryBreakdownTitle = "Spending by Category"
    override val expenseListTitle = "Expense History"
    override val entriesUnit = "entries"
    override val fabAddExpense = "Log Meal"
    override val sourceSolo = "Solo"
    override val sourceGroup = "Group"
    override val sourceManual = "Manual"
    override val formAddTitle = "Log Food Expense"
    override val formEditTitle = "Edit Food Expense"
    override val formAmountLabel = "Amount Paid (Rp • Required)"
    override val formQuickAddLabel = "Quick add:"
    override val formFoodLabel = "Meal / Food Name (Required)"
    override val formFoodPlaceholder = "e.g., Chicken Soto"
    override val formPlaceLabel = "Eatery / Place Name (Optional)"
    override val formPlacePlaceholder = "e.g., Warung Soto Pogung Sari"
    override val formCategoryLabel = "Food Category"
    override val formDateTimeLabel = "Meal Date & Time"
    override val formNotesLabel = "Additional Notes (Optional)"
    override val formNotesPlaceholder = "e.g., Extra iced tea + fritter"
    override val formSaveNew = "Save Expense"
    override val formSaveChanges = "Save Changes"
    override val formFromDecisionPrefix = "From decision"
    override val emptyExpenseTitle = "No food expenses logged yet"
    override val emptyExpenseDesc = "Log every meal you buy so your pocket money stays under control."
    override val emptyExpenseCta = "+ Log Your First Meal"
    override val dialogDeleteExpenseTitle = "Delete Expense Entry?"
    override val dialogDeleteExpenseMsg = "This record will be permanently deleted from local storage."
    override val dialogEditBudgetTitle = "Edit Food Budget Limits"
    override val snackExpenseSaved = "Expense saved successfully!"
    override val snackExpenseUpdated = "Expense updated."
    override val snackExpenseDeleted = "Expense entry deleted."
    override val favHistTitle = "Favorites & Decision History"
    override val tabFavorites = "Favorites"
    override val tabHistory = "Decision History"
    override val filterAllModes = "All"
    override val clearAll = "Clear All"
    override val emptyFavTitle = "No favorite spots yet"
    override val emptyFavDesc = "Tap the heart icon on any eatery to save it here."
    override val exploreEateriesCta = "Explore Eateries"
    override val emptyHistTitle = "No decision history yet"
    override val emptyHistDesc = "Try Solo Quick Pick or Group Poll to get started."
    override val logFromHistoryCta = "+ Log Expense"
    override val loggedBadge = "Logged"
    override val dialogDeleteHistoryTitle = "Delete Decision History?"
    override val dialogDeleteHistoryMsg = "This history entry will be deleted. Your food expenses remain safe."
    override val dialogClearHistoryTitle = "Clear All Decision History?"
    override val dialogClearHistoryMsg = "All Solo & Group decision history will be cleared. Your food expenses remain safe."
    override val snackHistoryDeleted = "History entry deleted."
    override val snackHistoryCleared = "All decision history cleared."
    override val profileTitle = "Profile & Settings"
    override val profileOfflineBadge = "Local-First • Yogyakarta Local Catalog"
    override val profileShortcutTitle = "Favorites & Decision History"
    override val profileLangTitle = "App Language / Bahasa Aplikasi"
    override val profileThemeTitle = "Theme Appearance"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val themeSystem = "System"
    override val profileEditSectionTitle = "Edit Account Profile & Budget Limits"
    override val profileGpsToggleLabel = "Use Local GPS when available"
    override val profileGpsToggleSub = "Coordinates are only used briefly in RAM and never stored."
    override val profileSaveBtn = "Save Profile"
    override val profileReopenOnboarding = "Re-open Initial Setup Screen"
    override val profilePerDaySuffix = "/day"
    override val profilePerMonthSuffix = "/mo"
    override val profileLogoutBtn = "Log Out"
    override val dialogLogoutTitle = "Log Out of Account?"
    override val dialogLogoutMsg = "Your active session will end. All your expenses, favorites, settings, and habits remain safely stored."
    override val dialogLogoutConfirm = "Yes, Log Out"
    override val habitsCardTitle = "My Eating Habits"
    override val habitsEmptyHint = "No meal activity yet. Pick eateries or log expenses to build your eating habits automatically."
    override val habitsTopCategoryLabel = "Top Category"
    override val habitsFavoriteAreaLabel = "Most Frequent Area"
    override val habitsAvgSpendLabel = "Avg Spend / Meal"
    override val habitsPeakSlotLabel = "Peak Meal Time"
    override val habitsTopPlaceLabel = "Go-To Eatery"
    override val habitsSoloLabel = "Solo"
    override val habitsGroupLabel = "Group"
    override val habitsTxLabel = "Expenses"
    override val syncCardTitle = "Local Backend Sync"
    override val syncStatusConnected = "Connected"
    override val syncStatusOffline = "Local Offline Mode"
    override val syncStatusSyncing = "Syncing..."
    override val syncUrlLabel = "Local Server URL"
    override val syncSaveUrlBtn = "Save URL"
    override val syncNowBtn = "Sync Now"
    override val syncLastSyncLabel = "Last synced"
    override val syncNeverLabel = "Not synced yet"
    override val snackSyncSuccess = "Account & eating habits synced!"
    override val snackSyncOffline = "Local server offline — all data remains safe on device."
    override val syncAuthRequired = "This account is not linked to the local server yet. Log out and sign in again while the server is running to enable sync."
    override val syncFailed = "Sync failed. Your data remains safe on this device, please try again later."
    override val syncOffline = "Local server offline — all data remains safe on device."
    override val snackBackendUrlSaved = "Local backend URL updated."
    override val snackLoggedOut = "Logged out successfully."
    override val snackFavAdded = "Saved to Favorites"
    override val snackFavRemoved = "Removed from Favorites"
    override val snackProfileSaved = "Profile & budget limits saved!"
    override val snackTieWinnerPicked = "Tie-Breaker winner selected!"
    override val footerAppInfo = "MOPO v1.0 • Local Room v2 & Local Backend • Yogyakarta Local Catalog"
    override val errBudgetMin = "Enter a budget limit of at least Rp 5,000."
    override val errBudgetTooHigh = "Budget is too high. Maximum is Rp 50,000,000 per day or Rp 500,000,000 per month."
    override val errMonthlyLessDaily = "Monthly budget cannot be lower than daily budget."
    override val errAmountRequired = "Enter a positive amount greater than Rp 0."
    override val errAmountTooLarge = "Amount is too large, please double-check the Rupiah figure."
    override val errFoodNameRequired = "Meal name is required."
    override val errProfileNameEmpty = "Nickname must be at least 1 character."
    override val errGroupMinMembers = "Add at least 2 members to start a Group Poll."
    override val errGroupMaxMembers = "Maximum 12 members per Group Poll session."
    override val errGroupDuplicateMember = "Member name already exists, please differentiate it."
    override val errGroupMinCandidates = "Select at least 2 candidate spots (3–5 recommended)."
    override val errGroupMaxCandidates = "Max 5 candidates to keep polling under 3 minutes."
    override val errGroupMinVotePick = "Select at least 1 spot or tap 'Any / Surprise Me'."
    override val errGroupMaxVotePick = "Maximum 2 choices per member."
    override val errUsernameInvalid = "Username must be 3–30 chars (lowercase letters, digits, dot, or underscore)."
    override val errPasswordInvalid = "Password must be 6–72 characters and cannot be blank."
    override val errEmailInvalid = "Please enter a valid email address."
    override val errUsernameTaken = "Username is already taken. Please choose another."
    override val errInvalidCredentials = "Invalid username or password."
    override val errBackendUrlInvalid = "Use a valid local address (e.g. http://10.0.2.2:8085 or http://127.0.0.1:8085)."
}

fun stringsForLanguage(language: AppLanguage): MopoStrings =
    if (language == AppLanguage.ENGLISH) EnglishStrings else IndonesianStrings

val LocalMopoStrings = staticCompositionLocalOf<MopoStrings> { IndonesianStrings }
