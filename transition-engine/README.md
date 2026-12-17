# Transition Engine

Owns transition timing, effect parameter validation, beat alignment, and render-plan translation.

The engine must be deterministic for fixed inputs, enforce clip-boundary constraints, and provide safe fallbacks for unsupported effects. UI code must not implement rendering behavior directly.
