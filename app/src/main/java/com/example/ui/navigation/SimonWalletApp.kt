package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.repository.SimonWalletRepository
import com.example.localization.AppStrings
import com.example.localization.LanguagePreferences
import com.example.localization.stringsFor
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AccountDeletionScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralsScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TermsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WatchVideosScreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val REWARDS = "rewards"
    const val PROFILE = "profile"
    const val WATCH_VIDEOS = "watch_videos"
    const val WALLET = "wallet"
    const val REFERRALS = "referrals"
    const val ADMIN = "admin"
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val ACCOUNT_DELETION = "account_deletion"
}

@Composable
fun SimonWalletApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context.applicationContext) {
        LanguagePreferences(context.applicationContext)
    }
    val languageCode by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = "ar")
    val strings = remember(languageCode) { stringsFor(languageCode) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingReferralCode by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                strings = strings,
                onToggleLanguage = { newLang ->
                    scope.launch { languagePrefs.setLanguage(newLang) }
                },
                onAuthSuccess = { refCode ->
                    pendingReferralCode = refCode
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(user.uid) {
                AuthenticatedAppShell(
                    currentUserId = user.uid,
                    strings = strings,
                    pendingReferralCode = pendingReferralCode,
                    onClearPendingReferral = { pendingReferralCode = null },
                    onChangeLocalLanguage = { newLang ->
                        scope.launch { languagePrefs.setLanguage(newLang) }
                    },
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    strings: AppStrings,
    pendingReferralCode: String?,
    onClearPendingReferral: () -> Unit,
    onChangeLocalLanguage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = SimonWalletRepository(db),
                    currentUserId = currentUserId,
                    initialLanguage = strings.langCode,
                    pendingReferralCode = pendingReferralCode
                )
            }
        }
    )

    LaunchedEffect(currentUserId) {
        onClearPendingReferral()
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.actionMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val balanceState by viewModel.pointsBalance.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactions.collectAsStateWithLifecycle()
    val adsState by viewModel.activeAds.collectAsStateWithLifecycle()
    val adClaimsState by viewModel.userAdClaims.collectAsStateWithLifecycle()
    val tasksState by viewModel.activeTasks.collectAsStateWithLifecycle()
    val taskClaimsState by viewModel.userTaskClaims.collectAsStateWithLifecycle()
    val rewardsState by viewModel.activeRewards.collectAsStateWithLifecycle()
    val redemptionsState by viewModel.userRedemptions.collectAsStateWithLifecycle()
    val referralsState by viewModel.userReferrals.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val bottomRoutes = setOf(Routes.HOME, Routes.TASKS, Routes.REWARDS, Routes.PROFILE)
    val showBottomBar = currentDestination?.route in bottomRoutes

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = PureWhite,
                    tonalElevation = 4.dp
                ) {
                    val items = listOf(
                        Triple(Routes.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
                        Triple(Routes.TASKS, strings.navTasks, Icons.Filled.TaskAlt to Icons.Outlined.TaskAlt),
                        Triple(Routes.REWARDS, strings.navRewards, Icons.Filled.CardGiftcard to Icons.Outlined.CardGiftcard),
                        Triple(Routes.PROFILE, strings.navProfile, Icons.Filled.Person to Icons.Outlined.Person)
                    )
                    items.forEach { (route, label, icons) ->
                        val selected = currentDestination?.hierarchy?.any { it.route == route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SimonDarkGreen,
                                selectedTextColor = SimonDarkGreen,
                                indicatorColor = SimonMintSoft,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_$route")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        strings = strings,
                        balanceState = balanceState,
                        tasksState = tasksState,
                        transactionsState = transactionsState,
                        isAdmin = isAdmin,
                        onWatchVideoClick = { navController.navigate(Routes.WATCH_VIDEOS) },
                        onOpenTasks = { navController.navigate(Routes.TASKS) },
                        onOpenWallet = { navController.navigate(Routes.WALLET) },
                        onOpenReferrals = { navController.navigate(Routes.REFERRALS) },
                        onOpenAdmin = { navController.navigate(Routes.ADMIN) }
                    )
                }

                composable(Routes.TASKS) {
                    TasksScreen(
                        strings = strings,
                        currentUserId = currentUserId,
                        tasksState = tasksState,
                        taskClaimsState = taskClaimsState,
                        onOpenWatchVideos = { navController.navigate(Routes.WATCH_VIDEOS) },
                        onOpenReferrals = { navController.navigate(Routes.REFERRALS) },
                        onSubmitTaskProof = { task, proof ->
                            viewModel.submitTaskClaim(task, proof, strings.statusPending)
                        }
                    )
                }

                composable(Routes.REWARDS) {
                    RewardsScreen(
                        strings = strings,
                        balanceState = balanceState,
                        rewardsState = rewardsState,
                        redemptionsState = redemptionsState,
                        onSubmitRedemption = { reward, destination ->
                            viewModel.submitRedemption(reward, destination, strings.statusPending)
                        }
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        strings = strings,
                        profileState = profileState,
                        balanceState = balanceState,
                        isAdmin = isAdmin,
                        onLanguageSelected = { lang ->
                            onChangeLocalLanguage(lang)
                            viewModel.updateLanguage(lang, if (lang == "ar") "العربية" else "English")
                        },
                        onOpenWallet = { navController.navigate(Routes.WALLET) },
                        onOpenReferrals = { navController.navigate(Routes.REFERRALS) },
                        onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                        onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                        onOpenTerms = { navController.navigate(Routes.TERMS) },
                        onOpenAccountDeletion = { navController.navigate(Routes.ACCOUNT_DELETION) },
                        onSignOut = onSignOut
                    )
                }

                composable(Routes.WATCH_VIDEOS) {
                    WatchVideosScreen(
                        strings = strings,
                        currentUserId = currentUserId,
                        adsState = adsState,
                        adClaimsState = adClaimsState,
                        onAdRewardEarned = { ad, nonce ->
                            viewModel.submitAdRewardClaim(ad, nonce, strings.adSuccessVerifiedPending)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.WALLET) {
                    WalletScreen(
                        strings = strings,
                        balanceState = balanceState,
                        transactionsState = transactionsState,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.REFERRALS) {
                    ReferralsScreen(
                        strings = strings,
                        profileState = profileState,
                        referralsState = referralsState,
                        onApplyReferralCode = { code ->
                            viewModel.applyReferralCode(code, strings.statusPending)
                        },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.PRIVACY) {
                    PrivacyPolicyScreen(
                        strings = strings,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.TERMS) {
                    TermsScreen(
                        strings = strings,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ACCOUNT_DELETION) {
                    AccountDeletionScreen(
                        strings = strings,
                        profileState = profileState,
                        onRequestDeletionInApp = {
                            viewModel.requestAccountDeletion(strings.statusDeletionRequested)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ADMIN) {
                    val adminAdClaims by viewModel.adminPendingAdClaims.collectAsStateWithLifecycle()
                    val adminTaskClaims by viewModel.adminPendingTaskClaims.collectAsStateWithLifecycle()
                    val adminReferrals by viewModel.adminPendingReferrals.collectAsStateWithLifecycle()
                    val adminRedemptions by viewModel.adminRedemptions.collectAsStateWithLifecycle()
                    val adminTasks by viewModel.adminTasks.collectAsStateWithLifecycle()
                    val adminAds by viewModel.adminAds.collectAsStateWithLifecycle()
                    val adminRewards by viewModel.adminRewards.collectAsStateWithLifecycle()
                    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
                    val adminTransactions by viewModel.adminTransactions.collectAsStateWithLifecycle()

                    AdminScreen(
                        strings = strings,
                        pendingAdClaimsState = adminAdClaims,
                        pendingTaskClaimsState = adminTaskClaims,
                        pendingReferralsState = adminReferrals,
                        redemptionsState = adminRedemptions,
                        tasksState = adminTasks,
                        adsState = adminAds,
                        rewardsState = adminRewards,
                        usersState = adminUsers,
                        transactionsState = adminTransactions,
                        onVerifyAdClaim = { claim, approve ->
                            viewModel.verifyAdClaimAdmin(claim, approve, strings.statusVerified)
                        },
                        onVerifyTaskClaim = { claim, approve ->
                            viewModel.verifyTaskClaimAdmin(claim, approve, strings.statusVerified)
                        },
                        onVerifyReferral = { ref, pts, approve ->
                            viewModel.verifyReferralAdmin(ref, pts, approve, strings.statusVerified)
                        },
                        onReviewRedemption = { req, status, note ->
                            viewModel.reviewRedemptionAdmin(req, status, note, status)
                        },
                        onSaveTask = { id, t, d, cat, pts, active, daily, hint ->
                            viewModel.saveTaskAdmin(id, t, d, cat, pts, active, daily, hint, "تم الحفظ")
                        },
                        onSaveAd = { id, t, d, unit, pts, active, daily ->
                            viewModel.saveAdAdmin(id, t, d, unit, pts, active, daily, "تم الحفظ")
                        },
                        onSaveReward = { id, t, d, pts, mad, method, active ->
                            viewModel.saveRewardAdmin(id, t, d, pts, mad, method, active, "تم الحفظ")
                        },
                        onUpdateUserStatus = { uid, status ->
                            viewModel.updateUserStatusAdmin(uid, status, "تم التحديث")
                        },
                        onSeedCatalog = {
                            viewModel.seedStarterCatalogAdmin("تمت تهيئة العروض والمهام بنجاح")
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
