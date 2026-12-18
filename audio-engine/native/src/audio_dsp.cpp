#include "cinebeat/audio_dsp.h"
#include <cmath>

namespace cinebeat::audio {
namespace {
[[nodiscard]] float finite_or_zero(float value) noexcept {
    return std::isfinite(value) ? value : 0.0F;
}
}  // namespace

float peak_amplitude(const float* samples, std::size_t count) noexcept {
    if (samples == nullptr || count == 0U) return 0.0F;
    float peak = 0.0F;
    for (std::size_t i = 0; i < count; ++i) {
        const float magnitude = std::abs(finite_or_zero(samples[i]));
        if (magnitude > peak) peak = magnitude;
    }
    return peak;
}

double rms_amplitude(const float* samples, std::size_t count) noexcept {
    if (samples == nullptr || count == 0U) return 0.0;
    double sum_squares = 0.0;
    for (std::size_t i = 0; i < count; ++i) {
        const double sample = static_cast<double>(finite_or_zero(samples[i]));
        sum_squares += sample * sample;
    }
    return std::sqrt(sum_squares / static_cast<double>(count));
}

double zero_crossing_rate(const float* samples, std::size_t count) noexcept {
    if (samples == nullptr || count < 2U) return 0.0;
    bool has_previous = false;
    bool previous_positive = false;
    std::size_t valid_pairs = 0U;
    std::size_t crossings = 0U;
    for (std::size_t i = 0; i < count; ++i) {
        const float sample = finite_or_zero(samples[i]);
        if (sample == 0.0F) continue;
        const bool positive = sample > 0.0F;
        if (has_previous) {
            ++valid_pairs;
            if (positive != previous_positive) ++crossings;
        }
        previous_positive = positive;
        has_previous = true;
    }
    if (valid_pairs == 0U) return 0.0;
    return static_cast<double>(crossings) / static_cast<double>(valid_pairs);
}
}  // namespace cinebeat::audio
