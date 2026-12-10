package com.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.CompanionType
import com.example.data.MoodOption
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.Meadow3DViewport
import com.example.ui.components.SolaceCard
import com.example.ui.theme.MoodGoodColor
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceSkyBottom
import com.example.ui.theme.SolaceSkyMid
import com.example.ui.theme.SolaceSkyTop
import com.example.ui.theme.SolaceWhite

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingAuto by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cheerPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SolaceSkyTop, SolaceSkyMid, SolaceSkyBottom)))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "${stringResource(R.string.app_name)} 3D",
                style = MaterialTheme.typography.headlineLarge,
                color = SolaceForest,
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = SolaceDim,
                textAlign = TextAlign.Center,
            )

            Meadow3DViewport(
                progress = 0.35f,
                isRunning = false,
                isPaused = false,
                sessionCount = 8,
                streak = 3,
                companion = CompanionType.BUNNY,
                ownedDecorIds = listOf("lantern", "sunflowers"),
                recentAppleColors = listOf(
                    MoodOption.GOOD.appleColor,
                    MoodOption.OKAY.appleColor,
                    MoodOption.ON_FIRE.appleColor,
                    MoodOption.GOOD.appleColor,
                    MoodOption.OKAY.appleColor,
                ),
                cheerPulse = cheerPulse,
                onPetTap = { cheerPulse++ },
                modifier = Modifier.height(235.dp),
            )

            SolaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.sign_in_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = SolaceForest,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.sign_in_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolaceDim,
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoodGoodColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MoodGoodColor.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (isCheckingAuto || isSigningIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = SolaceForest,
                            strokeWidth = 3.dp,
                        )
                    }
                } else {
                    BouncyPrimaryButton(
                        text = stringResource(R.string.sign_in_google),
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                            )
                        },
                        modifier = Modifier.testTag("google_sign_in_button"),
                    )
                }
            }

            // Creator attribution card with reference photo
            SolaceCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.creator_avatar),
                        contentDescription = "Junaid Solangi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, SolaceWhite, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.developer_credit),
                            style = MaterialTheme.typography.titleMedium,
                            color = SolaceInk,
                        )
                        Text(
                            text = "3D Garden · Cozy House · Bunny · Apple Tree",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SolaceDim,
                        )
                    }
                }
            }
        }
    }
}
