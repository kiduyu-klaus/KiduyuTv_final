package com.kiduyuk.klausk.kiduyutv.activity.signin

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ContentScale
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.activity.mainactivity.MainActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.util.AuthManager

private const val GOOGLE_SIGN_IN_REQUEST_CODE = 9001

class PhoneSignInActivity : ComponentActivity() {
    private var isSigningIn by mutableStateOf(false)
    private var signInError by mutableStateOf<String?>(null)

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            isSigningIn = false
        } else {
            AuthManager.handleGoogleSignInResult(
                requestCode = GOOGLE_SIGN_IN_REQUEST_CODE,
                resultCode = result.resultCode,
                data = result.data,
                onSuccess = {
                    runOnUiThread {
                        isSigningIn = false
                        openMainActivity()
                    }
                },
                onFailure = { exception ->
                    runOnUiThread {
                        isSigningIn = false
                        signInError = exception.localizedMessage
                            ?: "Google sign-in could not be completed. Please try again."
                    }
                }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            KiduyuTvTheme {
                PhoneSignInScreen(
                    isSigningIn = isSigningIn,
                    signInError = signInError,
                    onBack = { finish() },
                    onAbout = {
                        Toast.makeText(
                            this,
                            "Movies, TV shows and Live TV, right on your phone.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onGoogleSignIn = ::launchGoogleSignIn,
                    onHelp = {
                        Toast.makeText(this, "Check your connection and try Google sign-in again if it fails.", Toast.LENGTH_LONG).show()
                    },
                    onPrivacy = {
                        Toast.makeText(this, "Privacy information is available from KiduyuTV.", Toast.LENGTH_LONG).show()
                    },
                    onTerms = {
                        Toast.makeText(this, "Terms & Conditions apply when you continue with Google.", Toast.LENGTH_LONG).show()
                    },
                    onTv = {
                        Toast.makeText(this, "KiduyuTV is also available for Android TV.", Toast.LENGTH_LONG).show()
                    },
                    onDismissError = { signInError = null }
                )
            }
        }
    }

    private fun launchGoogleSignIn() {
        val signInIntent = AuthManager.getGoogleSignInClient()?.signInIntent
        if (signInIntent == null) {
            signInError = "Google sign-in is unavailable right now. Please try again."
            return
        }

        signInError = null
        isSigningIn = true
        googleSignInLauncher.launch(signInIntent)
    }

    private fun openMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }
}

@Composable
private fun PhoneSignInScreen(
    isSigningIn: Boolean,
    signInError: String?,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onHelp: () -> Unit,
    onPrivacy: () -> Unit,
    onTerms: () -> Unit,
    onTv: () -> Unit,
    onDismissError: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B10))
            .clipToBounds()
    ) {
        val halfHeight = maxHeight / 2f

        Image(
            painter = painterResource(R.drawable.signin_poster_top),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .requiredWidth(maxWidth * 1.14f)
                .height(halfHeight)
                .align(Alignment.TopStart)
                .offset(x = -(maxWidth * 0.09f))
                .graphicsLayer { scaleX = 1.06f; scaleY = 1.06f }
                .blur(4.dp)
        )
        Image(
            painter = painterResource(R.drawable.signin_poster_bottom),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .requiredWidth(maxWidth * 1.10f)
                .height(halfHeight)
                .align(Alignment.BottomStart)
                .offset(x = -(maxWidth * 0.05f))
                .graphicsLayer { scaleX = 1.06f; scaleY = 1.06f }
                .blur(4.dp)
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .padding(start = 8.dp, end = 8.dp, top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFE6E6F0),
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onAbout, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "About KiduyuTV",
                        tint = Color(0xFFE6E6F0),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.signin_logo),
                    contentDescription = "KiduyuTV",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(144.dp)
                        .clip(RoundedCornerShape(32.dp))
                )
                Spacer(Modifier.height(24.dp))
                val density = LocalDensity.current
                Text(
                    text = "Movies, TV shows and Live TV, right on your phone.",
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(280.dp),
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, with(density) { 1.dp.toPx() }),
                            blurRadius = with(density) { 8.dp.toPx() }
                        )
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF15151D))
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 32.dp)
            ) {
                Text(
                    text = "Sign in",
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Use your Google account to continue and keep My List and watch history in sync across your devices.",
                    color = Color(0xFFB9B9C8),
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(24.dp))

                OutlinedButton(
                    onClick = onGoogleSignIn,
                    enabled = !isSigningIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFF747775)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                        disabledContainerColor = Color.White,
                        disabledContentColor = Color(0xFF1F1F1F)
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp)
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color(0xFF1F1F1F),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Signing in…", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    } else {
                        Image(
                            painter = painterResource(R.drawable.google_g),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Google", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "By continuing you agree to the Terms & Conditions and Privacy Policy.",
                    color = Color(0xFFA0A0B2),
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onTerms)
                )

                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFF2A2A38))
                )
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.Top
                ) {
                    FooterAction("Help", Icons.Filled.HelpOutline, onHelp)
                    FooterAction("Privacy", Icons.Filled.Security, onPrivacy)
                    FooterAction("Terms", Icons.Filled.Description, onTerms)
                    FooterAction("TV", Icons.Filled.Tv, onTv)
                }
            }
        }
    }

    if (!signInError.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text("Sign-in failed") },
            text = { Text(signInError) },
            confirmButton = {
                TextButton(onClick = onDismissError) { Text("OK") }
            }
        )
    }
}

@Composable
private fun FooterAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF232331))
                .clickable(onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFE6E6F0),
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = Color(0xFFB9B9C8),
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}
