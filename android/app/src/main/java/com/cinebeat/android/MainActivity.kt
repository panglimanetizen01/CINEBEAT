package com.cinebeat.android

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.RoomProjectRepository
import com.cinebeat.android.media.AndroidMediaAssetImporter
import com.cinebeat.android.media.AppPrivateMediaStore
import com.cinebeat.android.media.ProjectAudioImportCoordinator
import com.cinebeat.android.media.MediaImportProgress
import com.cinebeat.android.media.MediaImportCancellation
import com.cinebeat.android.media.RoomMediaAssetImporter
import com.cinebeat.android.project.ProjectLifecycle
import com.cinebeat.android.project.ProjectV1
import com.cinebeat.android.publishing.CapabilityRegistry
import com.cinebeat.android.publishing.CapabilityRegistryJson
import com.cinebeat.android.publishing.DeliveryType
import com.cinebeat.android.publishing.PreflightContext
import com.cinebeat.android.publishing.PreflightDestination
import com.cinebeat.android.publishing.PreflightReport
import com.cinebeat.android.publishing.evaluateDestinations
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val registryResult = runCatching {
            assets.open("provider-capability-registry-v1.json").bufferedReader().use {
                CapabilityRegistryJson.decode(it)
            }
        }
        val database = CinebeatDatabase.getInstance(applicationContext)
        val projectRepository = RoomProjectRepository(database)
        val mediaStore = AppPrivateMediaStore(applicationContext)
        val projectLifecycle = ProjectLifecycle(
            repository = projectRepository,
            preferences = getSharedPreferences(ProjectLifecycle.PREFERENCES_NAME, MODE_PRIVATE),
        )
        val audioImportCoordinator = ProjectAudioImportCoordinator(
            projects = projectRepository,
            importer = RoomMediaAssetImporter(
                documentImporter = AndroidMediaAssetImporter(contentResolver, mediaStore),
                database = database,
                mediaStore = mediaStore,
            ),
        )
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CinebeatHome(
                        registry = registryResult.getOrNull(),
                        registryError = registryResult.exceptionOrNull()?.message,
                        projectLifecycle = projectLifecycle,
                        audioImportCoordinator = audioImportCoordinator,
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
    projectLifecycle: ProjectLifecycle,
    audioImportCoordinator: ProjectAudioImportCoordinator,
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
        Text("CINEBEAT", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Your music. Your story.", style = MaterialTheme.typography.headlineSmall)
        Text("Offline-first music video creation starts here.", style = MaterialTheme.typography.bodyLarge)

        ProjectLifecyclePanel(projectLifecycle, audioImportCoordinator)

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
            reports.forEach { report -> CapabilityReportCard(report) }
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
private fun ProjectLifecyclePanel(
    lifecycle: ProjectLifecycle,
    audioImportCoordinator: ProjectAudioImportCoordinator,
) {
    var projects by remember { mutableStateOf<List<ProjectV1>>(emptyList()) }
    var activeProject by remember { mutableStateOf<ProjectV1?>(null) }
    var newProjectName by remember { mutableStateOf("") }
    var renameProjectName by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var isLoaded by remember { mutableStateOf(false) }
    var activeImportCancellation by remember { mutableStateOf<MediaImportCancellation?>(null) }
    var importProgress by remember { mutableStateOf<MediaImportProgress?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reloadProjects() {
        projects = lifecycle.listProjects()
        activeProject = lifecycle.activeProject()
        renameProjectName = activeProject?.name.orEmpty()
    }

    LaunchedEffect(lifecycle) {
        isBusy = true
        try {
            reloadProjects()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            errorMessage = error.message ?: "Unable to load projects."
        } finally {
            isBusy = false
            isLoaded = true
        }
    }

    fun launchAction(action: suspend () -> Unit) {
        scope.launch {
            isBusy = true
            errorMessage = null
            try {
                action()
                reloadProjects()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: "Project operation failed."
            } finally {
                isBusy = false
            }
        }
    }

    var pendingImportProjectId by remember { mutableStateOf<String?>(null) }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val targetProjectId = pendingImportProjectId
        pendingImportProjectId = null
        if (uri != null && targetProjectId != null) {
            val cancellation = MediaImportCancellation()
            activeImportCancellation = cancellation
            scope.launch {
                isBusy = true
                errorMessage = null
                importProgress = MediaImportProgress(com.cinebeat.android.media.MediaImportStage.PREPARING)
                try {
                    withContext(Dispatchers.IO) {
                        audioImportCoordinator.importAudio(
                            projectId = targetProjectId,
                            uri = uri,
                            maximumBytes = Long.MAX_VALUE,
                            cancellation = cancellation,
                            onProgress = { progress ->
                                scope.launch(Dispatchers.Main.immediate) { importProgress = progress }
                            },
                        )
                    }
                    reloadProjects()
                } catch (cancelled: CancellationException) {
                    errorMessage = "Audio import cancelled."
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Audio import failed."
                } finally {
                    isBusy = false
                    activeImportCancellation = null
                    importProgress = null
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("PROJECTS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(
            "Projects are stored locally. Opening a project sets the active editing context on this device.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = newProjectName,
            onValueChange = { newProjectName = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isBusy && pendingImportProjectId == null,
            singleLine = true,
            label = { Text("New project name") },
        )
        Button(
            onClick = { launchAction { lifecycle.createProject(newProjectName).also { newProjectName = "" } } },
            enabled = !isBusy && pendingImportProjectId == null && newProjectName.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Create project") }

        if (!isLoaded && isBusy) {
            Text("Loading projects…", style = MaterialTheme.typography.bodySmall)
        } else if (projects.isEmpty()) {
            Text(
                "No projects yet. Create one to start an editing session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        activeProject?.let { active ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ACTIVE PROJECT", style = MaterialTheme.typography.labelMedium)
                    Text(active.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Project ID: ${active.projectId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = renameProjectName,
                        onValueChange = { renameProjectName = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isBusy,
                        singleLine = true,
                        label = { Text("Rename active project") },
                    )
                    Button(
                        onClick = { launchAction { lifecycle.renameProject(active.projectId, renameProjectName) } },
                        enabled = !isBusy && pendingImportProjectId == null && renameProjectName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save project name") }
                    Button(
                        onClick = {
                            pendingImportProjectId = active.projectId
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        enabled = !isBusy && pendingImportProjectId == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Import audio") }
                    importProgress?.let { progress ->
                        val copied = progress.bytesCopied
                        val total = progress.totalBytes
                        val detail = if (total != null && total > 0L) {
                            "$copied / $total bytes (${progress.percent}%)"
                        } else {
                            "$copied bytes copied"
                        }
                        Text(
                            "Import ${progress.stage.name.lowercase()}: $detail",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (activeImportCancellation != null) {
                        TextButton(onClick = { activeImportCancellation?.cancel() }) {
                            Text("Cancel import")
                        }
                    }
                    Text(
                        active.audio?.displayName?.let { "Project audio: $it" } ?: "No audio imported yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        projects.forEach { project ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(project.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (project.projectId == activeProject?.projectId) "Currently active" else "Saved locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = {
                            launchAction {
                                checkNotNull(lifecycle.openProject(project.projectId)) {
                                    "This project no longer exists. Refresh the project list."
                                }
                            }
                        },
                        enabled = !isBusy && pendingImportProjectId == null && project.projectId != activeProject?.projectId,
                    ) {
                        Text(if (project.projectId == activeProject?.projectId) "Active" else "Open")
                    }
                }
            }
        }

        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun CapabilityReportCard(report: PreflightReport) {
    val destinationName = when (report.platform.name.lowercase()) {
        "youtube" -> "YouTube video"
        "tiktok" -> "TikTok video"
        "instagram" -> "Instagram video"
        "facebook" -> "Facebook video"
        "spotify" -> if (report.deliveryType == DeliveryType.SPOTIFY_AUDIO_RELEASE) "Spotify audio release" else "Spotify music video"
        else -> report.platform.name
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
