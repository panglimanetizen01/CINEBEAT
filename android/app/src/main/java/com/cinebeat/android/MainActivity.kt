package com.cinebeat.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinebeat.android.publishing.CapabilityRegistry
import com.cinebeat.android.publishing.CapabilityRegistryJson
import com.cinebeat.android.publishing.DeliveryType
import com.cinebeat.android.publishing.PreflightContext
import com.cinebeat.android.publishing.PreflightDestination
import com.cinebeat.android.publishing.PreflightReport
import com.cinebeat.android.publishing.evaluateDestinations
import java.time.Duration
import java.time.Instant

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val registryResult = runCatching {
            assets.open("provider-capability-registry-v1.json").bufferedReader().use {
                CapabilityRegistryJson.decode(it)
            }
        }
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CinebeatHome(
                        registry = registryResult.getOrNull(),
                        registryError = registryResult.exceptionOrNull()?.message,
                    )
                }
            }
        }
    }
}

@Composable
private fun CinebeatHome(
    registry: CapabilityRegistry?,
    registryError: String?,
) {
    val reports = remember(registry) {
        registry?.let { capabilityRegistry ->
            val destinations = capabilityRegistry.entries.mapIndexed { index, capability ->
                PreflightDestination(
                    jobId = "capability-preview",
                    destinationId = "${capability.platform.name.lowercase()}-${capability.deliveryType.name.lowercase()}-$index",
                    platform = capability.platform,
                    deliveryType = capability.deliveryType,
                    mediaKinds = when (capability.deliveryType) {
                        DeliveryType.SPOTIFY_AUDIO_RELEASE -> setOf("audio", "cover_art")
                        DeliveryType.SOCIAL_VIDEO, DeliveryType.SPOTIFY_MUSIC_VIDEO -> setOf("video")
                    },
                )
            }
            evaluateDestinations(
                registry = capabilityRegistry,
                destinations = destinations,
                context = PreflightContext(
                    networkAvailable = false,
                    accountAuthorized = false,
                    eligibilitySatisfied = false,
                    metadataComplete = false,
                    rightsConfirmed = false,
                    maxEvidenceAge = Duration.ofDays(30),
                ),
                now = Instant.now(),
            )
        }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            "CINEBEAT",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("Your music. Your story.", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Offline-first music video creation starts here.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "PUBLISHING READINESS",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Read-only preflight from the canonical provider registry. Routes remain disabled until implementation, official evidence, and the free-only policy are verified.",
            style = MaterialTheme.typography.bodyMedium,
        )

        if (registry == null) {
            Text(
                "Capability registry unavailable: ${registryError ?: "unknown error"}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            reports.forEach { report ->
                CapabilityReportCard(report)
            }
        }

        Text(
            "No account is connected. This screen performs no OAuth, network request, dispatch, or upload.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "Foundation build · 0.1.0",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun CapabilityReportCard(report: PreflightReport) {
    val destinationName = when (report.platform.name.lowercase()) {
        "youtube" -> "YouTube video"
        "tiktok" -> "TikTok video"
        "instagram" -> "Instagram video"
        "facebook" -> "Facebook video"
        "spotify" -> if (report.deliveryType == DeliveryType.SPOTIFY_AUDIO_RELEASE) {
            "Spotify audio release"
        } else {
            "Spotify music video"
        }
        else -> report.platform.name
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(destinationName, fontWeight = FontWeight.SemiBold)
                Text(
                    "${report.status.name.lowercase().replace('_', ' ')} · ${report.decision.name.lowercase().replace('_', ' ')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                report.capabilitySnapshot.implementationStatus.name.lowercase().replace('_', ' '),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
