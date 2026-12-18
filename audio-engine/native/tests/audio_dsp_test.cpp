#include "cinebeat/audio_dsp.h"

#include <cmath>
#include <iostream>
#include <limits>

namespace {
bool expect(bool condition, const char* description) {
    if (!condition) {
        std::cerr << "FAILED: " << description << '\n';
        return false;
    }
    return true;
}
}  // namespace

int main() {
    using cinebeat::audio::peak_amplitude;
    using cinebeat::audio::rms_amplitude;
    using cinebeat::audio::zero_crossing_rate;

    bool passed = true;
    passed &= expect(peak_amplitude(nullptr, 0U) == 0.0F, "null peak input");
    passed &= expect(rms_amplitude(nullptr, 0U) == 0.0, "null RMS input");
    passed &= expect(zero_crossing_rate(nullptr, 0U) == 0.0, "null ZCR input");

    const float alternating[] = {1.0F, -1.0F, 1.0F, -1.0F};
    passed &= expect(peak_amplitude(alternating, 4U) == 1.0F, "peak amplitude");
    passed &= expect(std::abs(rms_amplitude(alternating, 4U) - 1.0) < 1.0e-12,
                     "RMS amplitude");
    passed &= expect(std::abs(zero_crossing_rate(alternating, 4U) - 1.0) < 1.0e-12,
                     "zero crossing rate");

    const float silence[] = {0.0F, 0.0F, 0.0F};
    passed &= expect(peak_amplitude(silence, 3U) == 0.0F, "silence peak");
    passed &= expect(rms_amplitude(silence, 3U) == 0.0, "silence RMS");
    passed &= expect(zero_crossing_rate(silence, 3U) == 0.0, "silence ZCR");

    const float non_finite[] = {
        1.0F,
        std::numeric_limits<float>::quiet_NaN(),
        -1.0F,
        std::numeric_limits<float>::infinity(),
    };
    passed &= expect(peak_amplitude(non_finite, 4U) == 1.0F, "non-finite peak handling");
    passed &= expect(std::isfinite(rms_amplitude(non_finite, 4U)), "non-finite RMS handling");
    passed &= expect(std::abs(zero_crossing_rate(non_finite, 4U) - 1.0) < 1.0e-12,
                     "non-finite ZCR handling");

    return passed ? 0 : 1;
}
