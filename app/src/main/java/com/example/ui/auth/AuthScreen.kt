package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.ThemeToggleCircleButton
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.EspressoDeep
import com.example.ui.theme.PureBlackBg
import com.example.ui.theme.PureBlackBorder
import com.example.ui.theme.PureBlackCard
import com.example.ui.theme.PureBlackMutedText
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TerracottaPrimary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val AuthBgDark = EspressoDeep
private val AuthCardFieldBg = Color(0xFF311C14).copy(alpha = 0.90f)
private val AuthTealPrimary = TerracottaPrimary
private val AuthTealText = SaffronGold
private val AuthMutedText = Color(0xFFD9C5B8)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    val hostContext = context.findActivity() ?: context
    scope.launch {
        try {
            val result = withTimeoutOrNull(1400L) {
                credentialManager.getCredential(hostContext, request)
            }
            val cred = result?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to open Google sign-in from current screen.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "NoCredentialException on GetSignInWithGoogleOption, trying GetGoogleIdOption", e)
            try {
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
                val cred = credentialManager.getCredential(activity, fallbackRequest).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Please select a Google account to continue.")
                }
            } catch (cancelEx: GetCredentialCancellationException) {
                Log.w("Auth", "Fallback Google picker cancelled: ${cancelEx.message}", cancelEx)
                onAuthCancelled()
            } catch (fallbackEx: Exception) {
                Log.e("Auth", "Fallback Google Sign-In failed", fallbackEx)
                onAuthError(fallbackEx.localizedMessage ?: "No Google account available on this device.")
            }
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google sign-in failed. Please try again.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    appPrefs: AppPreferences,
    justSignedOut: Boolean = false,
    startInSignUpMode: Boolean = false,
    biometricEnabled: Boolean = false,
    savedAccountLabel: String = "",
    useSystemFont: Boolean = true,
    onToggleSystemFont: (Boolean) -> Unit = {},
    useBlackTheme: Boolean = false,
    onToggleTheme: (Boolean) -> Unit = {},
    onSavePendingRegistration: (String, String) -> Unit = { _, _ -> },
    onBiometricSignInUnlocked: () -> Unit = {},
    onLocalAuthSuccess: (PhoneAccountRecord) -> Unit,
    onBrowseHome: () -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember(startInSignUpMode) { mutableStateOf(startInSignUpMode) }
    var fullNameInput by remember { mutableStateOf("") }
    var phoneDigitsInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(justSignedOut) {
        if (!justSignedOut) {
            kotlinx.coroutines.delay(450L)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val authBgColor = if (useBlackTheme) PureBlackBg else AuthBgDark
    val authBottomBarColor = if (useBlackTheme) Color(0xFF0A0A0A) else Color(0xFF1A0E09)
    val authFieldBg = if (useBlackTheme) PureBlackCard.copy(alpha = 0.94f) else AuthCardFieldBg
    val authFieldBorder = if (useBlackTheme) PureBlackBorder else Color(0xFF6B4C3E)
    val authMuted = if (useBlackTheme) PureBlackMutedText else AuthMutedText

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = authFieldBg,
        unfocusedContainerColor = authFieldBg,
        focusedTextColor = Color(0xFFFBF7F2),
        unfocusedTextColor = Color(0xFFF5ECE3),
        focusedBorderColor = SaffronGold,
        unfocusedBorderColor = authFieldBorder,
        cursorColor = SaffronGold,
        focusedPlaceholderColor = authMuted,
        unfocusedPlaceholderColor = authMuted
    )

    val handlePhonePasswordSubmit: () -> Unit = {
        errorMessage = null
        infoMessage = null
        if (isSignUpMode) {
            appPrefs.registerPhoneAccount(
                fullName = fullNameInput,
                rawNineDigits = phoneDigitsInput,
                password = passwordInput
            ).onSuccess { record ->
                onSavePendingRegistration(record.fullName, record.phoneE164)
                onLocalAuthSuccess(record)
            }.onFailure { err ->
                errorMessage = err.message ?: "Could not create account."
            }
        } else {
            appPrefs.loginWithPhonePassword(
                rawNineDigits = phoneDigitsInput,
                password = passwordInput
            ).onSuccess { record ->
                onSavePendingRegistration(record.fullName, record.phoneE164)
                onLocalAuthSuccess(record)
            }.onFailure { err ->
                errorMessage = err.message ?: "Login failed."
            }
        }
    }

    val handleGoogleSignIn: () -> Unit = {
        errorMessage = null
        infoMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                errorMessage = "Google sign-in was cancelled or no Google account is active on this device."
            }
        )
    }

    Scaffold(
        containerColor = authBgColor,
        bottomBar = {
            Surface(
                color = authBottomBarColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onBrowseHome() }
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                            .testTag("auth_bottom_home")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Home",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                            .testTag("auth_bottom_login")
                    ) {
                        Surface(
                            color = AuthTealPrimary.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = "Login",
                                tint = AuthTealText,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Login",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_cafe_1796496072214),
                contentDescription = "Wudu Cafe Ethiopian jebena coffee",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (useBlackTheme) {
                                listOf(
                                    PureBlackBg.copy(alpha = 0.45f),
                                    PureBlackBg.copy(alpha = 0.90f),
                                    Color(0xFF050505),
                                    PureBlackBg
                                )
                            } else {
                                listOf(
                                    EspressoDeep.copy(alpha = 0.25f),
                                    EspressoDeep.copy(alpha = 0.88f),
                                    EspressoDark,
                                    EspressoDeep
                                )
                            }
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .widthIn(max = 460.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemeToggleCircleButton(
                        isBlackTheme = useBlackTheme,
                        onToggle = { onToggleTheme(!useBlackTheme) }
                    )
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("auth_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Display settings",
                            tint = Color(0xFFF5ECE3)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Surface(
                    color = SaffronGold.copy(alpha = 0.22f),
                    shape = CircleShape,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = "Wudu Cafe",
                            tint = SaffronGold,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = if (isSignUpMode) "Create Account" else "WUDU CAFE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFFBF7F2),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isSignUpMode) {
                        "Register with your name, phone number & password"
                    } else {
                        "Log in to continue your nice cafe"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuthMutedText,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                if (isSignUpMode) {
                    OutlinedTextField(
                        value = fullNameInput,
                        onValueChange = { fullNameInput = it.take(80) },
                        placeholder = { Text("Full Name") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = AuthMutedText
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_name_input")
                    )
                    Spacer(Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = phoneDigitsInput,
                    onValueChange = { raw ->
                        phoneDigitsInput = sanitizeEthiopianPhoneInput(raw)
                    },
                    placeholder = { Text("9XXXXXXXX or 7XXXXXXXX") },
                    prefix = {
                        Text(
                            text = "🇪🇹  +251 ",
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isSignUpMode) "signup_phone_input" else "login_phone_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 6.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ethio (9...) or Safaricom (7...)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuthMutedText
                    )
                    Text(
                        text = "${phoneDigitsInput.length}/9",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuthMutedText
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it.take(64) },
                    placeholder = { Text("Password") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AuthMutedText
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = AuthMutedText
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isSignUpMode) "signup_password_input" else "login_password_input")
                )

                if (!isSignUpMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                errorMessage = null
                                showForgotDialog = true
                            },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text(
                                text = "Forgot Password?",
                                style = MaterialTheme.typography.labelLarge,
                                color = SaffronGold
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(16.dp))
                }

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (infoMessage != null) {
                    Surface(
                        color = AuthTealPrimary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = infoMessage!!,
                            color = AuthTealText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = handlePhonePasswordSubmit,
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthTealPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag(if (isSignUpMode) "create_account_button" else "log_in_button")
                ) {
                    Text(
                        text = if (isSignUpMode) "Create Account" else "Log In",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (biometricEnabled && !isLoading) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val activity = context.findActivity() as? FragmentActivity
                            if (activity == null) {
                                errorMessage = "Biometric unlock unavailable on this screen."
                                return@OutlinedButton
                            }
                            launchBiometricPrompt(
                                activity = activity,
                                title = "Sign in to Wudu Cafe",
                                subtitle = if (savedAccountLabel.isNotBlank()) {
                                    "Use Fingerprint or Face Unlock for $savedAccountLabel"
                                } else {
                                    "Use Fingerprint or Face Unlock to continue"
                                },
                                onSuccess = {
                                    val savedLocal = appPrefs.getActiveLocalAccount()
                                        ?: appPrefs.getLastAccountPhone().takeIf { it.isNotBlank() }?.let {
                                            null
                                        }
                                    onBiometricSignInUnlocked()
                                    if (Firebase.auth.currentUser != null) {
                                        onAuthSuccess()
                                    } else if (savedLocal != null) {
                                        onLocalAuthSuccess(savedLocal)
                                    } else {
                                        handleGoogleSignIn()
                                    }
                                },
                                onError = { msg -> errorMessage = msg }
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, AuthTealPrimary.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("biometric_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Fingerprint and Face Unlock",
                            tint = AuthTealText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Fingerprint / Face Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isSignUpMode) "Already have an account? " else "Don't have an account? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuthMutedText,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Text(
                        text = if (isSignUpMode) "Log In" else "Sign Up",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuthTealText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clickable {
                                isSignUpMode = !isSignUpMode
                                errorMessage = null
                                infoMessage = null
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag(if (isSignUpMode) "switch_to_login" else "switch_to_signup")
                    )
                }

                Spacer(Modifier.height(10.dp))

                TextButton(
                    onClick = handleGoogleSignIn,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AuthTealText,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = "Continue with Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuthMutedText
                    )
                }
            }
        }
    }

    if (showForgotDialog) {
        var resetPhone by remember { mutableStateOf(phoneDigitsInput) }
        var resetName by remember { mutableStateOf("") }
        var resetNewPass by remember { mutableStateOf("") }
        var resetErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Reset Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your registered phone number and full name to set a new password.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = resetPhone,
                        onValueChange = { raw ->
                            resetPhone = sanitizeEthiopianPhoneInput(raw)
                        },
                        label = { Text("Phone (+251)") },
                        placeholder = { Text("9XXXXXXXX or 7XXXXXXXX") },
                        prefix = { Text("+251 ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = resetName,
                        onValueChange = { resetName = it.take(80) },
                        label = { Text("Registered Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = resetNewPass,
                        onValueChange = { resetNewPass = it.take(64) },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetErr != null) {
                        Text(resetErr!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appPrefs.resetPhonePassword(resetPhone, resetName, resetNewPass)
                            .onSuccess {
                                showForgotDialog = false
                                phoneDigitsInput = resetPhone
                                passwordInput = resetNewPass
                                infoMessage = "Password updated! Tap Log In to continue."
                            }
                            .onFailure { err ->
                                resetErr = err.message ?: "Unable to reset password."
                            }
                    }
                ) {
                    Text("Update Password")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Display Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Black Background Theme", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (useBlackTheme) {
                                    "True black background active"
                                } else {
                                    "Warm coffee brown background active"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useBlackTheme,
                            onCheckedChange = onToggleTheme,
                            modifier = Modifier.testTag("auth_black_theme_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Use Phone System Font", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (useSystemFont) {
                                    "Using your phone's default system font & size"
                                } else {
                                    "Using Wudu Display + Poppins + Inter (scales with phone size)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useSystemFont,
                            onCheckedChange = onToggleSystemFont
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

private fun sanitizeEthiopianPhoneInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val cleaned = when {
        digits.startsWith("251") && digits.length > 3 -> digits.drop(3)
        digits.startsWith("0") && digits.length > 1 -> digits.drop(1)
        digits == "0" -> ""
        else -> digits
    }
    return cleaned.take(9)
}
