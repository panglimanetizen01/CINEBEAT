import { useMemo, useState, type ChangeEvent } from "react";

const templates = ["Romantic", "Sad", "Fantasy", "Dark", "Modern Pop"] as const;

export default function App() {
  const [projectName, setProjectName] = useState("Untitled project");
  const [selectedTemplate, setSelectedTemplate] =
    useState<(typeof templates)[number]>("Modern Pop");
  const [audioName, setAudioName] = useState<string | null>(null);
  const [message, setMessage] = useState("This preview does not upload your files. Project persistence is not implemented yet.");
  const canCreate = useMemo(() => projectName.trim().length > 0, [projectName]);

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
      <footer className="footer"><span>CINEBEAT Studio · Foundation 0.1.0</span><span>Local-first by design</span></footer>
    </main>
  );
}
