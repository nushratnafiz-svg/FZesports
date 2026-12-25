package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApkDownloadState
import com.example.data.AppPreferences
import com.example.data.AppSettings
import com.example.data.AppUpdateManager
import com.example.data.AuditLog
import com.example.data.DiamondPack
import com.example.data.Dispute
import com.example.data.FZAdminRepository
import com.example.data.FZRepository
import com.example.data.Guild
import com.example.data.LeaderboardEntry
import com.example.data.MatchCategory
import com.example.data.NotificationItem
import com.example.data.PaymentProof
import com.example.data.PromoCode
import com.example.data.Registration
import com.example.data.RoomVault
import com.example.data.Ticket
import com.example.data.Tournament
import com.example.BuildConfig
import com.example.data.BracketSlot
import com.example.data.Challenge
import com.example.data.ClanWar
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ConnectivityObserver
import com.example.data.FZChallengeAndClaimsRepository
import com.example.data.FZChatRepository
import com.example.data.FZE2ECryptoEngine
import com.example.data.FZLuckyDrawRepository
import com.example.data.FZSocialAndArenaRepository
import com.example.data.FXAudioEngine
import com.example.data.LobbyChatMessage
import com.example.data.LuckyDrawRecord
import com.example.data.LuckyVoucher
import com.example.data.LuckyWheelSegment
import com.example.data.MatchBookmark
import com.example.data.MissionClaim
import com.example.data.MissionProgress
import com.example.data.ModeTemplate
import com.example.data.PlatformRevenue
import com.example.data.PlayerDirectoryEntry
import com.example.data.PrizeTier
import com.example.data.ReferralRecord
import com.example.data.RemoteReleaseInfo
import com.example.data.SfxMode
import com.example.data.SfxType
import com.example.data.TournamentStanding
import com.example.data.TxMethod
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UpdatePromptState
import com.example.data.UserPrefs
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VictoryClaim
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.bi
import com.example.data.defaultModeTemplateFor
import com.example.data.friendlyError
import com.example.ui.theme.AppThemeId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.crypto.SecretKey

class FZViewModel(
    private val repo: FZRepository,
    private val adminRepo: FZAdminRepository,
    private val claimsRepo: FZChallengeAndClaimsRepository,
    private val socialRepo: FZSocialAndArenaRepository,
    private val chatRepo: FZChatRepository,
    private val luckyRepo: FZLuckyDrawRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val prefs: AppPreferences,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userPrefs: StateFlow<UserPrefs> = prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPrefs())

    val profile: StateFlow<UserProfile?> = repo.observeUserProfile(currentUserId).safeState(null)
    val wallet: StateFlow<Wallet?> = repo.observeWallet(currentUserId).safeState(null)
    val dbRole: StateFlow<String?> = repo.observeAdminRole(currentUserId).safeState(null)
    val tournaments: StateFlow<List<Tournament>> = repo.observeTournaments(currentUserId).safeState(emptyList())
    val myRegistrations: StateFlow<List<Registration>> = repo.observeMyRegistrations(currentUserId).safeState(emptyList())
    val myTransactions: StateFlow<List<WalletTransaction>> = repo.observeMyTransactions(currentUserId).safeState(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = repo.observeNotifications(currentUserId).safeState(emptyList())
    val paymentProofs: StateFlow<List<PaymentProof>> = repo.observePaymentProofs(currentUserId).safeState(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = repo.observeLeaderboard(currentUserId).safeState(emptyList())
    val settings: StateFlow<AppSettings> = repo.observeSettings(currentUserId).safeState(AppSettings())
    val myGuilds: StateFlow<List<Guild>> = repo.observeMyGuilds(currentUserId).safeState(emptyList())
    val allGuilds: StateFlow<List<Guild>> = socialRepo.observeAllGuilds().safeState(emptyList())
    val clanWars: StateFlow<List<ClanWar>> = socialRepo.observeClanWars().safeState(emptyList())
    val myBookmarks: StateFlow<List<MatchBookmark>> = socialRepo.observeBookmarks(currentUserId).safeState(emptyList())
    val myReferrals: StateFlow<List<ReferralRecord>> = socialRepo.observeMyReferrals(currentUserId).safeState(emptyList())
    val missionClaims: StateFlow<List<MissionClaim>> = socialRepo.observeMissionClaims(currentUserId).safeState(emptyList())
    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline().safeState(true)
    val myTickets: StateFlow<List<Ticket>> = repo.observeMyTickets(currentUserId).safeState(emptyList())
    val myDisputes: StateFlow<List<Dispute>> = repo.observeMyDisputes(currentUserId).safeState(emptyList())

    // Resolved authoritative staff role (designated admin UID, verified email, OR trusted /admins/{uid})
    val effectiveRole: StateFlow<UserRole> = combine(dbRole, profile) { adminDocRole, prof ->
        val emailVerified = Firebase.auth.currentUser?.isEmailVerified == true
        val emailLower = currentUserEmail.lowercase()
        when {
            currentUserId == "Vc7ytKTJ4Abx6n7W8sUnjnFOG273" -> UserRole.SUPER_ADMIN
            emailVerified && (emailLower == "nushratnafiz@gmail.com" || emailLower == "nafizshahoriar2010@gmail.com") ->
                UserRole.SUPER_ADMIN
            adminDocRole == "super_admin" -> UserRole.SUPER_ADMIN
            adminDocRole == "match_host" -> UserRole.MATCH_HOST
            else -> prof?.parsedRole ?: UserRole.PLAYER
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserRole.PLAYER)

    val unreadCount: StateFlow<Int> = notifications.combine(profile) { list, _ ->
        list.count { !it.read && it.userId == currentUserId } + list.count { !it.read && it.userId == "ALL" }.coerceAtMost(1)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    // Admin / Host streams (only collected when AdminDashboard opens)
    val allUsers: StateFlow<List<UserProfile>> = adminRepo.observeAllUsers().safeState(emptyList())
    val allTransactions: StateFlow<List<WalletTransaction>> = adminRepo.observeAllTransactions().safeState(emptyList())
    val allRegistrations: StateFlow<List<Registration>> = adminRepo.observeAllRegistrations().safeState(emptyList())
    val allDisputes: StateFlow<List<Dispute>> = adminRepo.observeAllDisputes().safeState(emptyList())
    val allTickets: StateFlow<List<Ticket>> = adminRepo.observeAllTickets().safeState(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = adminRepo.observeAuditLogs().safeState(emptyList())
    val promoCodes: StateFlow<List<PromoCode>> = adminRepo.observePromoCodes().safeState(emptyList())
    val modeTemplates: StateFlow<List<ModeTemplate>> = claimsRepo.observeModeTemplates().safeState(emptyList())
    val challenges: StateFlow<List<Challenge>> = claimsRepo.observeChallenges().safeState(emptyList())
    val myVictoryClaims: StateFlow<List<VictoryClaim>> = claimsRepo.observeMyVictoryClaims(currentUserId).safeState(emptyList())
    val allVictoryClaims: StateFlow<List<VictoryClaim>> = claimsRepo.observeVictoryClaimsForStaff().safeState(emptyList())
    val allTournamentsForStaff: StateFlow<List<Tournament>> = claimsRepo.observeAllTournamentsForStaff().safeState(emptyList())
    val platformRevenue: StateFlow<List<PlatformRevenue>> = claimsRepo.observePlatformRevenue().safeState(emptyList())

    // WhatsApp-style E2EE Chat & Lucky Draw Arena streams
    val playerDirectory: StateFlow<List<PlayerDirectoryEntry>> = chatRepo.observePlayerDirectory().safeState(emptyList())
    val chatThreads: StateFlow<List<ChatThread>> = chatRepo.observeMyChats(currentUserId).safeState(emptyList())
    val supportThreads: StateFlow<List<ChatThread>> = chatRepo.observeSupportChatsForStaff().safeState(emptyList())
    val totalChatUnread: StateFlow<Int> = chatThreads.combine(effectiveRole) { list, _ ->
        list.sumOf { (it.unreadCounts[currentUserId] ?: 0L).coerceAtLeast(0L) }.toInt()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    val luckyVouchers: StateFlow<List<LuckyVoucher>> = luckyRepo.observeMyVouchers(currentUserId).safeState(emptyList())
    val luckyDraws: StateFlow<List<LuckyDrawRecord>> = luckyRepo.observeMyDraws(currentUserId).safeState(emptyList())

    private val _e2eeReady = MutableStateFlow(false)
    val e2eeReady: StateFlow<Boolean> = _e2eeReady.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _chatSendError = MutableStateFlow<String?>(null)
    val chatSendError: StateFlow<String?> = _chatSendError.asStateFlow()

    fun clearChatSendError() {
        _chatSendError.value = null
    }

    fun effectiveTemplateFor(category: MatchCategory): ModeTemplate =
        modeTemplates.value.firstOrNull { it.category.equals(category.name, ignoreCase = true) }
            ?: defaultModeTemplateFor(category)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _celebrationNonce = MutableStateFlow(0L)
    val celebrationNonce: StateFlow<Long> = _celebrationNonce.asStateFlow()

    private val _sfxEvent = MutableStateFlow<Pair<Long, SfxType>?>(null)
    val sfxEvent: StateFlow<Pair<Long, SfxType>?> = _sfxEvent.asStateFlow()

    fun emitSfx(type: SfxType) {
        _sfxEvent.value = System.nanoTime() to type
    }

    private val _roomVault = MutableStateFlow<UiState<RoomVault>?>(null)
    val roomVault: StateFlow<UiState<RoomVault>?> = _roomVault.asStateFlow()

    private val _hasPurgedDemo = MutableStateFlow(false)
    private val _dismissedUpdateVersion = MutableStateFlow(0L)
    private val _remoteRelease = MutableStateFlow<RemoteReleaseInfo?>(null)
    private val _lastAutoCheckedFeed = MutableStateFlow("")
    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()
    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()
    private val _apkDownloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val apkDownloadState: StateFlow<ApkDownloadState> = _apkDownloadState.asStateFlow()

    val updatePromptState: StateFlow<UpdatePromptState> = combine(
        settings,
        _remoteRelease,
        _dismissedUpdateVersion
    ) { cfg, remote, dismissedVer ->
        val localVer = BuildConfig.VERSION_CODE.toLong()
        val fsCode = cfg.latestVersionCode
        val remoteCode = remote?.versionCode ?: 0L
        val useRemote = remote != null && remoteCode >= fsCode && remote.downloadUrl.isNotBlank()

        val bestCode = if (useRemote) remoteCode else fsCode
        val bestName = if (useRemote) remote!!.versionName else cfg.latestVersionName.ifBlank { fsCode.toString() }
        val bestUrl = if (useRemote) remote!!.downloadUrl else cfg.updateDownloadUrl
        val bestSha = if (useRemote) remote!!.sha256.ifBlank { cfg.updateSha256 } else cfg.updateSha256
        val bestFile = if (useRemote) remote!!.apkFile else "fzesports.apk"
        val bestSize = if (useRemote) remote!!.sizeBytes else 0L
        val bestSource = if (useRemote) remote!!.sourceLabel else "Official"
        val bestForce = cfg.forceUpdate || (remote?.forceUpdate == true)
        val bestNotesBn = if (useRemote && remote!!.notesBn.isNotBlank()) remote.notesBn else cfg.updateNotesBn
        val bestNotesEn = if (useRemote && remote!!.notesEn.isNotBlank()) remote.notesEn else cfg.updateNotesEn

        if (bestCode > localVer) {
            if (bestForce) {
                UpdatePromptState.Mandatory(
                    versionName = bestName,
                    versionCode = bestCode,
                    downloadUrl = bestUrl,
                    notesBn = bestNotesBn,
                    notesEn = bestNotesEn,
                    sha256 = bestSha,
                    fileName = bestFile,
                    sizeBytes = bestSize,
                    sourceLabel = bestSource
                )
            } else if (dismissedVer < bestCode) {
                UpdatePromptState.Optional(
                    versionName = bestName,
                    versionCode = bestCode,
                    downloadUrl = bestUrl,
                    notesBn = bestNotesBn,
                    notesEn = bestNotesEn,
                    sha256 = bestSha,
                    fileName = bestFile,
                    sizeBytes = bestSize,
                    sourceLabel = bestSource
                )
            } else {
                UpdatePromptState.None
            }
        } else {
            UpdatePromptState.None
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UpdatePromptState.None)

    private val _profileLoadedOnce = MutableStateFlow(false)
    val profileLoadedOnce: StateFlow<Boolean> = _profileLoadedOnce.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeUserProfile(currentUserId)
                .catch { _profileLoadedOnce.value = true }
                .collect {
                    _profileLoadedOnce.value = true
                }
        }
        viewModelScope.launch {
            effectiveRole.collect { role ->
                if (role == UserRole.SUPER_ADMIN && !_hasPurgedDemo.value) {
                    _hasPurgedDemo.value = true
                    repo.autoPurgeDemoIfAdmin(true)
                }
            }
        }
        viewModelScope.launch {
            combine(settings, userPrefs) { cfg, p -> cfg.updateFeedUrl.trim() to p.autoUpdateCheck }
                .collect { (feedUrl, autoCheck) ->
                    if (autoCheck && feedUrl.isNotBlank() && feedUrl != _lastAutoCheckedFeed.value) {
                        _lastAutoCheckedFeed.value = feedUrl
                        checkForUpdates(manual = false)
                    }
                }
        }
        viewModelScope.launch {
            combine(profile, effectiveRole) { p, r -> p to r }.collect { (p, r) ->
                if (currentUserId.isNotBlank()) {
                    val safeIgn = p?.ign?.trim().takeIf { !it.isNullOrBlank() }
                        ?: currentUserEmail.substringBefore("@").ifBlank { "FZ Player" }
                    val safeFfUid = p?.ffUid?.trim().takeIf { !it.isNullOrBlank() } ?: "10000"
                    chatRepo.ensureIdentityBootstrapped(
                        uid = currentUserId,
                        ign = safeIgn,
                        ffUid = safeFfUid,
                        role = r.key
                    ).onSuccess {
                        _e2eeReady.value = true
                    }
                }
            }
        }
    }

    fun dismissOptionalUpdate(versionCode: Long) {
        _dismissedUpdateVersion.value = versionCode
        if (_apkDownloadState.value !is ApkDownloadState.Downloading) {
            _apkDownloadState.value = ApkDownloadState.Idle
        }
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoUpdateCheck(enabled)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_isCheckingUpdate.value) return
        val cfg = settings.value
        val feedUrl = cfg.updateFeedUrl.trim()
        val localCode = BuildConfig.VERSION_CODE.toLong()
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _dismissedUpdateVersion.value = 0L
            try {
                if (feedUrl.isNotBlank()) {
                    AppUpdateManager.fetchLatestRelease(feedUrl)
                        .onSuccess { info ->
                            _remoteRelease.value = info
                            prefs.setLastUpdateCheckMillis(System.currentTimeMillis())
                            val maxCode = maxOf(info.versionCode, cfg.latestVersionCode)
                            val maxName = if (info.versionCode >= cfg.latestVersionCode) info.versionName else cfg.latestVersionName
                            if (maxCode > localCode) {
                                val msg = bi(bn, "নতুন আপডেট পাওয়া গেছে: v$maxName ($maxCode)", "Update available: v$maxName ($maxCode)")
                                _updateCheckMessage.value = msg
                                if (manual) showToast(msg)
                            } else {
                                val msg = bi(bn, "আপনার অ্যাপ সর্বশেষ ভার্সনে আছে (v${BuildConfig.VERSION_NAME})", "You are on the latest version (v${BuildConfig.VERSION_NAME})")
                                _updateCheckMessage.value = msg
                                if (manual) showToast(msg)
                            }
                        }
                        .onFailure { err ->
                            prefs.setLastUpdateCheckMillis(System.currentTimeMillis())
                            if (cfg.latestVersionCode > localCode) {
                                val msg = bi(bn, "নতুন আপডেট পাওয়া গেছে: v${cfg.latestVersionName}", "Update available: v${cfg.latestVersionName}")
                                _updateCheckMessage.value = msg
                                if (manual) showToast(msg)
                            } else if (manual) {
                                val msg = bi(bn, "আপডেট ফিড চেক করা যায়নি: ${err.message ?: "Error"}", "Could not check feed: ${err.message ?: "Error"}")
                                _updateCheckMessage.value = msg
                                showToast(msg, isError = true)
                            }
                        }
                } else {
                    prefs.setLastUpdateCheckMillis(System.currentTimeMillis())
                    if (cfg.latestVersionCode > localCode) {
                        val msg = bi(bn, "নতুন আপডেট পাওয়া গেছে: v${cfg.latestVersionName}", "Update available: v${cfg.latestVersionName}")
                        _updateCheckMessage.value = msg
                        if (manual) showToast(msg)
                    } else {
                        val msg = bi(bn, "আপনার অ্যাপ সর্বশেষ ভার্সনে আছে (v${BuildConfig.VERSION_NAME})", "You are on the latest version (v${BuildConfig.VERSION_NAME})")
                        _updateCheckMessage.value = msg
                        if (manual) showToast(msg)
                    }
                }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun testUpdateFeed(rawUrl: String) {
        val clean = rawUrl.trim()
        if (clean.isBlank()) {
            showToast(bi(bn, "প্রথমে GitHub বা version.json লিংক দিন।", "Enter a GitHub repo or version.json URL first."), isError = true)
            return
        }
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            try {
                AppUpdateManager.fetchLatestRelease(clean)
                    .onSuccess { info ->
                        _remoteRelease.value = info
                        showToast(
                            bi(
                                bn,
                                "ফিড সফল! v${info.versionName} (Code ${info.versionCode}) • ${info.apkFile}",
                                "Feed OK! v${info.versionName} (Code ${info.versionCode}) • ${info.apkFile}"
                            )
                        )
                    }
                    .onFailure { err ->
                        showToast(
                            bi(bn, "ফিড ত্রুটি: ${err.message}", "Feed error: ${err.message}"),
                            isError = true
                        )
                    }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun startUpdateDownload(context: Context, url: String, sha256: String, fileName: String) {
        if (_apkDownloadState.value is ApkDownloadState.Downloading || _apkDownloadState.value is ApkDownloadState.Verifying) return
        val appCtx = context.applicationContext
        viewModelScope.launch {
            AppUpdateManager.downloadApk(
                context = appCtx,
                url = url,
                expectedSha256 = sha256,
                fileName = fileName
            ).collect { st ->
                _apkDownloadState.value = st
                when (st) {
                    is ApkDownloadState.ReadyToInstall -> {
                        AppUpdateManager.launchInstallIntent(appCtx, st.file).onFailure {
                            showToast(bi(bn, "ইনস্টলার খোলা যায়নি।", "Could not open APK installer."), isError = true)
                        }
                    }
                    is ApkDownloadState.Error -> showToast(st.message, isError = true)
                    else -> Unit
                }
            }
        }
    }

    fun installDownloadedApk(context: Context) {
        val file = when (val st = _apkDownloadState.value) {
            is ApkDownloadState.ReadyToInstall -> st.file
            is ApkDownloadState.PermissionRequired -> st.file
            else -> return
        }
        AppUpdateManager.launchInstallIntent(context.applicationContext, file).onSuccess {
            if (!AppUpdateManager.needsInstallPermission(context)) {
                _apkDownloadState.value = ApkDownloadState.ReadyToInstall(file)
            }
        }.onFailure { err ->
            showToast(err.message ?: bi(bn, "ইনস্টলার খোলা যায়নি।", "Could not launch installer."), isError = true)
        }
    }

    fun observeStandings(tournamentId: String): Flow<List<TournamentStanding>> =
        repo.observeTournamentStandings(tournamentId, currentUserId).catch { emit(emptyList()) }

    private val bn: Boolean get() = userPrefs.value.isBangla

    fun showToast(text: String, isError: Boolean = false) {
        _toast.value = ToastMessage(System.currentTimeMillis(), text, isError)
        if (isError) emitSfx(SfxType.ALERT_TICK)
    }

    fun clearToast() {
        _toast.value = null
    }

    fun triggerCelebration() {
        _celebrationNonce.value = System.currentTimeMillis()
        emitSfx(SfxType.BOOYAH_FANFARE)
    }

    fun setBangla(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setBangla(enabled)
            repo.updateUserPrefs(preferredLang = if (enabled) "bn" else "en")
        }
    }

    fun setLiteAnimations(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLiteAnimations(enabled)
            repo.updateUserPrefs(liteAnimations = enabled)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        FXAudioEngine.setMode(if (enabled) SfxMode.FULL else SfxMode.OFF)
        viewModelScope.launch {
            prefs.setSoundEnabled(enabled)
            repo.updateUserPrefs(soundEnabled = enabled)
        }
    }

    fun setSfxMode(mode: SfxMode) {
        FXAudioEngine.setMode(mode)
        viewModelScope.launch {
            prefs.setSfxMode(mode.key)
            repo.updateUserPrefs(soundEnabled = mode != SfxMode.OFF)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(enabled)
            repo.updateUserPrefs(notificationsEnabled = enabled)
        }
    }

    fun setThemeId(themeId: AppThemeId) {
        viewModelScope.launch {
            prefs.setThemeId(themeId.key)
        }
    }

    fun savePlayerBinding(
        ign: String,
        ffUid: String,
        phone: String,
        referralCode: String,
        deviceId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.savePlayerBinding(ign, ffUid, phone, referralCode, deviceId)
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(bi(bn, "প্লেয়ার প্রোফাইল যাচাইকৃত! অফিশিয়াল FZ ওয়ালেট চালু হয়েছে।", "Player profile verified! Official FZ Wallet activated."))
                onSuccess()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun updatePlayerSettings(
        ign: String,
        ffUid: String,
        phone: String,
        bkashNumber: String,
        nagadNumber: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updatePlayerSettings(
                ign = ign,
                ffUid = ffUid,
                phone = phone,
                bkashNumber = bkashNumber,
                nagadNumber = nagadNumber,
                currentReferralCode = profile.value?.referralCode.orEmpty()
            )
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(
                    bi(
                        bn,
                        "প্রোফাইল, UID ও পেমেন্ট নম্বর আপডেট হয়েছে!",
                        "Profile, UID & payment numbers updated!"
                    )
                )
                onSuccess()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun joinTournament(
        tournament: Tournament,
        teamMembers: List<String> = emptyList(),
        voucher: LuckyVoucher? = null,
        onSuccess: (String) -> Unit = {}
    ) {
        val prof = profile.value ?: run {
            showToast(bi(bn, "অনুগ্রহ করে আগে আপনার Free Fire প্রোফাইল সম্পূর্ণ করুন।", "Please complete your Free Fire profile first."), isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.joinTournament(tournament, prof, teamMembers, voucher)
            _isBusy.value = false
            res.onSuccess { status ->
                emitSfx(SfxType.GUN_SHOT)
                triggerCelebration()
                showToast(
                    when {
                        voucher != null -> bi(bn, "${tournament.matchCode} এর ফ্রি পাস (${voucher.voucherCode}) ব্যবহার হয়েছে!", "Free Pass (${voucher.voucherCode}) applied for ${tournament.matchCode}!")
                        status == "WAITLIST" -> bi(bn, "${tournament.matchCode} এর ওয়েটলিস্টে যুক্ত হয়েছেন!", "Added to Waitlist for ${tournament.matchCode}!")
                        else -> bi(bn, "${tournament.matchCode} এর ম্যাচ টিকিট নিশ্চিত হয়েছে!", "Match Ticket confirmed for ${tournament.matchCode}!")
                    }
                )
                onSuccess(status)
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun checkIn(tournamentId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.checkInMatch(tournamentId)
            _isBusy.value = false
            res.onSuccess {
                emitSfx(SfxType.RELOAD_LOCK)
                showToast(bi(bn, "চেক-ইন সম্পন্ন! রুমের জন্য আপনাকে প্রস্তুত দেখানো হচ্ছে।", "Checked in! You're marked Ready for the room."))
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun loadRoomVault(tournamentId: String) {
        viewModelScope.launch {
            _roomVault.value = UiState.Loading
            val res = repo.getRoomVault(tournamentId)
            _roomVault.value = res.fold(
                onSuccess = {
                    emitSfx(SfxType.RELOAD_LOCK)
                    UiState.Success(it)
                },
                onFailure = { UiState.Error(friendlyError(it)) }
            )
        }
    }

    fun clearRoomVault() {
        _roomVault.value = null
    }

    fun submitDeposit(
        method: TxMethod,
        amount: Long,
        senderNumber: String,
        trxId: String,
        screenshotData: String,
        onSuccess: () -> Unit = {}
    ) {
        val prof = profile.value ?: return
        val cfg = settings.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.submitDeposit(
                prof, method, amount, senderNumber, trxId, screenshotData,
                cfg.minDeposit, cfg.maxDeposit
            )
            _isBusy.value = false
            res.onSuccess {
                showToast(bi(bn, "ডিপোজিট জমা হয়েছে! অ্যাডমিন স্ক্রিনশট যাচাইয়ের অপেক্ষায়।", "Deposit submitted! Waiting for Admin screenshot check."))
                onSuccess()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun requestWithdrawal(method: TxMethod, amount: Long, receiver: String, onSuccess: () -> Unit = {}) {
        val prof = profile.value ?: return
        val cfg = settings.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.requestWithdrawal(prof, method, amount, receiver, cfg.minWithdraw, cfg.maxWithdraw)
            _isBusy.value = false
            res.onSuccess {
                showToast(bi(bn, "৳$amount উইথড্র অনুরোধ জমা হয়েছে!", "Withdrawal request submitted for ৳$amount!"))
                onSuccess()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun cancelWithdrawal(txId: String) {
        viewModelScope.launch {
            val res = repo.cancelPendingWithdrawal(txId)
            res.onSuccess { showToast(bi(bn, "উইথড্র বাতিল করা হয়েছে।", "Withdrawal canceled.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun redeemDiamonds(pack: DiamondPack, targetUid: String, onSuccess: () -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.redeemDiamonds(prof, pack, targetUid)
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(bi(bn, "UID $targetUid এর জন্য ${pack.title} অর্ডার সম্পন্ন!", "${pack.title} order placed for UID $targetUid!"))
                onSuccess()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun claimDailyCheckIn() {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.claimDailyCheckIn(prof)
            _isBusy.value = false
            res.onSuccess { reward ->
                triggerCelebration()
                showToast(bi(bn, "+৳$reward ডেইলি চেক-ইন বোনাস পেয়েছেন!", "Claimed +৳$reward Daily Check-In Bonus!"))
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun redeemPromoCode(code: String, onDone: (Long) -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.redeemPromoCode(prof, code)
            _isBusy.value = false
            res.onSuccess { amount ->
                triggerCelebration()
                showToast(bi(bn, "প্রোমো কোড সফল! +৳$amount বোনাস যুক্ত হয়েছে।", "Promo applied! +৳$amount bonus credited."))
                onDone(amount)
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun saveGuild(
        name: String,
        tag: String,
        members: List<String>,
        existingId: String? = null,
        existingInviteCode: String = "",
        existingMemberUids: List<String> = emptyList(),
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.saveGuild(name, tag, members, existingId, existingInviteCode, existingMemberUids)
            _isBusy.value = false
            res.onSuccess { code ->
                showToast(bi(bn, "স্কোয়াড সেভ হয়েছে! কোড: $code", "Squad saved! Code: $code"))
                onDone(code)
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun joinGuildByCode(inviteCode: String, onDone: () -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.joinGuildByCode(prof, inviteCode)
            _isBusy.value = false
            res.onSuccess { name ->
                triggerCelebration()
                showToast(bi(bn, "$name স্কোয়াডে যুক্ত হয়েছেন!", "Joined squad $name!"))
                onDone()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun submitDispute(tournamentId: String, reason: String, ssData: String = "", onDone: () -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.submitDispute(prof, tournamentId, reason, ssData, proofType = "DISPUTE")
            _isBusy.value = false
            res.onSuccess {
                showToast(bi(bn, "রিপোর্ট অ্যাডমিন ও অ্যান্টি-চিট টিমের কাছে জমা হয়েছে।", "Report submitted to Admin & anti-cheat team."))
                onDone()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun submitKillProof(tournamentId: String, claimedKills: Long, note: String, ssData: String, onDone: () -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.submitDispute(
                prof, tournamentId,
                reason = note.ifBlank { "Kill proof: $claimedKills kills" },
                screenshotData = ssData,
                proofType = "KILL_PROOF",
                claimedKills = claimedKills
            )
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(bi(bn, "কিল প্রুফ স্ক্রিনশট জমা হয়েছে!", "Kill proof screenshot submitted!"))
                onDone()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun submitTicket(subject: String, message: String, onDone: () -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.submitTicket(prof, subject, message)
            _isBusy.value = false
            res.onSuccess {
                showToast(bi(bn, "সাপোর্ট টিকিট খোলা হয়েছে!", "Support ticket opened!"))
                onDone()
            }.onFailure {
                showToast(friendlyError(it), isError = true)
            }
        }
    }

    fun markNotificationRead(item: NotificationItem) {
        viewModelScope.launch { repo.markNotificationRead(item.id, item.userId) }
    }

    // --- Missions, Ranks & Live Lobby Chat ---
    fun claimMissionXp(mission: MissionProgress) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            socialRepo.claimMissionXp(prof, mission)
                .onSuccess { (xp, rankedUp) ->
                    if (rankedUp) {
                        triggerCelebration()
                        showToast(bi(bn, "র‍্যাংক আপ! +$xp XP অর্জিত!", "RANK UP! Earned +$xp XP!"))
                    } else {
                        emitSfx(SfxType.COIN_CHIME)
                        showToast(bi(bn, "+$xp XP রিওয়ার্ড যুক্ত হয়েছে!", "Claimed +$xp XP reward!"))
                    }
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun observeChatMessages(tournamentId: String): Flow<List<LobbyChatMessage>> =
        socialRepo.observeChatMessages(tournamentId)

    fun sendChatMessage(tournamentId: String, text: String, isQuickCallout: Boolean = false) {
        val prof = profile.value
        val roleKey = effectiveRole.value.key
        val ign = prof?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Player"
        viewModelScope.launch {
            socialRepo.sendChatMessage(tournamentId, ign, roleKey, text, isQuickCallout)
                .onSuccess { emitSfx(if (isQuickCallout) SfxType.HITMARKER else SfxType.UI_TAP) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun staffPinChatMessage(tournamentId: String, msg: LobbyChatMessage, pinned: Boolean) {
        viewModelScope.launch {
            socialRepo.togglePinChatMessage(tournamentId, msg.id, pinned)
                .onSuccess { emitSfx(SfxType.HITMARKER) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun staffDeleteChatMessage(tournamentId: String, msg: LobbyChatMessage) {
        viewModelScope.launch {
            socialRepo.deleteChatMessage(tournamentId, msg.id)
                .onSuccess { showToast(bi(bn, "মেসেজ মুছে ফেলা হয়েছে।", "Message removed.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    // --- Admin & Match Host Operations (Unified Tiered Match Creator) ---
    fun observeBracketSlots(tournamentId: String): Flow<List<BracketSlot>> =
        socialRepo.observeBracketSlots(tournamentId)

    fun toggleBookmark(tournament: Tournament, bookmarked: Boolean, reminderEnabled: Boolean = true) {
        viewModelScope.launch {
            socialRepo.toggleBookmark(tournament, bookmarked, reminderEnabled)
                .onSuccess {
                    emitSfx(if (bookmarked) SfxType.HITMARKER else SfxType.UI_TAP)
                    showToast(
                        if (bookmarked) bi(bn, "ম্যাচ বুকমার্ক ও T-15m/T-5m রিমাইন্ডার চালু!", "Match bookmarked & T-15m/T-5m alerts set!")
                        else bi(bn, "বুকমার্ক ও রিমাইন্ডার সরানো হয়েছে।", "Bookmark & alerts removed.")
                    )
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun triggerRefreshPulse() {
        showToast(bi(bn, "লাইভ ডেটা আপডেট হয়েছে!", "Live data synced!"))
    }

    fun staffPostHostAnnouncement(tournament: Tournament, message: String, phaseLabel: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            socialRepo.postHostAnnouncement(tournament, message, phaseLabel)
                .onSuccess { showToast(bi(bn, "লাইভ রুম ঘোষণা প্রকাশিত!", "Live room announcement pinned!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun staffSetArchived(tournament: Tournament, archived: Boolean) {
        viewModelScope.launch {
            socialRepo.setTournamentArchived(tournament.id, archived)
                .onSuccess {
                    showToast(
                        if (archived) bi(bn, "ম্যাচ আর্কাইভে পাঠানো হয়েছে।", "Match moved to Archive.")
                        else bi(bn, "ম্যাচ আবার লাইভ তালিকায় ফিরিয়ে আনা হয়েছে।", "Match restored from Archive.")
                    )
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun staffSaveBracketSlot(
        tournamentId: String,
        slotId: String?,
        roundNumber: Long,
        roundLabel: String,
        slotIndex: Long,
        teamA: String,
        teamB: String,
        scoreA: Long,
        scoreB: Long,
        winner: String,
        status: String
    ) {
        viewModelScope.launch {
            socialRepo.saveBracketSlot(tournamentId, slotId, roundNumber, roundLabel, slotIndex, teamA, teamB, scoreA, scoreB, winner, status)
                .onSuccess { showToast(bi(bn, "ব্র্যাকেট স্লট সংরক্ষিত!", "Bracket slot saved!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun staffDeleteBracketSlot(tournamentId: String, slotId: String) {
        viewModelScope.launch {
            socialRepo.deleteBracketSlot(tournamentId, slotId)
                .onSuccess { showToast(bi(bn, "ব্র্যাকেট স্লট মুছে ফেলা হয়েছে।", "Bracket slot removed.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun createClanWar(guild: Guild, title: String, mode: String, mapName: String, stakePoints: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            socialRepo.createClanWar(guild, title, mode, mapName, stakePoints)
                .onSuccess {
                    triggerCelebration()
                    showToast(bi(bn, "ক্ল্যান ওয়ার চ্যালেঞ্জ পোস্ট হয়েছে!", "Clan War challenge posted!"))
                    onDone()
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun acceptClanWar(war: ClanWar, opponentGuild: Guild) {
        viewModelScope.launch {
            _isBusy.value = true
            socialRepo.acceptClanWar(war, opponentGuild)
                .onSuccess {
                    triggerCelebration()
                    showToast(bi(bn, "ক্ল্যান ওয়ার গ্রহণ করা হয়েছে!", "Clan War accepted!"))
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun cancelClanWar(war: ClanWar) {
        viewModelScope.launch {
            socialRepo.cancelClanWar(war)
                .onSuccess { showToast(bi(bn, "ক্ল্যান ওয়ার বাতিল হয়েছে।", "Clan War canceled.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun staffSetClanWarRoom(warId: String, roomId: String, roomPass: String) {
        viewModelScope.launch {
            socialRepo.staffSetClanWarRoom(warId, roomId, roomPass)
                .onSuccess { showToast(bi(bn, "ক্ল্যান ওয়ার রুম লাইভ!", "Clan War room released!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminCompleteClanWar(war: ClanWar, challengerWon: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            socialRepo.adminCompleteClanWar(war, challengerWon)
                .onSuccess {
                    triggerCelebration()
                    showToast(bi(bn, "ক্ল্যান ওয়ার সম্পন্ন ও র‍্যাংকিং আপডেট হয়েছে!", "Clan War completed & rankings updated!"))
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminReleaseRoom(tournament: Tournament, roomId: String, roomPass: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.releaseRoomCredentials(tournament.id, roomId, roomPass, tournament.matchCode)
            _isBusy.value = false
            res.onSuccess { showToast(bi(bn, "রুম আইডি প্রকাশ ও প্লেয়ারদের জানানো হয়েছে!", "Room ID released & players notified!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminNotifyNonJoined(tournament: Tournament) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.notifyNonJoinedPlayers(tournament)
            _isBusy.value = false
            res.onSuccess { count -> showToast(bi(bn, "$count জন বাকি প্লেয়ারকে অ্যালার্ট পাঠানো হয়েছে!", "Alerted $count non-joined players!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminCancelAndRefund(tournament: Tournament, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.cancelAndRefundTournament(tournament, reason)
            _isBusy.value = false
            res.onSuccess { n -> showToast(bi(bn, "ম্যাচ বাতিল ও $n জনকে রিফান্ড দেওয়া হয়েছে।", "Match canceled & refunded $n players.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminReviewTx(tx: WalletTransaction, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.approveOrRejectTransaction(tx, approve, reason)
            _isBusy.value = false
            res.onSuccess {
                showToast(
                    if (approve) bi(bn, "অনুমোদিত ও ব্যালেন্স যুক্ত হয়েছে!", "Approved & credited!")
                    else bi(bn, "বাতিল ও লগ করা হয়েছে।", "Rejected & logged.")
                )
            }.onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminPublishScore(tournament: Tournament, reg: Registration, rank: Long, kills: Long, placementPrize: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.publishScoreAndPay(tournament, reg, rank, kills, placementPrize)
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(bi(bn, "${reg.ign}-কে ৳${placementPrize + kills * tournament.perKill} পরিশোধ করা হয়েছে!", "Paid ${reg.ign} (৳${placementPrize + kills * tournament.perKill})!"))
            }.onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminBulkPublishScores(tournament: Tournament, entries: List<FZAdminRepository.BulkScoreInput>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.bulkPublishScoresAndPay(tournament, entries)
            _isBusy.value = false
            res.onSuccess {
                triggerCelebration()
                showToast(bi(bn, "${entries.size} জন প্লেয়ারের রেজাল্ট প্রকাশ ও পেআউট সম্পন্ন!", "Published & paid ${entries.size} player(s)!"))
            }.onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun buildResultsCsv(tournament: Tournament, regs: List<Registration>): String =
        adminRepo.buildResultsCsv(tournament, regs)

    fun adminDeleteTournament(tournament: Tournament) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteTournament(tournament)
                .onSuccess { showToast(bi(bn, "${tournament.matchCode} মুছে ফেলা হয়েছে।", "${tournament.matchCode} deleted.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminCreatePromo(code: String, bonusAmount: Long, maxUses: Long, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.createPromoCode(code, bonusAmount, maxUses, note)
                .onSuccess {
                    showToast(bi(bn, "প্রোমো কোড ${code.uppercase()} তৈরি হয়েছে!", "Promo code ${code.uppercase()} created!"))
                    onDone()
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminTogglePromo(promo: PromoCode, active: Boolean) {
        viewModelScope.launch {
            adminRepo.togglePromoCode(promo, active)
                .onSuccess { showToast(bi(bn, if (active) "কোড চালু হয়েছে" else "কোড বন্ধ হয়েছে", if (active) "Promo activated" else "Promo paused")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminDeletePromo(code: String) {
        viewModelScope.launch {
            adminRepo.deletePromoCode(code)
                .onSuccess { showToast(bi(bn, "প্রোমো কোড মুছে ফেলা হয়েছে।", "Promo code deleted.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminSaveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.updateAppSettings(newSettings)
            _isBusy.value = false
            res.onSuccess { showToast(bi(bn, "পেমেন্ট ও অ্যাপ সেটিংস লাইভ সেভ হয়েছে!", "Payment & app settings saved live!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminToggleBan(user: UserProfile, ban: Boolean, reason: String) {
        viewModelScope.launch {
            adminRepo.toggleUserBan(user, ban, reason)
                .onSuccess {
                    showToast(
                        if (ban) bi(bn, "${user.ign} ব্যান করা হয়েছে।", "${user.ign} banned.")
                        else bi(bn, "${user.ign} আনব্যান করা হয়েছে।", "${user.ign} unbanned.")
                    )
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminToggleHost(user: UserProfile, makeHost: Boolean) {
        viewModelScope.launch {
            adminRepo.assignMatchHost(user, makeHost)
                .onSuccess {
                    showToast(
                        if (makeHost) bi(bn, "${user.ign} এখন ম্যাচ হোস্ট।", "${user.ign} is now Match Host.")
                        else bi(bn, "হোস্ট দায়িত্ব বাতিল করা হয়েছে।", "Host role revoked.")
                    )
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminAdjustBalance(user: UserProfile, delta: Long, reason: String) {
        viewModelScope.launch {
            adminRepo.adjustUserBalance(user, delta, reason)
                .onSuccess { showToast(bi(bn, "${user.ign} এর ওয়ালেটে ৳$delta সমন্বয় হয়েছে।", "Adjusted ${user.ign} wallet by ৳$delta.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminReplyTicket(ticket: Ticket, reply: String) {
        viewModelScope.launch {
            adminRepo.replyTicket(ticket, reply)
                .onSuccess { showToast(bi(bn, "উত্তর পাঠানো হয়েছে!", "Reply sent!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminResolveDispute(dispute: Dispute, status: String, note: String) {
        viewModelScope.launch {
            adminRepo.resolveDispute(dispute, status, note)
                .onSuccess { showToast(bi(bn, "ডিসপিউট $status হিসেবে চিহ্নিত হয়েছে।", "Dispute marked $status.")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun adminBroadcast(title: String, body: String) {
        viewModelScope.launch {
            adminRepo.sendBroadcast(title, body)
                .onSuccess { showToast(bi(bn, "সব প্লেয়ারকে ব্রডকাস্ট পাঠানো হয়েছে!", "Broadcast sent to all players!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    // ---- Victory Claims, Challenges, Mode Templates, Draft Matches ----

    fun submitVictoryClaim(
        sourceType: String,
        sourceId: String,
        sourceTitle: String,
        category: String,
        ffUid: String,
        ign: String,
        claimedRank: Long,
        claimedKills: Long,
        screenshotData: String,
        onDone: () -> Unit = {}
    ) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.submitVictoryClaim(
                profile = prof,
                sourceType = sourceType,
                sourceId = sourceId,
                sourceTitle = sourceTitle,
                category = category,
                ffUid = ffUid,
                ign = ign,
                claimedRank = claimedRank,
                claimedKills = claimedKills,
                screenshotData = screenshotData
            ).onSuccess {
                _celebrationNonce.value++
                showToast(bi(bn, "ভিক্টরি ক্লেইম জমা হয়েছে! অ্যাডমিন যাচাই করে পেমেন্ট করবে।", "Victory claim submitted! Admin will verify and pay your wallet."))
                onDone()
            }.onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun createPlayerChallenge(
        mode: MatchCategory,
        mapName: String,
        title: String,
        entryStake: Long,
        rulesBn: String,
        rulesEn: String,
        onDone: () -> Unit = {}
    ) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.createPlayerChallenge(prof, mode, mapName, title, entryStake, rulesBn, rulesEn)
                .onSuccess {
                    _celebrationNonce.value++
                    showToast(bi(bn, "চ্যালেঞ্জ তৈরি হয়েছে! ৳$entryStake এসক্রোতে লক হয়েছে।", "Challenge posted! ৳$entryStake locked in escrow."))
                    onDone()
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun acceptChallenge(challenge: Challenge) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.acceptChallenge(prof, challenge)
                .onSuccess {
                    _celebrationNonce.value++
                    showToast(bi(bn, "চ্যালেঞ্জ গ্রহণ করা হয়েছে! শুভকামনা!", "Challenge accepted! Good luck!"))
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun cancelOpenChallenge(challenge: Challenge) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.cancelOpenChallenge(prof, challenge)
                .onSuccess { showToast(bi(bn, "চ্যালেঞ্জ বাতিল হয়েছে ও টাকা রিফান্ড হয়েছে!", "Challenge canceled and stake refunded!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminCreateAdminChallenge(
        mode: MatchCategory,
        mapName: String,
        title: String,
        prizePool: Long,
        entryStake: Long,
        rulesBn: String,
        rulesEn: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.createAdminChallenge(currentUserId, currentUserEmail, mode, mapName, title, prizePool, entryStake, rulesBn, rulesEn)
                .onSuccess {
                    showToast(bi(bn, "অ্যাডমিন চ্যালেঞ্জ প্রকাশিত হয়েছে!", "Admin Challenge published!"))
                    onDone()
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminSetChallengeRoom(challenge: Challenge, roomId: String, roomPass: String) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.updateChallengeRoom(currentUserId, currentUserEmail, challenge, roomId, roomPass)
                .onSuccess { showToast(bi(bn, "চ্যালেঞ্জ রুম আইডি/পাসওয়ার্ড আপডেট হয়েছে!", "Challenge room credentials sent!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminReviewVictoryClaim(
        claim: VictoryClaim,
        approve: Boolean,
        finalRank: Long,
        finalKills: Long,
        finalPrize: Long,
        adminNote: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.reviewVictoryClaim(currentUserId, currentUserEmail, claim, approve, finalRank, finalKills, finalPrize, adminNote)
                .onSuccess {
                    if (approve) {
                        _celebrationNonce.value++
                        showToast(bi(bn, "৳$finalPrize পেমেন্ট সম্পন্ন ও লিডারবোর্ড আপডেট হয়েছে!", "Paid ৳$finalPrize & auto-updated leaderboard!"))
                    } else {
                        showToast(bi(bn, "ভিক্টরি ক্লেইম বাতিল করা হয়েছে।", "Victory claim rejected."))
                    }
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminSaveModeTemplate(template: ModeTemplate) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.saveModeTemplate(currentUserId, currentUserEmail, template)
                .onSuccess { showToast(bi(bn, "${template.category} ডিফল্ট রুলস ও প্রাইজ সংরক্ষিত হয়েছে!", "Saved permanent defaults for ${template.category}!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminSaveTournamentWithTiers(
        existingId: String?,
        title: String,
        matchCode: String,
        category: MatchCategory,
        mapName: String,
        prizePool: Long,
        perKill: Long,
        entryFee: Long,
        minPlayers: Long,
        maxPlayers: Long,
        startInHours: Long,
        hp: Long,
        limitedAmmo: Boolean,
        characterSkill: Boolean,
        roomType: String,
        roomId: String,
        roomPass: String,
        prizeHoldersCount: Int,
        prizeTiers: List<PrizeTier>,
        rulesBn: String,
        rulesEn: String,
        paymentGuideBn: String,
        paymentGuideEn: String,
        claimGuideBn: String,
        claimGuideEn: String,
        isAdminChallenge: Boolean,
        saveAsDraft: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.saveTournamentWithTiers(
                adminUid = currentUserId,
                adminEmail = currentUserEmail,
                existingId = existingId,
                title = title,
                matchCode = matchCode,
                category = category,
                mapName = mapName,
                prizePool = prizePool,
                perKill = perKill,
                entryFee = entryFee,
                minPlayers = minPlayers,
                maxPlayers = maxPlayers,
                startInHours = startInHours,
                hp = hp,
                limitedAmmo = limitedAmmo,
                characterSkill = characterSkill,
                roomType = roomType,
                roomId = roomId,
                roomPass = roomPass,
                prizeHoldersCount = prizeHoldersCount,
                prizeTiers = prizeTiers,
                rulesBn = rulesBn,
                rulesEn = rulesEn,
                paymentGuideBn = paymentGuideBn,
                paymentGuideEn = paymentGuideEn,
                claimGuideBn = claimGuideBn,
                claimGuideEn = claimGuideEn,
                isAdminChallenge = isAdminChallenge,
                saveAsDraft = saveAsDraft
            ).onSuccess {
                showToast(
                    if (saveAsDraft) bi(bn, "ড্রাফট হিসেবে সংরক্ষিত হয়েছে!", "Saved as Draft match!")
                    else bi(bn, "ম্যাচ লাইভ প্রকাশিত হয়েছে ও প্লেয়ারদের নোটিফিকেশন পাঠানো হয়েছে!", "Match published live & players notified!")
                )
                onDone()
            }.onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adminPublishDraft(tournament: Tournament) {
        viewModelScope.launch {
            _isBusy.value = true
            claimsRepo.publishDraftTournament(currentUserId, currentUserEmail, tournament)
                .onSuccess { showToast(bi(bn, "ড্রাফট ম্যাচ এখন লাইভ!", "Draft match is now LIVE!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    // ---- Lucky Draw Arena ----
    fun claimLuckyMilestone500(onWon: (LuckyVoucher) -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            luckyRepo.claimMilestone500(prof)
                .onSuccess { voucher ->
                    triggerCelebration()
                    emitSfx(SfxType.COIN_CHIME)
                    showToast(bi(bn, "৳৫০০+ মাইলস্টোন আনলক! ফ্রি ম্যাচ পাস ${voucher.voucherCode} পেয়েছেন!", "৳500+ Milestone Unlocked! Got Free Match Pass ${voucher.voucherCode}!"))
                    onWon(voucher)
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun claimLuckySpin(tierIndex: Long, segment: LuckyWheelSegment, onWon: (LuckyVoucher) -> Unit = {}) {
        val prof = profile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            luckyRepo.claimSpinReward(prof, tierIndex, segment)
                .onSuccess { voucher ->
                    triggerCelebration()
                    emitSfx(SfxType.BOOYAH_FANFARE)
                    val title = if (bn) segment.titleBn else segment.titleEn
                    showToast(bi(bn, "লাকি স্পিন জিতেছেন: $title (${voucher.voucherCode})!", "Lucky Spin Won: $title (${voucher.voucherCode})!"))
                    onWon(voucher)
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    // ---- WhatsApp-Style E2EE Chat Hub & Official Support ----
    fun observeE2EMessages(chatId: String): Flow<List<ChatMessage>> =
        chatRepo.observeMessages(chatId).catch { emit(emptyList()) }

    fun resolveChatAesKey(thread: ChatThread): SecretKey? =
        chatRepo.resolveChatAesKey(thread, currentUserId, playerDirectory.value)

    fun decryptChatText(thread: ChatThread, msg: ChatMessage): String {
        val keys = chatRepo.resolveCandidateDecryptKeys(thread, currentUserId, playerDirectory.value)
        if (keys.isEmpty()) {
            return bi(bn, "এনক্রিপশন কী সিঙ্ক হচ্ছে...", "Syncing encryption keys...")
        }
        keys.forEach { key ->
            val decoded = FZE2ECryptoEngine.decryptText(key, msg.ciphertext, msg.iv)
            if (decoded != null) return decoded
        }
        return bi(bn, "ডিক্রিপ্ট করা যায়নি", "Encrypted message")
    }

    fun decryptChatMedia(thread: ChatThread, msg: ChatMessage): ByteArray? {
        if (msg.mediaCiphertext.isBlank()) return null
        val keys = chatRepo.resolveCandidateDecryptKeys(thread, currentUserId, playerDirectory.value)
        keys.forEach { key ->
            val decoded = FZE2ECryptoEngine.decryptMediaAttachment(key, msg.mediaCiphertext)
            if (decoded != null) return decoded
        }
        return null
    }

    fun openOrCreateDm(peer: PlayerDirectoryEntry, onOpened: (String) -> Unit) {
        val myIgn = profile.value?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Player"
        viewModelScope.launch {
            _isBusy.value = true
            chatRepo.openOrCreateDm(currentUserId, myIgn, peer)
                .onSuccess { id ->
                    emitSfx(SfxType.UI_TAP)
                    onOpened(id)
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun openOrCreateSupportChat(onOpened: (String) -> Unit) {
        val p = profile.value
        val myIgn = p?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Player"
        val myFfUid = p?.ffUid?.ifBlank { "10000" } ?: "10000"
        val roleKey = effectiveRole.value.key
        viewModelScope.launch {
            _isBusy.value = true
            _chatSendError.value = null
            chatRepo.openOrCreateSupportChat(currentUserId, myIgn, myFfUid, roleKey, playerDirectory.value)
                .onSuccess { id ->
                    emitSfx(SfxType.UI_TAP)
                    onOpened(id)
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun openPlayerSupportForStaff(thread: ChatThread, onOpened: (String) -> Unit) {
        val p = profile.value
        val myIgn = p?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Admin"
        val myFfUid = p?.ffUid?.ifBlank { "10000" } ?: "10000"
        val roleKey = effectiveRole.value.key
        viewModelScope.launch {
            _chatSendError.value = null
            runCatching { chatRepo.ensureIdentityBootstrapped(currentUserId, myIgn, myFfUid, roleKey) }
            onOpened(thread.id)
        }
    }

    fun createGroupChat(title: String, members: List<PlayerDirectoryEntry>, onCreated: (String) -> Unit) {
        val p = profile.value
        val myIgn = p?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Player"
        val myFfUid = p?.ffUid?.ifBlank { "10000" } ?: "10000"
        val roleKey = effectiveRole.value.key
        viewModelScope.launch {
            _isBusy.value = true
            chatRepo.createGroupChat(currentUserId, myIgn, myFfUid, roleKey, title, members)
                .onSuccess { id ->
                    _e2eeReady.value = true
                    emitSfx(SfxType.HITMARKER)
                    showToast(bi(bn, "E2EE গ্রুপ তৈরি হয়েছে!", "E2EE Group created!"))
                    onCreated(id)
                }
                .onFailure { showToast(friendlyError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun sendE2EMessage(
        thread: ChatThread,
        msgType: String,
        plainText: String,
        mediaBytes: ByteArray? = null,
        mediaDurationMs: Long = 0L,
        sharedTournamentId: String = "",
        replyToMsgId: String = "",
        replyPreview: String = "",
        onSent: () -> Unit = {}
    ) {
        val p = profile.value
        val myIgn = p?.ign?.ifBlank { currentUserEmail.substringBefore("@") } ?: "FZ Player"
        val myFfUid = p?.ffUid?.ifBlank { "10000" } ?: "10000"
        val roleKey = effectiveRole.value.key
        viewModelScope.launch {
            _isSendingChat.value = true
            _chatSendError.value = null
            chatRepo.sendEncryptedMessage(
                thread = thread,
                myUid = currentUserId,
                myIgn = myIgn,
                myFfUid = myFfUid,
                myRole = roleKey,
                directory = playerDirectory.value,
                msgType = msgType,
                plainText = plainText,
                mediaBytes = mediaBytes,
                mediaDurationMs = mediaDurationMs,
                sharedTournamentId = sharedTournamentId,
                replyToMsgId = replyToMsgId,
                replyPreview = replyPreview
            ).onSuccess {
                if (thread.type != "SUPPORT") _e2eeReady.value = true
                emitSfx(SfxType.UI_TAP)
                onSent()
            }.onFailure { err ->
                val msg = friendlyError(err)
                _chatSendError.value = msg
                showToast(msg, isError = true)
            }
            _isSendingChat.value = false
        }
    }

    fun deleteChatMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            chatRepo.deleteMessage(chatId, messageId)
                .onSuccess { showToast(bi(bn, "মেসেজ মুছে ফেলা হয়েছে", "Message deleted")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }

    fun toggleChatReaction(chatId: String, msg: ChatMessage, emoji: String) {
        viewModelScope.launch {
            chatRepo.toggleReaction(chatId, msg, currentUserId, emoji)
                .onSuccess { emitSfx(SfxType.HITMARKER) }
        }
    }

    fun markChatThreadRead(thread: ChatThread, messages: List<ChatMessage>) {
        viewModelScope.launch {
            chatRepo.markThreadRead(thread, messages, currentUserId)
        }
    }

    fun setChatDisappearingHours(chatId: String, hours: Long) {
        viewModelScope.launch {
            chatRepo.setDisappearingHours(chatId, hours)
                .onSuccess {
                    val label = when (hours) {
                        24L -> bi(bn, "২৪ ঘণ্টা ডিসঅ্যাপিয়ারিং চালু", "24h disappearing timer on")
                        168L -> bi(bn, "৭ দিন ডিসঅ্যাপিয়ারিং চালু", "7d disappearing timer on")
                        else -> bi(bn, "ডিসঅ্যাপিয়ারিং টাইমার বন্ধ", "Disappearing timer off")
                    }
                    showToast(label)
                }
        }
    }

    fun setChatTyping(thread: ChatThread, typing: Boolean) {
        viewModelScope.launch {
            chatRepo.setTyping(thread, currentUserId, typing)
        }
    }

    fun addMemberToChatGroup(thread: ChatThread, peer: PlayerDirectoryEntry) {
        viewModelScope.launch {
            chatRepo.addGroupMember(thread, currentUserId, peer)
                .onSuccess { showToast(bi(bn, "${peer.ign} গ্রুপে যুক্ত হয়েছে!", "${peer.ign} added to group!")) }
                .onFailure { showToast(friendlyError(it), isError = true) }
        }
    }
}

data class DailyAnalyticsPoint(
    val dayLabel: String,
    val revenue: Float,
    val payout: Float
)

fun computeLast7DaysAnalytics(transactions: List<WalletTransaction>): List<DailyAnalyticsPoint> {
    val cal = java.util.Calendar.getInstance()
    val dayFormat = java.text.SimpleDateFormat("E", java.util.Locale.US)
    val keyFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val keys = mutableListOf<Pair<String, String>>()
    for (offset in 6 downTo 0) {
        val c = cal.clone() as java.util.Calendar
        c.add(java.util.Calendar.DAY_OF_YEAR, -offset)
        keys.add(keyFormat.format(c.time) to dayFormat.format(c.time))
    }
    val revMap = mutableMapOf<String, Float>()
    val payMap = mutableMapOf<String, Float>()
    transactions.forEach { tx ->
        val ts = tx.createdAt?.toDate() ?: return@forEach
        val key = keyFormat.format(ts)
        when (tx.parsedType) {
            TxType.DEPOSIT -> if (tx.parsedStatus == TxStatus.APPROVED) revMap[key] = (revMap[key] ?: 0f) + tx.amount.toFloat()
            TxType.ENTRY_FEE -> if (tx.parsedStatus == TxStatus.COMPLETED) revMap[key] = (revMap[key] ?: 0f) + tx.amount.toFloat()
            TxType.WITHDRAWAL -> if (tx.parsedStatus == TxStatus.PAID) payMap[key] = (payMap[key] ?: 0f) + tx.amount.toFloat()
            TxType.WINNING -> if (tx.parsedStatus == TxStatus.COMPLETED) payMap[key] = (payMap[key] ?: 0f) + tx.amount.toFloat()
            else -> Unit
        }
    }
    return keys.map { (key, label) ->
        DailyAnalyticsPoint(label, revMap[key] ?: 0f, payMap[key] ?: 0f)
    }
}
