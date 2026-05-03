package com.securesyncvault.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.securesyncvault.ui.theme.VaultColors
import kotlinx.coroutines.launch

data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val gradient: List<Color>
)

private val onboardingPages = listOf(
    OnboardingPageData(
        title = "Vault Sécurisé",
        subtitle = "Stockez vos mots de passe, notes et fichiers avec un chiffrement AES-256-GCM de niveau militaire.",
        icon = Icons.Outlined.Shield,
        gradient = listOf(Color(0xFF00D4AA), Color(0xFF00A887))
    ),
    OnboardingPageData(
        title = "Biométrie & Sécurité",
        subtitle = "Accédez à votre vault via empreinte digitale ou reconnaissance faciale. Votre identité, votre sécurité.",
        icon = Icons.Outlined.Fingerprint,
        gradient = listOf(Color(0xFF6C63FF), Color(0xFF4B40A0))
    ),
    OnboardingPageData(
        title = "Sync Multi-Appareils",
        subtitle = "Synchronisez vos données en temps réel sur tous vos appareils. Offline-first avec résolution de conflits.",
        icon = Icons.Outlined.CloudSync,
        gradient = listOf(Color(0xFFFFB347), Color(0xFFE09020))
    ),
    OnboardingPageData(
        title = "Notifications Intelligentes",
        subtitle = "Recevez des alertes de sécurité, détectez les connexions suspectes et restez informé en temps réel.",
        icon = Icons.Outlined.Notifications,
        gradient = listOf(Color(0xFFFF4757), Color(0xFFCC2233))
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState { onboardingPages.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.size - 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1117))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            OnboardingPageContent(page = onboardingPages[page])
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp, start = 32.dp, end = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Page indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { index ->
                    val isSelected = index == pagerState.currentPage
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 8.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "indicator_width"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) VaultColors.Primary
                                else VaultColors.Primary.copy(alpha = 0.3f)
                            )
                    )
                }
            }

            // Buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLastPage) {
                    TextButton(
                        onClick = onFinished
                    ) {
                        Text(
                            "Ignorer",
                            color = Color(0xFF8B949E),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Spacer(Modifier.width(80.dp))
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinished()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .then(
                            if (isLastPage) Modifier.fillMaxWidth(0.8f)
                            else Modifier.width(120.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultColors.Primary,
                        contentColor = Color(0xFF003828)
                    )
                ) {
                    AnimatedContent(
                        targetState = isLastPage,
                        transitionSpec = {
                            fadeIn() togetherWith fadeOut()
                        },
                        label = "button_text"
                    ) { last ->
                        if (last) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Commencer",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Icon(
                                    Icons.Outlined.ArrowForward,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Suivant",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Skip indicator at top
        if (!isLastPage) {
            Text(
                text = "${pagerState.currentPage + 1} / ${onboardingPages.size}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8B949E),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 24.dp)
            )
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPageData) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(0.15f))

        // Icon container with radial glow
        Box(
            modifier = Modifier
                .size(180.dp)
                .scale(pulseScale),
            contentAlignment = Alignment.Center
        ) {
            // Outer glow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                page.gradient.first().copy(alpha = 0.15f),
                                Color.Transparent
                            )
                        )
                    )
            )
            // Inner circle
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = page.gradient.map { it.copy(alpha = 0.2f) }
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(colors = page.gradient),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (page.title == "Vault Sécurisé") {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.securesyncvault.R.drawable.app_logo),
                        contentDescription = null,
                        modifier = Modifier.size(80.dp)
                    )
                } else {
                    Icon(
                        imageVector = page.icon,
                        contentDescription = null,
                        tint = page.gradient.first(),
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(48.dp))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFE6EDF3),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = page.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF8B949E),
            textAlign = TextAlign.Center,
            lineHeight = 26.sp
        )

        Spacer(Modifier.weight(0.35f))
    }
}
