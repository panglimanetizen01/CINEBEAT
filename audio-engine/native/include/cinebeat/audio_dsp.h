#pragma once
#include <cstddef>

namespace cinebeat::audio {
/// Largest finite absolute sample amplitude; 0 for empty or null input.
[[nodiscard]] float peak_amplitude(const float* samples, std::size_t count) noexcept;
/// RMS over finite samples; non-finite samples are treated as silence.
[[nodiscard]] double rms_amplitude(const float* samples, std::size_t count) noexcept;
/// Sign changes / adjacent non-zero finite sample pairs; zeros are skipped.
[[nodiscard]] double zero_crossing_rate(const float* samples, std::size_t count) noexcept;
}  // namespace cinebeat::audio
