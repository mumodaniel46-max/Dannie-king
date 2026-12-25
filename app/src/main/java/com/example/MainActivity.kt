package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.PreferencesStore
import com.example.data.SolvoraRepository
import com.example.localization.LanguageRegistry
import com.example.localization.LocalSolvoraStrings
import com.example.localization.stringsFor
import com.example.ui.components.AuthScreen
import com.example.ui.screens.SolvoraAppShell
import com.example.ui.theme.SolvoraTheme
import com.example.viewmodel.SolvoraViewModel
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
            SolvoraRoot()
        }
    }
}

@Composable
private fun SolvoraRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val languageCode by prefsStore.languageCode.collectAsStateWithLifecycle(initialValue = "en")
    val darkTheme by prefsStore.darkTheme.collectAsStateWithLifecycle(initialValue = true)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val isArabic = languageCode.equals("ar", ignoreCase = true)
    val layoutDirection = LanguageRegistry.layoutDirection(languageCode)
    val strings = remember(languageCode) { stringsFor(languageCode) }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalSolvoraStrings provides strings
    ) {
        SolvoraTheme(darkTheme = darkTheme, isArabic = isArabic) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    currentLanguageCode = languageCode,
                    onSelectLanguage = { code ->
                        scope.launch { prefsStore.setLanguageCode(code) }
                    },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val vm: SolvoraViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                val repo = SolvoraRepository(db = db)
                                val store = PreferencesStore(app.applicationContext)
                                SolvoraViewModel(
                                    repository = repo,
                                    prefsStore = store,
                                    currentUserId = uid
                                )
                            }
                        }
                    )
                    SolvoraAppShell(
                        viewModel = vm,
                        userEmail = user.email.orEmpty(),
                        userDisplayName = user.displayName?.takeIf { it.isNotBlank() }
                            ?: user.email?.substringBefore("@")
                            ?: "SOLVORA Member",
                        currentLanguageCode = languageCode,
                        darkThemeEnabled = darkTheme,
                        onSignedOut = {
                            currentUser = null
                        }
                    )
                }
            }
        }
    }
}
