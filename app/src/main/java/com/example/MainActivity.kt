package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.BanglaStrings
import com.example.data.ConnectivityObserver
import com.example.data.EnglishStrings
import com.example.data.FZAdminRepository
import com.example.data.FZChallengeAndClaimsRepository
import com.example.data.FZChatRepository
import com.example.data.FZLuckyDrawRepository
import com.example.data.FZNotificationHelper
import com.example.data.FZRepository
import com.example.data.FZSocialAndArenaRepository
import com.example.data.FXAudioEngine
import com.example.data.LobbyChatMessage
import com.example.data.LocalAppStrings
import com.example.data.MatchReminderScheduler
import com.example.data.SfxMode
import com.example.data.UpdatePromptState
import com.example.data.UserRole
import com.example.data.buildMissionCatalog
import com.example.data.signOutFromApp
import com.example.data.signUpWithEmail
import com.example.ui.FZViewModel
import com.example.ui.MainTab
import com.example.ui.OverlayScreen
import com.example.ui.components.AppUpdateGate
import com.example.ui.components.CelebrationBurst
import com.example.ui.components.FZToastBanner
import com.example.ui.components.MatchScheduleDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoryMatchesScreen
import com.example.ui.screens.ChallengesArenaScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.DailyCheckInScreen
import com.example.ui.screens.GlobalSearchSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LuckyDrawScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MissionsAndRankScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.MySquadScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.PlayerBindingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferEarnScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SupportRulesScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WalletSubTab
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.FZEsportsTheme
import com.example.ui.theme.FZTheme
import com.example.ui.theme.MutedGray
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { AppPreferences(applicationContext) }
            val userPrefs by prefs.prefsFlow.collectAsStateWithLifecycle(initialValue = com.example.data.UserPrefs())
            val strings = if (userPrefs.isBangla) BanglaStrings else EnglishStrings
            val activeTheme = AppThemeId.from(userPrefs.themeId)

            FZEsportsTheme(isBangla = userPrefs.isBangla, themeId = activeTheme) {
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    FZEsportsRoot(
                        prefs = prefs,
                        liteMode = userPrefs.liteAnimations,
                        isBangla = userPrefs.isBangla,
                        soundEnabled = userPrefs.soundEnabled,
                        themeId = activeTheme,
                        failedLoginAttempts = userPrefs.failedLoginAttempts,
                        loginCooldownUntilMillis = userPrefs.loginCooldownUntilMillis
                    )
                }
            }
        }
    }
}

@Composable
private fun FZEsportsRoot(
    prefs: AppPreferences,
    liteMode: Boolean,
    isBangla: Boolean,
    soundEnabled: Boolean,
    themeId: AppThemeId,
    failedLoginAttempts: Int,
    loginCooldownUntilMillis: Long
) {
    val rootContext = LocalContext.current
    val rootScope = rememberCoroutineScope()
    val palette = FZTheme.palette
    val onToggleRootLang: (Boolean) -> Unit = { enabled ->
        rootScope.launch { prefs.setBangla(enabled) }
    }
    val onToggleRootTheme: (AppThemeId) -> Unit = { next ->
        rootScope.launch { prefs.setThemeId(next.key) }
    }
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSignUpProfileBusy by remember { mutableStateOf(false) }
    var authExternalError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Crossfade(targetState = showSplash, label = "splash_gate") { splash ->
        if (splash) {
            SplashScreen(
                liteMode = liteMode,
                soundEnabled = soundEnabled,
                onFinished = { showSplash = false }
            )
        } else {
            val user = currentUser
            when {
                isSignUpProfileBusy -> {
                    Box(modifier = Modifier.fillMaxSize().background(palette.obsidian), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.primary)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = LocalAppStrings.current.creatingAccountWallet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
                user == null -> {
                    AuthScreen(
                        liteMode = liteMode,
                        themeId = themeId,
                        failedLoginAttempts = failedLoginAttempts,
                        cooldownUntilMillis = loginCooldownUntilMillis,
                        externalError = authExternalError,
                        onClearExternalError = { authExternalError = null },
                        onToggleLanguage = onToggleRootLang,
                        onToggleTheme = onToggleRootTheme,
                        onRecordFailedLogin = {
                            rootScope.launch { prefs.recordFailedLoginAttempt() }
                        },
                        onResetLoginAttempts = {
                            rootScope.launch { prefs.resetLoginAttempts() }
                        },
                        onEmailSignUp = { ign, ffUid, phone, email, password, referral, deviceId ->
                            authExternalError = null
                            signUpWithEmail(
                                context = rootContext,
                                email = email,
                                password = password,
                                ign = ign,
                                ffUid = ffUid,
                                phone = phone,
                                referralCode = referral,
                                deviceId = deviceId,
                                scope = rootScope,
                                isBangla = isBangla,
                                onAuthStartingProfile = { isSignUpProfileBusy = true },
                                onAuthSuccess = {
                                    isSignUpProfileBusy = false
                                    rootScope.launch { prefs.resetLoginAttempts() }
                                    currentUser = Firebase.auth.currentUser
                                },
                                onAuthError = { msg ->
                                    isSignUpProfileBusy = false
                                    authExternalError = msg
                                }
                            )
                        },
                        onAuthSuccess = {
                            authExternalError = null
                            rootScope.launch { prefs.resetLoginAttempts() }
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
                else -> {
                    val uid = user.uid
                    val email = user.email.orEmpty()
                    key(uid) {
                        val vm: FZViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    FZViewModel(
                                        repo = FZRepository(db),
                                        adminRepo = FZAdminRepository(db),
                                        claimsRepo = FZChallengeAndClaimsRepository(db),
                                        socialRepo = FZSocialAndArenaRepository(db),
                                        chatRepo = FZChatRepository(db),
                                        luckyRepo = FZLuckyDrawRepository(db),
                                        connectivityObserver = ConnectivityObserver(app),
                                        prefs = prefs,
                                        currentUserId = uid,
                                        currentUserEmail = email
                                    )
                                }
                            }
                        )
                        AuthenticatedAppShell(
                            vm = vm,
                            onSignedOut = {
                                isSignUpProfileBusy = false
                                currentUser = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    vm: FZViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val profileLoadedOnce by vm.profileLoadedOnce.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val role by vm.effectiveRole.collectAsStateWithLifecycle()
    val tournaments by vm.tournaments.collectAsStateWithLifecycle()
    val myRegistrations by vm.myRegistrations.collectAsStateWithLifecycle()
    val myTransactions by vm.myTransactions.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val unreadCount by vm.unreadCount.collectAsStateWithLifecycle()
    val paymentProofs by vm.paymentProofs.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val challenges by vm.challenges.collectAsStateWithLifecycle()
    val myVictoryClaims by vm.myVictoryClaims.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val myGuilds by vm.myGuilds.collectAsStateWithLifecycle()
    val allGuilds by vm.allGuilds.collectAsStateWithLifecycle()
    val clanWars by vm.clanWars.collectAsStateWithLifecycle()
    val myBookmarks by vm.myBookmarks.collectAsStateWithLifecycle()
    val myReferrals by vm.myReferrals.collectAsStateWithLifecycle()
    val missionClaims by vm.missionClaims.collectAsStateWithLifecycle()
    val playerDirectory by vm.playerDirectory.collectAsStateWithLifecycle()
    val chatThreads by vm.chatThreads.collectAsStateWithLifecycle()
    val supportThreads by vm.supportThreads.collectAsStateWithLifecycle()
    val totalChatUnread by vm.totalChatUnread.collectAsStateWithLifecycle()
    val luckyVouchers by vm.luckyVouchers.collectAsStateWithLifecycle()
    val luckyDraws by vm.luckyDraws.collectAsStateWithLifecycle()
    val e2eeReady by vm.e2eeReady.collectAsStateWithLifecycle()
    val isSendingChat by vm.isSendingChat.collectAsStateWithLifecycle()
    val chatSendError by vm.chatSendError.collectAsStateWithLifecycle()
    val availableVouchersCount = remember(luckyVouchers) { luckyVouchers.count { it.status == "AVAILABLE" } }
    val sfxEvent by vm.sfxEvent.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }
    val onPullRefresh: () -> Unit = {
        scope.launch {
            isRefreshing = true
            vm.triggerRefreshPulse()
            kotlinx.coroutines.delay(450L)
            isRefreshing = false
        }
    }
    val myTickets by vm.myTickets.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val celebrationNonce by vm.celebrationNonce.collectAsStateWithLifecycle()
    val roomVaultState by vm.roomVault.collectAsStateWithLifecycle()
    val updatePromptState by vm.updatePromptState.collectAsStateWithLifecycle()
    val apkDownloadState by vm.apkDownloadState.collectAsStateWithLifecycle()
    val isCheckingUpdate by vm.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateCheckMessage by vm.updateCheckMessage.collectAsStateWithLifecycle()
    val bookmarkedIds = remember(myBookmarks) { myBookmarks.map { it.tournamentId }.toSet() }
    val joinedMatchIds = remember(myRegistrations) {
        myRegistrations.filter { it.status in listOf("JOINED", "CHECKED_IN", "WAITLIST") }.map { it.tournamentId }.toSet()
    }
    val missionsClaimableCount = remember(profile, myRegistrations, myBookmarks, myReferrals, missionClaims) {
        val claimedKeys = missionClaims.map { "${it.missionId}_${it.periodKey}" }.toSet()
        buildMissionCatalog(
            profile = profile,
            registrationsCount = myRegistrations.size,
            bookmarksCount = myBookmarks.size,
            referralsCount = myReferrals.size,
            claimedKeys = claimedKeys
        ).count { it.completed && !it.claimed }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully; notifications remain visible inside the app */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !FZNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(userPrefs.sfxMode) {
        FXAudioEngine.setMode(SfxMode.from(userPrefs.sfxMode))
    }

    LaunchedEffect(sfxEvent) {
        sfxEvent?.let { (_, type) ->
            FXAudioEngine.play(context, type)
        }
    }

    LaunchedEffect(notifications, userPrefs.notificationsEnabled) {
        if (userPrefs.notificationsEnabled && notifications.isNotEmpty()) {
            FZNotificationHelper.dispatchUnseenNotifications(
                context = context,
                items = notifications,
                notificationsEnabled = userPrefs.notificationsEnabled
            )
        }
    }

    LaunchedEffect(tournaments, myRegistrations, myBookmarks, userPrefs.notificationsEnabled, userPrefs.isBangla) {
        val joinedIds = myRegistrations
            .filter { it.status in listOf("JOINED", "CHECKED_IN", "WAITLIST") }
            .map { it.tournamentId }
            .toSet()
        MatchReminderScheduler.syncReminders(
            context = context,
            tournaments = tournaments,
            joinedIds = joinedIds,
            bookmarkedIds = bookmarkedIds,
            isBangla = userPrefs.isBangla,
            notificationsEnabled = userPrefs.notificationsEnabled
        )
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var walletInitialTab by remember { mutableStateOf(WalletSubTab.ADD_MONEY) }
    var overlay by remember { mutableStateOf<OverlayScreen>(OverlayScreen.None) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }

    val isStaff = role == UserRole.SUPER_ADMIN || role == UserRole.MATCH_HOST

    val palette = FZTheme.palette
    Box(modifier = Modifier.fillMaxSize().background(palette.obsidian)) {
        when {
            !profileLoadedOnce -> {
                CircularProgressIndicator(
                    color = palette.primary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            overlay != OverlayScreen.AdminDashboard && (profile == null || profile?.profileComplete != true) -> {
                PlayerBindingScreen(
                    email = vm.currentUserEmail,
                    isBusy = isBusy,
                    isStaff = isStaff,
                    onOpenAdmin = { overlay = OverlayScreen.AdminDashboard },
                    onSwitchAccount = { signOutFromApp(credentialManager, scope, onSignedOut) },
                    onToggleLanguage = vm::setBangla,
                    onSubmit = { ign, ffUid, phone, ref, devId ->
                        vm.savePlayerBinding(ign, ffUid, phone, ref, devId)
                    }
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    OfflineStatusBanner(isOnline = isOnline)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (overlay != OverlayScreen.None) {
                        when (val ov = overlay) {
                            is OverlayScreen.Category -> CategoryMatchesScreen(
                                category = ov.category,
                                tournaments = tournaments,
                                registrations = myRegistrations,
                                liteMode = userPrefs.liteAnimations,
                                bookmarkedIds = bookmarkedIds,
                                onToggleBookmark = vm::toggleBookmark,
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None },
                                onOpenMatch = { id ->
                                    vm.clearRoomVault()
                                    overlay = OverlayScreen.MatchDetail(id)
                                }
                            )
                            is OverlayScreen.MatchDetail -> {
                                val t = tournaments.firstOrNull { it.id == ov.tournamentId }
                                if (t != null) {
                                    val reg = myRegistrations.firstOrNull { it.tournamentId == t.id }
                                    val canChat = isStaff || (reg != null && reg.status in listOf("JOINED", "CHECKED_IN", "COMPLETED", "WAITLIST"))
                                    val standingsFlow = remember(t.id) { vm.observeStandings(t.id) }
                                    val standings by standingsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                                    val bracketFlow = remember(t.id) { vm.observeBracketSlots(t.id) }
                                    val bracketSlots by bracketFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                                    val chatMessages: List<LobbyChatMessage> by if (canChat) {
                                        val chatFlow = remember(t.id, canChat) { vm.observeChatMessages(t.id) }
                                        chatFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                                    } else {
                                        remember { mutableStateOf(emptyList<LobbyChatMessage>()) }
                                    }
                                    MatchDetailScreen(
                                        tournament = t,
                                        registration = reg,
                                        profile = profile,
                                        wallet = wallet,
                                        standings = standings,
                                        myVictoryClaims = myVictoryClaims,
                                        luckyVouchers = luckyVouchers,
                                        guilds = myGuilds,
                                        roomVaultState = roomVaultState,
                                        isBusy = isBusy,
                                        onBack = { vm.clearRoomVault(); overlay = OverlayScreen.None },
                                        onJoin = { mates, voucher -> vm.joinTournament(t, mates, voucher) },
                                        onOpenWalletAdd = {
                                            vm.clearRoomVault()
                                            overlay = OverlayScreen.None
                                            walletInitialTab = WalletSubTab.ADD_MONEY
                                            currentTab = MainTab.WALLET
                                        },
                                        onCheckIn = { vm.checkIn(t.id) },
                                        onLoadRoomVault = { vm.loadRoomVault(t.id) },
                                        onSubmitDispute = { r, ss -> vm.submitDispute(t.id, r, ss) },
                                        onSubmitKillProof = { kills, note, ss -> vm.submitKillProof(t.id, kills, note, ss) },
                                        onSubmitVictoryClaim = { uid, ign, rank, kills, ss, done ->
                                            vm.submitVictoryClaim(
                                                sourceType = "TOURNAMENT",
                                                sourceId = t.id,
                                                sourceTitle = "${t.title} (#${t.matchCode})",
                                                category = t.category,
                                                ffUid = uid,
                                                ign = ign,
                                                claimedRank = rank,
                                                claimedKills = kills,
                                                screenshotData = ss,
                                                onDone = done
                                            )
                                        },
                                        isBookmarked = t.id in bookmarkedIds,
                                        onToggleBookmark = { vm.toggleBookmark(t, t.id !in bookmarkedIds) },
                                        bracketSlots = bracketSlots,
                                        isStaff = isStaff,
                                        onPostHostAnnouncement = { msg -> vm.staffPostHostAnnouncement(t, msg) },
                                        onSetArchived = { arch -> vm.staffSetArchived(t, arch) },
                                        onSaveBracketSlot = { slot ->
                                            vm.staffSaveBracketSlot(
                                                tournamentId = t.id,
                                                slotId = slot.id.ifBlank { null },
                                                roundNumber = slot.roundNumber,
                                                roundLabel = slot.roundLabel,
                                                slotIndex = slot.slotIndex,
                                                teamA = slot.teamA,
                                                teamB = slot.teamB,
                                                scoreA = slot.scoreA,
                                                scoreB = slot.scoreB,
                                                winner = slot.winner,
                                                status = slot.status
                                            )
                                        },
                                        onDeleteBracketSlot = { slotId -> vm.staffDeleteBracketSlot(t.id, slotId) },
                                        chatMessages = chatMessages,
                                        currentUserId = vm.currentUserId,
                                        onSendChat = { text, isQuick -> vm.sendChatMessage(t.id, text, isQuick) },
                                        onPinChat = { msg, pinned -> vm.staffPinChatMessage(t.id, msg, pinned) },
                                        onDeleteChat = { msg -> vm.staffDeleteChatMessage(t.id, msg) },
                                        onShowToast = { vm.showToast(it) },
                                        onToggleLanguage = vm::setBangla
                                    )
                                } else {
                                    overlay = OverlayScreen.None
                                }
                            }
                            OverlayScreen.Challenges -> ChallengesArenaScreen(
                                currentUserId = vm.currentUserId,
                                isStaff = isStaff,
                                profile = profile,
                                wallet = wallet,
                                settings = settings,
                                challenges = challenges,
                                myVictoryClaims = myVictoryClaims,
                                isBusy = isBusy,
                                onCreatePlayerChallenge = { mode, map, title, stake, rBn, rEn, done ->
                                    vm.createPlayerChallenge(mode, map, title, stake, rBn, rEn, done)
                                },
                                onAcceptChallenge = vm::acceptChallenge,
                                onCancelChallenge = vm::cancelOpenChallenge,
                                onSubmitVictoryClaim = { srcType, srcId, srcTitle, cat, uid, ign, rank, kills, ss, done ->
                                    vm.submitVictoryClaim(srcType, srcId, srcTitle, cat, uid, ign, rank, kills, ss, done)
                                },
                                onOpenWalletAdd = {
                                    overlay = OverlayScreen.None
                                    walletInitialTab = WalletSubTab.ADD_MONEY
                                    currentTab = MainTab.WALLET
                                },
                                onShowToast = { vm.showToast(it) },
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            OverlayScreen.AdminDashboard -> {
                                val allUsers by vm.allUsers.collectAsStateWithLifecycle()
                                val allTx by vm.allTransactions.collectAsStateWithLifecycle()
                                val allRegs by vm.allRegistrations.collectAsStateWithLifecycle()
                                val allDisputes by vm.allDisputes.collectAsStateWithLifecycle()
                                val allTickets by vm.allTickets.collectAsStateWithLifecycle()
                                val logs by vm.auditLogs.collectAsStateWithLifecycle()
                                val promoCodes by vm.promoCodes.collectAsStateWithLifecycle()
                                val allTournamentsStaff by vm.allTournamentsForStaff.collectAsStateWithLifecycle()
                                val allVictoryClaims by vm.allVictoryClaims.collectAsStateWithLifecycle()
                                val modeTemplates by vm.modeTemplates.collectAsStateWithLifecycle()
                                val platformRevenue by vm.platformRevenue.collectAsStateWithLifecycle()
                                AdminDashboardScreen(
                                    role = role,
                                    currentUserId = vm.currentUserId,
                                    tournaments = allTournamentsStaff.ifEmpty { tournaments },
                                    users = allUsers,
                                    transactions = allTx,
                                    registrations = allRegs,
                                    disputes = allDisputes,
                                    tickets = allTickets,
                                    auditLogs = logs,
                                    promoCodes = promoCodes,
                                    victoryClaims = allVictoryClaims,
                                    challenges = challenges,
                                    clanWars = clanWars,
                                    platformRevenue = platformRevenue,
                                    modeTemplates = modeTemplates,
                                    supportThreads = supportThreads,
                                    playerDirectory = playerDirectory,
                                    settings = settings,
                                    e2eeReady = e2eeReady,
                                    isSendingChat = isSendingChat,
                                    chatSendError = chatSendError,
                                    onClearChatSendError = vm::clearChatSendError,
                                    observeChatMessages = vm::observeE2EMessages,
                                    decryptChatText = vm::decryptChatText,
                                    decryptChatMedia = vm::decryptChatMedia,
                                    onOpenSupportThreadForStaff = vm::openPlayerSupportForStaff,
                                    onSendSupportMessage = { thread, type, text, bytes, dur, tourId, replyId, replyPrev, done ->
                                        vm.sendE2EMessage(thread, type, text, bytes, dur, tourId, replyId, replyPrev, done)
                                    },
                                    onDeleteSupportMessage = { chatId, msg -> vm.deleteChatMessage(chatId, msg.id) },
                                    onToggleSupportReaction = vm::toggleChatReaction,
                                    onMarkSupportRead = vm::markChatThreadRead,
                                    onSetSupportDisappearing = vm::setChatDisappearingHours,
                                    onSetSupportTyping = vm::setChatTyping,
                                    onOpenMatch = { id -> vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(id) },
                                    onSaveTournamentWithTiers = { exId, title, code, cat, map, prize, kill, fee, minP, maxP, hrs, hp, lim, skill, rType, rId, rPass, holders, tiers, rBn, rEn, pBn, pEn, cBn, cEn, isAdminCh, isDraft ->
                                        vm.adminSaveTournamentWithTiers(exId, title, code, cat, map, prize, kill, fee, minP, maxP, hrs, hp, lim, skill, rType, rId, rPass, holders, tiers, rBn, rEn, pBn, pEn, cBn, cEn, isAdminCh, isDraft)
                                    },
                                    onPublishDraft = vm::adminPublishDraft,
                                    onSetArchived = vm::staffSetArchived,
                                    onDeleteTournament = vm::adminDeleteTournament,
                                    onReleaseRoom = vm::adminReleaseRoom,
                                    onNotifyNonJoined = vm::adminNotifyNonJoined,
                                    onCancelRefund = vm::adminCancelAndRefund,
                                    onBulkPublishScores = vm::adminBulkPublishScores,
                                    onBuildCsv = vm::buildResultsCsv,
                                    onReviewTx = vm::adminReviewTx,
                                    onReviewVictoryClaim = vm::adminReviewVictoryClaim,
                                    onCreateAdminChallenge = { mode, map, title, prize, stake, rBn, rEn ->
                                        vm.adminCreateAdminChallenge(mode, map, title, prize, stake, rBn, rEn)
                                    },
                                    onSetChallengeRoom = vm::adminSetChallengeRoom,
                                    onSetClanWarRoom = { war, rId, rPass -> vm.staffSetClanWarRoom(war.id, rId, rPass) },
                                    onCompleteClanWar = vm::adminCompleteClanWar,
                                    onSaveModeTemplate = vm::adminSaveModeTemplate,
                                    onCreatePromo = { code, bonus, maxUses, note -> vm.adminCreatePromo(code, bonus, maxUses, note) },
                                    onTogglePromo = vm::adminTogglePromo,
                                    onDeletePromo = vm::adminDeletePromo,
                                    onSaveSettings = vm::adminSaveSettings,
                                    onTestUpdateFeed = vm::testUpdateFeed,
                                    onToggleBan = vm::adminToggleBan,
                                    onToggleHost = vm::adminToggleHost,
                                    onAdjustBalance = vm::adminAdjustBalance,
                                    onReplyTicket = vm::adminReplyTicket,
                                    onResolveDispute = vm::adminResolveDispute,
                                    onBroadcast = vm::adminBroadcast,
                                    onToastMessage = { msg -> vm.showToast(msg) },
                                    onToggleLanguage = vm::setBangla,
                                    onBack = { overlay = OverlayScreen.None }
                                )
                            }
                            OverlayScreen.Leaderboard -> LeaderboardScreen(
                                entries = leaderboard,
                                guilds = allGuilds,
                                seasonMode = false,
                                isRefreshing = isRefreshing,
                                onRefresh = onPullRefresh,
                                onToggleLanguage = vm::setBangla
                            ) { overlay = OverlayScreen.None }
                            OverlayScreen.SeasonPass -> LeaderboardScreen(
                                entries = leaderboard,
                                guilds = allGuilds,
                                seasonMode = true,
                                isRefreshing = isRefreshing,
                                onRefresh = onPullRefresh,
                                onToggleLanguage = vm::setBangla
                            ) { overlay = OverlayScreen.None }
                            OverlayScreen.MySquad -> MySquadScreen(
                                guilds = myGuilds,
                                allGuilds = allGuilds,
                                clanWars = clanWars,
                                currentUserId = vm.currentUserId,
                                isBusy = isBusy,
                                onSaveGuild = { n, t, m, id, code, uids -> vm.saveGuild(n, t, m, id, code, uids) },
                                onJoinByCode = { code -> vm.joinGuildByCode(code) },
                                onCreateClanWar = { guild, title, mode, mapName, stakePoints ->
                                    vm.createClanWar(guild, title, mode, mapName, stakePoints)
                                },
                                onAcceptClanWar = vm::acceptClanWar,
                                onCancelClanWar = vm::cancelClanWar,
                                onShowToast = { msg -> vm.showToast(msg) },
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            OverlayScreen.DailyCheckIn -> DailyCheckInScreen(profile, isBusy, { vm.claimDailyCheckIn() }, onToggleLanguage = vm::setBangla) { overlay = OverlayScreen.None }
                            OverlayScreen.MissionsAndRank -> MissionsAndRankScreen(
                                profile = profile,
                                registrationsCount = myRegistrations.size,
                                bookmarksCount = myBookmarks.size,
                                referralsCount = myReferrals.size,
                                claims = missionClaims,
                                isBusy = isBusy,
                                onClaimMission = vm::claimMissionXp,
                                onOpenDailyCheckIn = { overlay = OverlayScreen.DailyCheckIn },
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            OverlayScreen.ReferEarn -> ReferEarnScreen(profile, settings, myReferrals, { vm.showToast(it) }, onToggleLanguage = vm::setBangla) { overlay = OverlayScreen.None }
                            OverlayScreen.SupportRules -> SupportRulesScreen(myTickets, settings, isBusy, { s, m -> vm.submitTicket(s, m) }, onToggleLanguage = vm::setBangla) { overlay = OverlayScreen.None }
                            OverlayScreen.Settings -> SettingsScreen(
                                prefs = userPrefs,
                                profile = profile,
                                isBusy = isBusy,
                                onSaveProfile = { ign, ffUid, phone, bkash, nagad ->
                                    vm.updatePlayerSettings(ign, ffUid, phone, bkash, nagad)
                                },
                                onShowToast = { msg -> vm.showToast(msg, isError = true) },
                                onSetBangla = vm::setBangla,
                                onSetLiteAnim = vm::setLiteAnimations,
                                onSetSound = vm::setSoundEnabled,
                                onSetSfxMode = vm::setSfxMode,
                                onSetThemeId = vm::setThemeId,
                                onSetNotif = vm::setNotificationsEnabled,
                                onSetAutoUpdateCheck = vm::setAutoUpdateCheck,
                                onCheckForUpdates = { vm.checkForUpdates(manual = true) },
                                isCheckingUpdate = isCheckingUpdate,
                                updateCheckMessage = updateCheckMessage,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            OverlayScreen.LuckyDraw -> LuckyDrawScreen(
                                profile = profile,
                                vouchers = luckyVouchers,
                                draws = luckyDraws,
                                isBusy = isBusy,
                                liteMode = userPrefs.liteAnimations,
                                onClaimMilestone500 = { onWon -> vm.claimLuckyMilestone500(onWon) },
                                onClaimSpin = { tierIdx, seg, onWon -> vm.claimLuckySpin(tierIdx, seg, onWon) },
                                onOpenMatches = {
                                    overlay = OverlayScreen.None
                                    currentTab = MainTab.HOME
                                },
                                onShowToast = vm::showToast,
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            is OverlayScreen.ChatHub -> ChatHubScreen(
                                currentUserId = vm.currentUserId,
                                e2eeReady = e2eeReady,
                                threads = chatThreads,
                                directory = playerDirectory,
                                tournaments = tournaments,
                                initialThreadId = ov.initialThreadId,
                                isBusy = isBusy,
                                isSending = isSendingChat,
                                sendError = chatSendError,
                                onClearSendError = vm::clearChatSendError,
                                observeMessages = vm::observeE2EMessages,
                                decryptText = vm::decryptChatText,
                                decryptMedia = vm::decryptChatMedia,
                                onOpenDm = vm::openOrCreateDm,
                                onOpenSupport = vm::openOrCreateSupportChat,
                                onCreateGroup = vm::createGroupChat,
                                onSendMessage = { thread, type, text, bytes, dur, tourId, replyId, replyPrev, done ->
                                    vm.sendE2EMessage(thread, type, text, bytes, dur, tourId, replyId, replyPrev, done)
                                },
                                onDeleteMessage = { chatId, msg -> vm.deleteChatMessage(chatId, msg.id) },
                                onToggleReaction = vm::toggleChatReaction,
                                onMarkRead = vm::markChatThreadRead,
                                onSetDisappearingHours = vm::setChatDisappearingHours,
                                onSetTyping = vm::setChatTyping,
                                onAddGroupMember = vm::addMemberToChatGroup,
                                onOpenMatch = { id -> vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(id) },
                                onShowToast = vm::showToast,
                                onToggleLanguage = vm::setBangla,
                                onBack = { overlay = OverlayScreen.None }
                            )
                            OverlayScreen.None -> Unit
                        }
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab"
                        ) { tab ->
                            when (tab) {
                                MainTab.HOME -> HomeScreen(
                                    profile = profile,
                                    wallet = wallet,
                                    tournaments = tournaments,
                                    paymentProofs = paymentProofs,
                                    challenges = challenges,
                                    leaderboard = leaderboard,
                                    settings = settings,
                                    unreadCount = unreadCount,
                                    liteMode = userPrefs.liteAnimations,
                                    onOpenSearch = { showSearch = true },
                                    onOpenNotifications = { showNotifications = true },
                                    onOpenWalletAdd = {
                                        walletInitialTab = WalletSubTab.ADD_MONEY
                                        currentTab = MainTab.WALLET
                                    },
                                    onOpenCategory = { overlay = OverlayScreen.Category(it) },
                                    onOpenMatch = { vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(it) },
                                    onOpenRefer = { overlay = OverlayScreen.ReferEarn },
                                    onOpenChallenges = { overlay = OverlayScreen.Challenges },
                                    onOpenLeaderboard = { overlay = OverlayScreen.Leaderboard },
                                    onOpenMissions = { overlay = OverlayScreen.MissionsAndRank },
                                    onOpenSquad = { overlay = OverlayScreen.MySquad },
                                    onOpenLuckyDraw = { overlay = OverlayScreen.LuckyDraw },
                                    onOpenChatHub = { overlay = OverlayScreen.ChatHub() },
                                    luckySpendBdt = profile?.luckySpendBdt ?: 0L,
                                    luckyVouchersCount = availableVouchersCount,
                                    chatUnreadCount = totalChatUnread,
                                    missionsClaimableCount = missionsClaimableCount,
                                    joinedMatchIds = joinedMatchIds,
                                    bookmarkedIds = bookmarkedIds,
                                    onToggleBookmark = vm::toggleBookmark,
                                    onOpenSchedule = { showSchedule = true },
                                    isRefreshing = isRefreshing,
                                    onRefresh = onPullRefresh,
                                    onToggleLanguage = vm::setBangla
                                )
                                MainTab.MATCHES -> MyMatchesScreen(
                                    registrations = myRegistrations,
                                    tournaments = tournaments,
                                    onOpenMatch = { vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(it) },
                                    onRematchCategory = { overlay = OverlayScreen.Category(it) },
                                    isRefreshing = isRefreshing,
                                    onRefresh = onPullRefresh,
                                    onToggleLanguage = vm::setBangla
                                )
                                MainTab.WALLET -> WalletScreen(
                                    profile = profile,
                                    wallet = wallet,
                                    settings = settings,
                                    transactions = myTransactions,
                                    paymentProofs = paymentProofs,
                                    luckyVouchers = luckyVouchers,
                                    isBusy = isBusy,
                                    initialTab = walletInitialTab,
                                    onSubmitDeposit = { m, amt, snd, trx, ss, onDone -> vm.submitDeposit(m, amt, snd, trx, ss, onDone) },
                                    onRequestWithdraw = { m, amt, num -> vm.requestWithdrawal(m, amt, num) },
                                    onCancelWithdraw = vm::cancelWithdrawal,
                                    onRedeemDiamonds = { p, uid -> vm.redeemDiamonds(p, uid) },
                                    onRedeemPromo = { code -> vm.redeemPromoCode(code) },
                                    onOpenLuckyDraw = { overlay = OverlayScreen.LuckyDraw },
                                    onShowToast = vm::showToast,
                                    onToggleLanguage = vm::setBangla
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    role = role,
                                    missionsClaimableCount = missionsClaimableCount,
                                    chatUnreadCount = totalChatUnread,
                                    availableVouchersCount = availableVouchersCount,
                                    luckySpendBdt = profile?.luckySpendBdt ?: 0L,
                                    onNavigateOverlay = { overlay = it },
                                    onLogout = {
                                        signOutFromApp(credentialManager, scope, onSignedOut)
                                    },
                                    onShowToast = { vm.showToast(it) },
                                    onToggleLanguage = vm::setBangla
                                )
                            }
                        }

                        // Floating Bottom Nav with sliding orange pill indicator
                        FloatingBottomNav(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                    }
                }
            }
        }

        // Celebration Burst overlay
        CelebrationBurst(
            nonce = celebrationNonce,
            liteMode = userPrefs.liteAnimations,
            modifier = Modifier.fillMaxSize()
        )

        // Live App Update Gate (optional popup or mandatory blocking screen)
        if (updatePromptState !is UpdatePromptState.None) {
            AppUpdateGate(
                state = updatePromptState,
                downloadState = apkDownloadState,
                onStartDownload = { url, sha, fileName ->
                    vm.startUpdateDownload(context, url, sha, fileName)
                },
                onInstallApk = { vm.installDownloadedApk(context) },
                onDismissOptional = vm::dismissOptionalUpdate,
                onError = { msg -> vm.showToast(msg, isError = true) }
            )
        }

        // Toast Banner
        FZToastBanner(
            toast = toast,
            onDismiss = vm::clearToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 8.dp)
        )
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = vm::markNotificationRead,
            onOpenTournament = { vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(it) },
            onDismiss = { showNotifications = false }
        )
    }
    if (showSearch) {
        GlobalSearchSheet(
            tournaments = tournaments,
            onSelectMatch = { vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(it) },
            onDismiss = { showSearch = false }
        )
    }
    if (showSchedule) {
        MatchScheduleDialog(
            tournaments = tournaments,
            bookmarkedIds = bookmarkedIds,
            onToggleBookmark = vm::toggleBookmark,
            onOpenMatch = { vm.clearRoomVault(); overlay = OverlayScreen.MatchDetail(it) },
            onDismiss = { showSchedule = false }
        )
    }
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

@Composable
private fun FloatingBottomNav(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val palette = FZTheme.palette
    val items = listOf(
        NavItem(MainTab.HOME, s.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        NavItem(MainTab.MATCHES, s.navMatches, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
        NavItem(MainTab.WALLET, s.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        NavItem(MainTab.PROFILE, s.navProfile, Icons.Rounded.Person, Icons.Outlined.Person),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentTab == item.tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) palette.primary.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { onSelectTab(item.tab) }
                            .testTag("bottom_nav_${item.tab.name}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                            contentDescription = item.label,
                            tint = if (selected) palette.primary else palette.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) CreamWhite else palette.textMuted,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
