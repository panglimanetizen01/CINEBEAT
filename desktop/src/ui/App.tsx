import { useMemo, useState, type ChangeEvent } from "react";
import capabilityRegistryJson from "../../../core/publishing-contract/v1/provider-capability-registry-v1.json";
import { evaluateDestinations, type PreflightDestination } from "../publishing/preflight.js";

const templates = ["Romantic", "Sad", "Fantasy", "Dark", "Modern Pop"] as const;
const capabilityRegistry = capabilityRegistryJson as Parameters<typeof evaluateDestinations>[0]["registry"];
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

export default function App() {
  const [projectName, setProjectName] = useState("Untitled project");
  const [selectedTemplate, setSelectedTemplate] =
    useState<(typeof templates)[number]>("Modern Pop");
  const [audioName, setAudioName] = useState<string | null>(null);
  const [message, setMessage] = useState("This preview does not upload your files. Project persistence is not implemented yet.");
  const canCreate = useMemo(() => projectName.trim().length > 0, [projectName]);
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

  function handleAudioChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    if (!file) return;
    if (!file.type.startsWith("audio/")) {
      setMessage("Choose a supported audio file.");
      return;
    }
    setAudioName(file.name);
    setMessage("Audio selected locally. Import and decoding are not connected yet.");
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
          <label className="field-label" htmlFor="project-name">Project name</label>
          <input id="project-name" className="text-field" value={projectName} maxLength={80} onChange={(event) => setProjectName(event.target.value)} />
          <label className="field-label" htmlFor="audio-file">Music source</label>
          <label className="file-picker" htmlFor="audio-file">
            <span className="file-icon" aria-hidden="true">♫</span>
            <span><strong>{audioName ?? "Choose an audio file"}</strong><small>Selected file stays on this device</small></span>
            <span className="picker-action">Browse</span>
          </label>
          <input id="audio-file" className="visually-hidden" type="file" accept="audio/*" onChange={handleAudioChange} />
          <button className="primary-button" type="button" disabled={!canCreate} onClick={() => setMessage(`Project “${projectName.trim()}” draft is selected. Persistence is not implemented yet.`)}>
            Create project <span aria-hidden="true">↗</span>
          </button>
          <p className="status-message" role="status">{message}</p>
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
