package com.project.equilibra.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.equilibra.BuildConfig
import com.project.equilibra.R
import com.project.equilibra.ui.theme.EquilibraBackgroundLight
import com.project.equilibra.ui.theme.EquilibraPrimaryLight
import com.project.equilibra.ui.theme.EquilibraSecondaryLight
import com.project.equilibra.ui.theme.EquilibraTertiaryLight
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.AuthUiState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.res.stringResource

@Composable
fun LoginScreen(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    var splashFinished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(LOGIN_SPLASH_DURATION_MS.milliseconds)
        splashFinished = true
    }

    Scaffold { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val logoSize by animateDpAsState(
                targetValue = if (splashFinished) 104.dp else 158.dp,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "loginLogoSize",
            )
            val logoY by animateDpAsState(
                targetValue = if (splashFinished) 42.dp else centerLogoOffset(maxHeight, 158.dp),
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "loginLogoY",
            )
            val formAlpha by animateFloatAsState(
                targetValue = if (splashFinished) 1f else 0f,
                animationSpec = tween(durationMillis = 420, delayMillis = 260),
                label = "loginFormAlpha",
            )

            EquilibraAnimatedLogo(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = logoY),
                logoSize = logoSize,
                animateLeaves = !splashFinished,
            )

            LoginForm(
                state = state,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(formAlpha)
                    .padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun LoginForm(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(164.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = state.email,
                onValueChange = onEmailChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.email)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.password)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
            )

            state.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = onSignInClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            ) {
                Text(if (state.isLoading) stringResource(R.string.signing_in) else stringResource(R.string.sign_in))
            }
            OutlinedButton(
                onClick = onSignUpClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            ) {
                Text(stringResource(R.string.create_account))
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.version_name, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 18.dp),
        )
    }
}

@Composable
private fun EquilibraAnimatedLogo(
    modifier: Modifier = Modifier,
    logoSize: Dp,
    animateLeaves: Boolean,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.onPrimary
    val transition = rememberInfiniteTransition(label = "equilibraLeaves")
    val leftScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = leafAnimation(delayMillis = 0),
        label = "leftLeafScale",
    )
    val centerScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = leafAnimation(delayMillis = 420),
        label = "centerLeafScale",
    )
    val rightScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = leafAnimation(delayMillis = 840),
        label = "rightLeafScale",
    )
    val leftGlow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = glowAnimation(delayMillis = 0),
        label = "leftLeafGlow",
    )
    val centerGlow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = glowAnimation(delayMillis = 420),
        label = "centerLeafGlow",
    )
    val rightGlow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = glowAnimation(delayMillis = 840),
        label = "rightLeafGlow",
    )

    Canvas(
        modifier = modifier
            .height(logoSize)
            .fillMaxWidth(),
    ) {
        val canvasSize = this.size.minDimension
        val logoScale = canvasSize / 108f
        val leftLeaf = leftLeafPath()
        val centerLeaf = centerLeafPath()
        val rightLeaf = rightLeafPath()

        withTransform({
            translate(left = (this@Canvas.size.width - canvasSize) / 2f)
            scale(scaleX = logoScale, scaleY = logoScale, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EquilibraSecondaryLight.copy(alpha = 0.26f),
                        Color.Transparent,
                    ),
                    center = Offset(54f, 54f),
                    radius = 52f,
                ),
                radius = 48f,
                center = Offset(54f, 54f),
            )
            drawPath(
                path = Path().apply {
                    moveTo(24f, 76f)
                    cubicTo(36f, 87f, 72f, 87f, 84f, 76f)
                },
                color = primaryColor,
                style = Stroke(width = 3.2f, cap = StrokeCap.Round),
            )
            drawLeaf(leftLeaf, Offset(40f, 54f), EquilibraTertiaryLight, if (animateLeaves) leftScale else 1f, if (animateLeaves) leftGlow else 0f)
            drawLeaf(centerLeaf, Offset(54f, 49f), EquilibraSecondaryLight, if (animateLeaves) centerScale else 1f, if (animateLeaves) centerGlow else 0f)
            drawLeaf(rightLeaf, Offset(69f, 55f), Color(0xFFB8DF3E), if (animateLeaves) rightScale else 1f, if (animateLeaves) rightGlow else 0f)
            drawLine(
                color = EquilibraPrimaryLight,
                start = Offset(54f, 70f),
                end = Offset(54f, 49f),
                strokeWidth = 1.8f,
                cap = StrokeCap.Round,
            )
            drawOval(
                color = dotColor,
                topLeft = Offset(50f, 13f),
                size = Size(8f, 8f),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLeaf(
    path: Path,
    pivot: Offset,
    color: Color,
    scale: Float,
    glow: Float,
) {
    withTransform({
        scale(scaleX = scale, scaleY = scale, pivot = pivot)
    }) {
        if (glow > 0f) {
            drawPath(
                path = path,
                color = EquilibraBackgroundLight.copy(alpha = 0.56f * glow),
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.86f + 0.14f * glow),
        )
    }
}

private fun leafAnimation(delayMillis: Int) =
    infiniteRepeatable<Float>(
        animation = keyframes {
            durationMillis = 1680
            1f at delayMillis
            1.18f at delayMillis + 190 using FastOutSlowInEasing
            1f at delayMillis + 380 using FastOutSlowInEasing
            1f at 1680
        },
        repeatMode = RepeatMode.Restart,
    )

private fun glowAnimation(delayMillis: Int) =
    infiniteRepeatable<Float>(
        animation = keyframes {
            durationMillis = 1680
            0f at delayMillis
            1f at delayMillis + 190 using FastOutSlowInEasing
            0f at delayMillis + 420 using FastOutSlowInEasing
            0f at 1680
        },
        repeatMode = RepeatMode.Restart,
    )

private fun leftLeafPath(): Path = Path().apply {
    moveTo(49f, 69f)
    cubicTo(35f, 66f, 28f, 54f, 30f, 39f)
    cubicTo(42f, 40f, 51f, 49f, 49f, 69f)
    close()
}

private fun centerLeafPath(): Path = Path().apply {
    moveTo(54f, 70f)
    cubicTo(45f, 55f, 48f, 39f, 54f, 27f)
    cubicTo(63f, 37f, 67f, 53f, 54f, 70f)
    close()
}

private fun rightLeafPath(): Path = Path().apply {
    moveTo(58f, 69f)
    cubicTo(58f, 51f, 68f, 42f, 79f, 43f)
    cubicTo(80f, 56f, 72f, 67f, 58f, 69f)
    close()
}

private fun centerLogoOffset(maxHeight: Dp, logoSize: Dp): Dp =
    (maxHeight - logoSize) / 2f

private const val LOGIN_SPLASH_DURATION_MS = 2_450L

@Preview
@Composable
private fun LoginScreenPreview() {
    EquilibraTheme {
        Surface {
            LoginScreen(
                state = AuthUiState(),
                onEmailChange = {},
                onPasswordChange = {},
                onSignInClick = {},
                onSignUpClick = {},
            )
        }
    }
}
