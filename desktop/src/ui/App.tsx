import { useEffect, useMemo, useState, type ChangeEvent } from "react";
import capabilityRegistryJson from "../../../core/publishing-contract/v1/provider-capability-registry-v1.json";
import { evaluateDestinations, type PreflightDestination } from "../publishing/preflight.js";
import { createDesktopMediaStore, DesktopMediaStoreError } from "../media/desktop-media-store.js";
import type { ProjectV1 } from "../project/project-format-v1.js";

const templates = ["Romantic", "Sad", "Fantasy", "Dark", "Modern Pop"] as const;
const capabilityRegistry = capabilityRegistryJson as Parameters<typeof evaluateDestinations>[0]["registry"];
const mediaStore = createDesktopMediaStore();
const previewDestinations: PreflightDestination[] = [
  { jobId: "capability-preview", destinationId: "youtube-social-video", platform: "youtube", deliveryType: "social_video", mediaKinds: ["video"] },
  { jobId: "capability-preview", destinationId: "tiktok-social-video", platform: "tiktok", deliveryType: "social_video", mediaKinds: ["video"] },
  { jobId: "capability-preview", destinationId: "instagram-social-video", platform: "instagram", deliveryType: "social_video", mediaKinds: ["video"] },
  { jobId: "capability-preview", destinationId: "facebook-social-video", platform: "facebook", deliveryType: "social_video", mediaKinds: ["video"] },
  { jobId: "capability-preview", destinationId: "spotify-audio-release", platform: "spotify", deliveryType: "spotify_audio_release", mediaKinds: ["audio", "cover_art"] },
  { jobId: "capability-preview", destinationId: "spotify-music-video", platform: "spotify", deliveryType: "spotify_music_video", mediaKinds: ["video"] },
];

const destinationLabels: Record<string, string> = {
  "youtube/social_video": "YouTube video",
  "tiktok/social_video": "TikTok video",
  "instagram/social_video": "Instagram video",
  "facebook/social_video": "Facebook video",
  "spotify/spotify_audio_release": "Spotify audio release",
  "spotify/spotify_music_video": "Spotify music video",
};

type StoragePersistenceStatus = "granted" | "denied" | "unavailable";

function describeStoragePersistence(status: StoragePersistenceStatus): string {
  if (status === "granted") {
    return "Persistent browser storage is enabled; clearing site data or private browsing can still remove projects.";
  }
  if (status === "denied") {
    return "The browser did not grant persistent storage. Local projects may be evicted under storage pressure; keep an independent backup.";
  }
  return "Persistent storage protection is unavailable in this browser context. Local projects may be evicted; keep an independent backup.";
}

function describeError(error: unknown): string {
  if (error instanceof DesktopMediaStoreError) return error.message;
  return "The local operation failed. No project or media change was confirmed.";
}

export default function App() {
  const [projectName, setProjectName] = useState("Untitled project");
  const [selectedTemplate, setSelectedTemplate] = useState<(typeof templates)[number]>("Modern Pop");
  const [activeProjectId, setActiveProjectId] = useState<string | null>(null);
  const [projects, setProjects] = useState<ProjectV1[]>([]);
  const [audioName, setAudioName] = useState<string | null>(null);
  const [audioAssetId, setAudioAssetId] = useState<string | null>(null);
  const [audioUrl, setAudioUrl] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("Checking local browser storage protection…");
  useEffect(() => {
    let active = true;
    void Promise.all([mediaStore.listProjects(), mediaStore.getStoragePersistenceStatus()]).then(([projects, persistenceStatus]) => {
      if (!active) return;
      setProjects(projects);
      const persistenceMessage = describeStoragePersistence(persistenceStatus);
      if (projects.length === 0) {
        setMessage(persistenceMessage);
        return;
      }
      const latest = projects[0];
      setActiveProjectId(latest.projectId);
      setProjectName("Untitled project");
      setAudioName(latest.audio?.displayName ?? null);
      setAudioAssetId(latest.audio?.assetId ?? null);
      setMessage(`Restored “${latest.name}” from local browser storage. ${persistenceMessage}`);
    }).catch(error => {
      if (active) setMessage(describeError(error));
    });
    return () => { active = false; };
  }, []);
  useEffect(() => {
    if (!activeProjectId || !audioAssetId) {
      setAudioUrl(null);
      return;
    }
    let active = true;
    let objectUrl: string | null = null;
    setAudioUrl(null);
    void mediaStore.getAudioBlob(activeProjectId, audioAssetId).then(blob => {
      if (!active) return;
      objectUrl = URL.createObjectURL(blob);
      setAudioUrl(objectUrl);
    }).catch(error => {
      if (active) setMessage(describeError(error));
    });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [activeProjectId, audioAssetId]);
  const canCreate = useMemo(() => projectName.trim().length > 0 && projectName.trim().length <= 80, [projectName]);
  const preflightReports = useMemo(() => evaluateDestinations({
    registry: capabilityRegistry,
    destinations: previewDestinations,
    context: {
      networkAvailable: false,
      accountAuthorized: false,
      eligibilitySatisfied: false,
      metadataComplete: false,
      rightsConfirmed: false,
      maxEvidenceAgeMs: 30 * 24 * 60 * 60 * 1000,
    },
  }), []);

  async function handleCreateProject() {
    if (!canCreate || busy) return;
    setBusy(true);
    try {
      const persistenceStatus = await mediaStore.requestPersistentStorage();
      const project = await mediaStore.createProject(projectName);
      setActiveProjectId(project.projectId);
      setAudioName(null);
      setAudioAssetId(null);
      setProjects(current => [project, ...current.filter(item => item.projectId !== project.projectId)]);
      setProjectName("Untitled project");
      setMessage(`Project “${project.name}” saved locally and is now active. ${describeStoragePersistence(persistenceStatus)}`);
    } catch (error) {
      setMessage(describeError(error));
    } finally {
      setBusy(false);
    }
  }

  async function handleAudioChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = "";
    if (!file) return;
    if (!activeProjectId) {
      setMessage("Create a project before importing audio.");
      return;
    }
    setBusy(true);
    setMessage("Checking browser storage protection, validating audio, and saving locally…");
    try {
      const persistenceStatus = await mediaStore.requestPersistentStorage();
      const project = await mediaStore.importAudioForProject(activeProjectId, file);
      setProjects(current => [project, ...current.filter(item => item.projectId !== project.projectId)]);
      setAudioName(project.audio?.displayName ?? file.name);
      setAudioAssetId(project.audio?.assetId ?? null);
      const durationSeconds = Math.round((project.audio?.durationMs ?? 0) / 1000);
      setMessage(`Audio imported and decoded successfully (${durationSeconds}s). Project and media reference saved atomically. ${describeStoragePersistence(persistenceStatus)}`);
    } catch (error) {
      setMessage(describeError(error));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="CINEBEAT home">
          <span className="brand-mark">C</span><span>CINEBEAT</span>
        </a>
        <span className="offline-indicator"><span className="status-dot" />Offline-first workspace</span>
      </header>
      <section className="hero">
        <p className="eyebrow">MUSIC VIDEO STUDIO</p>
        <h1>Turn a sound into a story.</h1>
        <p className="hero-copy">Shape your music into a cinematic video. Start with a project, then build every beat, scene, and transition with control.</p>
      </section>
      <section className="workspace-grid" aria-label="Project setup">
        <article className="panel project-panel">
          <div className="panel-heading"><div><p className="eyebrow">01 / PROJECT</p><h2>Start creating</h2></div><span className="step-number">01</span></div>
          <label className="field-label" htmlFor="project-name">New project name</label>
          <input id="project-name" className="text-field" value={projectName} maxLength={80} disabled={busy} onChange={(event) => setProjectName(event.target.value)} />
          <label className="field-label" htmlFor="audio-file">Music source</label>
          <label className={activeProjectId && !busy ? "file-picker" : "file-picker disabled"} htmlFor="audio-file" aria-disabled={!activeProjectId || busy}>
            <span className="file-icon" aria-hidden="true">♫</span>
            <span><strong>{audioName ?? "Choose an audio file"}</strong><small>{activeProjectId ? "Decoded and stored in this browser profile" : "Create a project to enable import"}</small></span>
            <span className="picker-action">Browse</span>
          </label>
          <input id="audio-file" className="visually-hidden" type="file" accept="audio/aac,audio/flac,audio/mp4,audio/mpeg,audio/ogg,audio/wav,audio/x-wav,audio/webm" disabled={!activeProjectId || busy} onChange={handleAudioChange} />
          <button className="primary-button" type="button" disabled={!canCreate || busy} onClick={() => void handleCreateProject()}>
            {busy ? "Saving…" : "Create project"} <span aria-hidden="true">↗</span>
          </button>
          {projects.length > 0 ? (
            <div className="saved-projects" aria-label="Saved projects">
              <p className="field-label">Saved projects</p>
              {projects.map(project => (
                <button
                  className={project.projectId === activeProjectId ? "saved-project selected" : "saved-project"}
                  key={project.projectId}
                  type="button"
                  disabled={busy}
                  aria-current={project.projectId === activeProjectId ? "true" : undefined}
                  onClick={() => {
                    setActiveProjectId(project.projectId);
                    setAudioName(project.audio?.displayName ?? null);
                    setAudioAssetId(project.audio?.assetId ?? null);
                    setMessage(`“${project.name}” is now active.`);
                  }}
                >
                  <span>{project.name}</span><span>{project.projectId === activeProjectId ? "Active" : "Open"}</span>
                </button>
              ))}
            </div>
          ) : null}
          {audioUrl ? <audio className="audio-preview" controls preload="metadata" src={audioUrl}>Audio preview is not supported by this browser.</audio> : null}
          <p className="status-message" role="status" aria-live="polite">{message}</p>
        </article>
        <article className="panel template-panel">
          <div className="panel-heading"><div><p className="eyebrow">02 / VISUAL DIRECTION</p><h2>Choose a mood</h2></div><span className="step-number">02</span></div>
          <div className="template-list">
            {templates.map((template, index) => (
              <button className={selectedTemplate === template ? "template-option selected" : "template-option"} type="button" key={template} aria-pressed={selectedTemplate === template} onClick={() => setSelectedTemplate(template)}>
                <span className={`template-swatch swatch-${index}`} /><span>{template}</span><span className="template-check">{selectedTemplate === template ? "✓" : "＋"}</span>
              </button>
            ))}
          </div>
          <p className="status-message">Selected direction: <strong>{selectedTemplate}</strong>. Template rendering is not connected yet.</p>
        </article>
      </section>
      <section className="panel publishing-panel" aria-labelledby="publishing-title">
        <div className="panel-heading">
          <div><p className="eyebrow">03 / DELIVERY CAPABILITIES</p><h2 id="publishing-title">Publishing readiness</h2></div>
          <span className="step-number">06 ROUTES</span>
        </div>
        <p className="publishing-intro">Preflight is connected to the canonical provider registry. Every route currently remains disabled until its official no-cost path and implementation are verified.</p>
        <ul className="destination-list">
          {preflightReports.map((report) => {
            const label = destinationLabels[`${report.platform}/${report.deliveryType}`] ?? report.destinationId;
            return (
              <li className="destination-row" key={report.destinationId}>
                <span className="destination-name">{label}</span>
                <span className="destination-status" aria-label={`${report.status}, ${report.decision}`}>
                  {report.status.replaceAll("_", " ")} · {report.decision.replaceAll("_", " ")}
                </span>
              </li>
            );
          })}
        </ul>
        <p className="publishing-notice" role="note">No account is connected. No OAuth, upload, queue, or network request is performed by this screen. This status is not a publishing action.</p>
      </section>
      <footer className="footer"><span>CINEBEAT Studio · Foundation 0.1.0</span><span>Local-first by design</span></footer>
    </main>
  );
}
