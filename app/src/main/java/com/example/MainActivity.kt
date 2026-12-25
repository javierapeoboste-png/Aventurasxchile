package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.TravelAiService
import com.example.core.configureAppCheck
import com.example.data.AventurasRepository
import com.example.model.ChileDestination
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreaScreen
import com.example.ui.screens.InicioScreen
import com.example.ui.screens.PerfilScreen
import com.example.ui.screens.RecuerdaScreen
import com.example.ui.screens.ViveScreen
import com.example.ui.theme.AventurasChileTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.SunYellow
import com.example.viewmodel.AventurasViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    INICIO("Inicio", Icons.Filled.Home, Icons.Outlined.Home, "nav_inicio"),
    CREA("Crea", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_crea"),
    VIVE("Vive", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_vive"),
    RECUERDA("Recuerda", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_recuerda"),
    PERFIL("Perfil", Icons.Filled.Person, Icons.Outlined.Person, "nav_perfil")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AventurasChileTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AventurasMainShell(currentUserId = uid)
        }
    }
}

@Composable
fun AventurasMainShell(currentUserId: String) {
    val viewModel: AventurasViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AventurasViewModel(
                    repository = AventurasRepository(db),
                    aiService = TravelAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tripsState by viewModel.tripsState.collectAsStateWithLifecycle()
    val stampsState by viewModel.stampsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityState.collectAsStateWithLifecycle()
    val plannerState by viewModel.plannerState.collectAsStateWithLifecycle()
    val isSavingTrip by viewModel.isSavingTrip.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.INICIO) }
    var preselectedCreaDest by remember { mutableStateOf<ChileDestination?>(null) }
    var preselectedViveDest by remember { mutableStateOf<ChileDestination?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (currentTab != MainTab.INICIO) {
        BackHandler {
            currentTab = MainTab.INICIO
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = NavyPrimary,
                contentColor = SnowWhite
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NavyDeep,
                            selectedTextColor = SunYellow,
                            indicatorColor = SunYellow,
                            unselectedIconColor = SnowWhite.copy(alpha = 0.72f),
                            unselectedTextColor = SnowWhite.copy(alpha = 0.72f)
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.INICIO -> InicioScreen(
                    profileState = profileState,
                    tripsState = tripsState,
                    stampsState = stampsState,
                    notificationsState = notificationsState,
                    communityState = communityState,
                    onNavigateToCrea = { dest ->
                        preselectedCreaDest = dest
                        currentTab = MainTab.CREA
                    },
                    onNavigateToVive = { dest ->
                        preselectedViveDest = dest
                        currentTab = MainTab.VIVE
                    },
                    onNavigateToRecuerda = { currentTab = MainTab.RECUERDA },
                    onOpenSavedTrip = { trip ->
                        viewModel.loadTripIntoEditor(trip)
                        currentTab = MainTab.CREA
                    },
                    onMarkNotificationRead = viewModel::markNotificationRead,
                    onCreateReminder = viewModel::createReminderNotification
                )

                MainTab.CREA -> CreaScreen(
                    preselectedDestination = preselectedCreaDest,
                    plannerState = plannerState,
                    isSavingTrip = isSavingTrip,
                    tripsState = tripsState,
                    onGenerateItinerary = viewModel::generateItinerary,
                    onAddActivityToDay = viewModel::addActivityToDay,
                    onRemoveActivityFromDay = viewModel::removeActivityFromDay,
                    onUpdateDayTitle = viewModel::updateDayTitle,
                    onAddCustomDay = viewModel::addCustomDay,
                    onSaveDraftTrip = viewModel::saveDraftTrip,
                    onLoadTripIntoEditor = viewModel::loadTripIntoEditor,
                    onToggleFavorite = viewModel::toggleTripFavorite,
                    onDeleteTrip = viewModel::deleteTrip
                )

                MainTab.VIVE -> ViveScreen(
                    preselectedDestination = preselectedViveDest,
                    userLocation = userLocation,
                    tripsState = tripsState,
                    chatMessages = chatMessages,
                    streamingReply = streamingReply,
                    isChatLoading = isChatLoading,
                    chatError = chatError,
                    onUpdateLocation = viewModel::updateUserLocation,
                    onSendAssistantMessage = viewModel::sendAssistantMessage,
                    onOpenSavedTrip = { trip ->
                        viewModel.loadTripIntoEditor(trip)
                        currentTab = MainTab.CREA
                    }
                )

                MainTab.RECUERDA -> RecuerdaScreen(
                    currentUserId = currentUserId,
                    profileState = profileState,
                    stampsState = stampsState,
                    memoriesState = memoriesState,
                    communityState = communityState,
                    onUnlockStamp = viewModel::unlockDestinationStamp,
                    onAddMemory = viewModel::addTravelMemory,
                    onDeleteMemory = viewModel::deleteTravelMemory,
                    onPublishPost = viewModel::publishCommunityPost,
                    onToggleHelpfulPost = viewModel::toggleHelpfulPost,
                    onDeletePost = viewModel::deleteCommunityPost
                )

                MainTab.PERFIL -> PerfilScreen(
                    profileState = profileState,
                    tripsState = tripsState,
                    onSaveProfile = viewModel::updateProfile,
                    onOpenSavedTrip = { trip ->
                        viewModel.loadTripIntoEditor(trip)
                        currentTab = MainTab.CREA
                    },
                    onDeleteTrip = viewModel::deleteTrip,
                    onCreateReminder = viewModel::createReminderNotification
                )
            }
        }
    }
}
