#include "cinebeat/audio_dsp.h"
#include <cassert>
#include <cmath>
#include <limits>

int main() {
    using cinebeat::audio::peak_amplitude;
    using cinebeat::audio::rms_amplitude;
    using cinebeat::audio::zero_crossing_rate;
    assert(peak_amplitude(nullptr, 0U) == 0.0F);
    assert(rms_amplitude(nullptr, 0U) == 0.0);
    assert(zero_crossing_rate(nullptr, 0U) == 0.0);

    const float alternating[] = {1.0F, -1.0F, 1.0F, -1.0F};
    assert(peak_amplitude(alternating, 4U) == 1.0F);
    assert(std::abs(rms_amplitude(alternating, 4U) - 1.0) < 1.0e-12);
    assert(std::abs(zero_crossing_rate(alternating, 4U) - 1.0) < 1.0e-12);

    const float silence[] = {0.0F, 0.0F, 0.0F};
    assert(peak_amplitude(silence, 3U) == 0.0F);
    assert(rms_amplitude(silence, 3U) == 0.0);
    assert(zero_crossing_rate(silence, 3U) == 0.0);

    const float non_finite[] = {1.0F, std::numeric_limits<float>::quiet_NaN(),
        -1.0F, std::numeric_limits<float>::infinity()};
    assert(peak_amplitude(non_finite, 4U) == 1.0F);
    assert(std::isfinite(rms_amplitude(non_finite, 4U)));
    assert(std::abs(zero_crossing_rate(non_finite, 4U) - 1.0) < 1.0e-12);
    return 0;
}
