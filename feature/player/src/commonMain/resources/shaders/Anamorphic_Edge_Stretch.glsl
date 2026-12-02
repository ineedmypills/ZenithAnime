//!HOOK MAIN
//!BIND HOOKED
//!DESC Anamorphic Edge Stretch (Non-linear panoramic stretch)

#define CROP_RATIO 0.04
#define SAFE_ZONE 0.70
#define EXPONENT 2.0

vec4 hook() {
    vec2 pos = HOOKED_pos;

    // 1. Vertical micro-crop (3-5%)
    float y_norm = (pos.y - 0.5) * (1.0 - 2.0 * CROP_RATIO) + 0.5;

    // 2. Compute stretch ratios based on target and video aspect
    float video_aspect = HOOKED_size.x / HOOKED_size.y;
    float target_aspect = target_size.x / target_size.y;

    if (target_aspect <= video_aspect) {
        // Not a wide screen - keep horizontal 1:1 with micro-crop
        return HOOKED_tex(vec2(pos.x, clamp(y_norm, 0.0, 1.0)));
    }

    // Effective horizontal expansion ratio required after vertical micro-crop
    float R = target_aspect / video_aspect;
    float R_prime = R * (1.0 - 2.0 * CROP_RATIO);

    if (R_prime <= 1.0) {
        return HOOKED_tex(vec2(pos.x, clamp(y_norm, 0.0, 1.0)));
    }

    float k = 1.0 / R_prime;
    float s = SAFE_ZONE * 0.5;
    float d = pos.x - 0.5;
    float abs_d = abs(d);
    float sign_d = (d >= 0.0) ? 1.0 : -1.0;

    float abs_src;
    if (abs_d <= s) {
        // Central Safe Zone: 1:1 undistorted square aspect ratio
        abs_src = abs_d * k;
    } else {
        // Side Zones: Smooth C1 progressive non-linear power curve to edges
        float delta = 0.5 - s * k;
        float m = (k * (0.5 - s)) / max(delta, 0.0001);
        float t = clamp((abs_d - s) / (0.5 - s), 0.0, 1.0);
        float g_t = m * t + (1.0 - m) * pow(t, EXPONENT);
        abs_src = s * k + delta * g_t;
    }

    float x_norm = 0.5 + sign_d * abs_src;

    return HOOKED_tex(vec2(clamp(x_norm, 0.0, 1.0), clamp(y_norm, 0.0, 1.0)));
}
