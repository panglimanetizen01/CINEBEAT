# Security Policy

## Supported versions

There are no released versions yet. Security fixes will be applied to the active development branch until the first release policy is published.

## Reporting a vulnerability

Do not publish exploitable details in a public issue. Use GitHub's private vulnerability reporting feature for this repository if it is enabled. Otherwise, contact the repository owner privately through GitHub to coordinate a responsible disclosure.

Include affected revision, impact, reproduction steps, and any relevant logs with private data removed.

## Security design priorities

CINEBEAT processes user-selected media and project files locally. These inputs are untrusted. The project will validate file and project boundaries, avoid unsafe archive extraction, limit resource consumption, and keep credentials and private media out of logs and source control.
