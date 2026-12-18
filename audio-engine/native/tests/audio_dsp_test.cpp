#include "cinebeat/audio_dsp.h"

#include <cmath>
#include <cstdint>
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

    passed &= expect(peak_amplitude(nullptr, 4U) == 0.0F, "null peak with positive count");
    passed &= expect(rms_amplitude(nullptr, 4U) == 0.0, "null RMS with positive count");
    passed &= expect(zero_crossing_rate(nullptr, 4U) == 0.0, "null ZCR with positive count");

    const float zeros_between_signs[] = {1.0F, 0.0F, -1.0F, -0.0F, 1.0F};
    passed &= expect(std::abs(zero_crossing_rate(zeros_between_signs, 5U) - 1.0) < 1.0e-12,
                     "ZCR skips positive and negative zero samples");

    const float one_nonzero[] = {0.0F, -2.0F, 0.0F};
    passed &= expect(zero_crossing_rate(one_nonzero, 3U) == 0.0,
                     "ZCR has no pair with one nonzero sample");

    const float all_non_finite[] = {
        std::numeric_limits<float>::quiet_NaN(),
        std::numeric_limits<float>::infinity(),
        -std::numeric_limits<float>::infinity(),
    };
    passed &= expect(peak_amplitude(all_non_finite, 3U) == 0.0F, "all non-finite peak becomes silence");
    passed &= expect(rms_amplitude(all_non_finite, 3U) == 0.0, "all non-finite RMS becomes silence");
    passed &= expect(zero_crossing_rate(all_non_finite, 3U) == 0.0, "all non-finite ZCR becomes silence");

    const float largest = std::numeric_limits<float>::max();
    const float extreme_finite[] = {largest, -largest, largest / 2.0F};
    const double extreme_rms = rms_amplitude(extreme_finite, 3U);
    passed &= expect(peak_amplitude(extreme_finite, 3U) == largest, "extreme finite peak");
    passed &= expect(std::isfinite(extreme_rms) && extreme_rms > 0.0,
                     "extreme finite RMS remains finite");
    passed &= expect(extreme_rms <= static_cast<double>(largest),
                     "extreme finite RMS does not exceed peak");

    // Deterministic property sweep: finite bounded inputs must keep all metrics
    // finite and within their mathematical ranges across many input windows.
    std::uint32_t state = 0xC1EBEA7U;
    float window[256U] = {};
    for (std::size_t iteration = 0U; iteration < 512U; ++iteration) {
        for (std::size_t index = 0U; index < 256U; ++index) {
            state = state * 1664525U + 1013904223U;
            const std::int32_t centered =
                static_cast<std::int32_t>(state % 2000001U) - 1000000;
            window[index] = static_cast<float>(centered) / 1000000.0F;
        }
        const float peak = peak_amplitude(window, 256U);
        const double rms = rms_amplitude(window, 256U);
        const double zcr = zero_crossing_rate(window, 256U);
        passed &= expect(std::isfinite(peak) && peak >= 0.0F && peak <= 1.0F,
                         "randomized peak remains finite and bounded");
        passed &= expect(std::isfinite(rms) && rms >= 0.0 && rms <= static_cast<double>(peak) + 1.0e-12,
                         "randomized RMS remains finite and bounded by peak");
        passed &= expect(std::isfinite(zcr) && zcr >= 0.0 && zcr <= 1.0,
                         "randomized ZCR remains finite and normalized");
    }

    return passed ? 0 : 1;
}
