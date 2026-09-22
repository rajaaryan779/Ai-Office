package com.officerdiary.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.officerdiary.R
import com.officerdiary.auth.AuthRepository
import com.officerdiary.auth.AuthResult
import com.officerdiary.auth.GoogleSignInHelper
import com.officerdiary.auth.GoogleTokenResult
import com.officerdiary.auth.PhoneAuthEvent
import com.officerdiary.auth.PhoneAuthHelper
import com.officerdiary.auth.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    /** Name last stored on this device — used to keep it when logging back in. */
    var savedName by remember { mutableStateOf("") }

    var showPassword by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showForgot by remember { mutableStateOf(false) }

    /*
     * विभाग फक्त या उपकरणावर (DataStore) साठवला जातो — तो Firebase खात्यासोबत जात नाही.
     * त्यामुळे लॉगिन करतानाही विभाग विचारला जातो. या उपकरणावर आधी विभाग नोंदवलेला असल्यास
     * तो आधीच निवडलेला दिसतो, म्हणजे नेहमीच्या वापरकर्त्याला तो पुन्हा शोधावा लागत नाही.
     */
    LaunchedEffect(Unit) {
        val saved = UserPreferences.profileFlow(context).first()
        savedName = saved.name
    }

    fun submit() {
        errorMsg = null
        if (email.isBlank() || password.isBlank()) {
            errorMsg = context.getString(R.string.auth_error_required)
            return
        }
        if (isSignUp && name.isBlank()) {
            errorMsg = context.getString(R.string.auth_error_signup_required)
            return
        }
        loading = true
        scope.launch {
            val result = if (isSignUp) {
                AuthRepository.signUp(email, password, name)
            } else {
                AuthRepository.signIn(email, password)
            }
            when (result) {
                is AuthResult.Success -> {
                    /*
                     * पूर्वी लॉगिनच्या वेळी विभाग "" असा साठवला जात होता; त्यामुळे नोंदणीच्या
                     * वेळी निवडलेला विभाग प्रत्येक लॉगिनला पुसला जात असे. आता निवडलेला विभाग
                     * दोन्ही प्रकारांत साठवला जातो.
                     */
                    val displayName = if (isSignUp) {
                        name.trim()
                    } else {
                        AuthRepository.currentUser?.displayName
                            ?.takeIf { it.isNotBlank() }
                            ?: savedName
                    }
                    UserPreferences.save(context, displayName, "")
                    loading = false
                    onAuthenticated()
                }
                is AuthResult.Failure -> {
                    errorMsg = result.messageMr
                    loading = false
                }
            }
        }
    }


    if (showForgot) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgot = false },
        )
    }


    /*
     * कीबोर्ड बंद करण्याची सोय:
     *  १. पडद्यावर रिकाम्या जागी टॅप केल्यास फोकस सुटतो व कीबोर्ड खाली जातो.
     *  २. imePadding() मुळे कीबोर्ड उघडल्यावर मजकूर-खाना त्याखाली लपत नाही.
     * indication = null ठेवले आहे — अन्यथा पूर्ण पडद्यावर ripple उमटते.
     */
    val focusManager = LocalFocusManager.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusManager.clearFocus() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(60.dp))
            Box(
                modifier = Modifier.size(96.dp)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(60.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(24.dp))

            Card(
                // टॅबलेटवर (sw600dp+) कार्ड पडद्याच्या दोन्ही कडांपर्यंत ताणले जात होते.
                // widthIn(max) मुळे ते फोनवर पूर्ण रुंद व टॅबलेटवर मध्यभागी मर्यादित राहते.
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(
                            if (isSignUp) R.string.auth_signup_title else R.string.auth_login_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(16.dp))

                    if (isSignUp) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.auth_field_name)) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.auth_field_email)) },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_field_password)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        // पासवर्ड दाखवा / लपवा — टायपिंगमधील चुका टाळण्यासाठी.
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff
                                                  else Icons.Filled.Visibility,
                                    contentDescription = stringResource(
                                        if (showPassword) R.string.auth_password_hide
                                        else R.string.auth_password_show
                                    ),
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None
                                               else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); submit() }),
                    )

                    /*
                     * "पासवर्ड विसरलात?" — डायलॉग (ForgotPasswordDialog) व string
                     * आधीच बनवलेले होते, पण त्यांना उघडणारे बटणच पडद्यावर नव्हते.
                     * showForgot = true करणारे हे एकमेव ठिकाण आहे.
                     */
                    if (!isSignUp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { showForgot = true }) {
                                Text(stringResource(R.string.auth_forgot_password))
                            }
                        }
                    }

                    errorMsg?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { submit() },
                        // दोनदा दाबल्यास दोन वेळा साइन-अप/लॉगिन होऊ नये म्हणून.
                        // खालचे Google बटण आधीच असे संरक्षित होते; हे राहून गेले होते.
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isSignUp) R.string.auth_btn_signup else R.string.auth_btn_login
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                if (isSignUp) R.string.auth_have_account else R.string.auth_no_account
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { isSignUp = !isSignUp; errorMsg = null }) {
                            Text(
                                text = stringResource(
                                    if (isSignUp) R.string.auth_switch_to_login else R.string.auth_switch_to_signup
                                ),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // ── इतर पर्याय: Google / मोबाइल OTP ──
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.auth_or),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        HorizontalDivider(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            errorMsg = null
                            loading = true
                            scope.launch {
                                when (val g = GoogleSignInHelper.getIdToken(context)) {
                                    is GoogleTokenResult.Success -> {
                                        when (val r = AuthRepository.signInWithGoogle(g.idToken)) {
                                            is AuthResult.Success -> {
                                                UserPreferences.save(
                                                    context,
                                                    r.user.displayName.orEmpty()
                                                        .ifBlank { savedName },
                                                    "",
                                                )
                                                loading = false
                                                onAuthenticated()
                                            }
                                            is AuthResult.Failure -> {
                                                errorMsg = r.messageMr; loading = false
                                            }
                                        }
                                    }
                                    is GoogleTokenResult.Cancelled -> loading = false
                                    is GoogleTokenResult.Failure -> {
                                        errorMsg = g.messageMr; loading = false
                                    }
                                }
                            }
                        },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.auth_google_button),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    /*
                     * मोबाइल OTP लॉगिन तात्पुरते बंद केले आहे.
                     *
                     * Firebase Phone Auth needs Play Integrity attestation, which only
                     * succeeds for builds installed from Google Play — a sideloaded APK
                     * falls back to a browser reCAPTCHA that fails on many devices. It
                     * also bills per SMS on the Blaze plan.
                     *
                     * The plumbing is intact (PhoneAuthHelper, AuthRepository.signInWithPhoneCode,
                     * PhoneSignInDialog below, and the auth_phone_* strings), so re-enabling
                     * after a Play release is just restoring this button.
                     */
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var resetEmail by remember { mutableStateOf(initialEmail) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sent by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = {
            Text(
                text = stringResource(
                    if (sent) R.string.auth_forgot_sent_title else R.string.auth_forgot_title
                ),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            if (sent) {
                Text(stringResource(R.string.auth_forgot_sent_body, resetEmail.trim()))
            } else {
                Column {
                    Text(
                        text = stringResource(R.string.auth_forgot_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(stringResource(R.string.auth_field_email)) },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        singleLine = true,
                        isError = error != null,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                        ),
                    )
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (sent) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_ok))
                }
            } else {
                TextButton(
                    enabled = !loading,
                    onClick = {
                        error = null
                        if (resetEmail.isBlank()) {
                            error = context.getString(R.string.auth_error_required)
                            return@TextButton
                        }
                        loading = true
                        scope.launch {
                            val err = AuthRepository.sendPasswordReset(resetEmail)
                            loading = false
                            if (err == null) sent = true else error = err
                        }
                    },
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.auth_forgot_send))
                    }
                }
            }
        },
        dismissButton = {
            if (!sent) {
                TextButton(enabled = !loading, onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}

@Composable
private fun PhoneSignInDialog(
    onDismiss: () -> Unit,
    onSignedIn: (com.google.firebase.auth.FirebaseUser) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val codeStep = verificationId != null

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = {
            Text(
                text = stringResource(
                    if (codeStep) R.string.auth_phone_code_title else R.string.auth_phone_title
                ),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column {
                if (!codeStep) {
                    Text(
                        text = stringResource(R.string.auth_phone_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { v -> phone = v.filter { it.isDigit() }.take(10) },
                        label = { Text(stringResource(R.string.auth_phone_label)) },
                        leadingIcon = { Text("+91", Modifier.padding(start = 12.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.auth_phone_code_body, "+91$phone"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = code,
                        onValueChange = { v -> code = v.filter { it.isDigit() }.take(6) },
                        label = { Text(stringResource(R.string.auth_phone_code_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !loading,
                onClick = {
                    error = null
                    if (!codeStep) {
                        if (phone.length != 10) {
                            error = context.getString(R.string.auth_phone_invalid); return@TextButton
                        }
                        val activity = context.findActivity()
                        if (activity == null) {
                            error = context.getString(R.string.auth_phone_no_activity)
                            return@TextButton
                        }
                        loading = true
                        PhoneAuthHelper.requestOtp(activity, "+91$phone") { ev ->
                            when (ev) {
                                is PhoneAuthEvent.CodeSent -> {
                                    verificationId = ev.verificationId; loading = false
                                }
                                is PhoneAuthEvent.AutoVerified -> scope.launch {
                                    when (val r = PhoneAuthHelper.signInWithAutoVerified(ev.credential)) {
                                        is AuthResult.Success -> { loading = false; onSignedIn(r.user) }
                                        is AuthResult.Failure -> { error = r.messageMr; loading = false }
                                    }
                                }
                                is PhoneAuthEvent.Failure -> {
                                    error = ev.messageMr; loading = false
                                }
                            }
                        }
                    } else {
                        if (code.length < 6) {
                            error = context.getString(R.string.auth_phone_code_invalid)
                            return@TextButton
                        }
                        loading = true
                        scope.launch {
                            val r = AuthRepository.signInWithPhoneCode(verificationId!!, code)
                            loading = false
                            when (r) {
                                is AuthResult.Success -> onSignedIn(r.user)
                                is AuthResult.Failure -> error = r.messageMr
                            }
                        }
                    }
                },
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        stringResource(
                            if (codeStep) R.string.auth_phone_verify else R.string.auth_phone_send
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !loading, onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/** Firebase phone auth needs a real Activity (it may show a reCAPTCHA challenge). */
private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
