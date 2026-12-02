// FidelityFX CAS by AMD, ported to mpv by agyild
//
// Permission is hereby granted, free of charge, to any person obtaining a copy
// of this software and associated documentation files (the "Software"), to deal
// in the Software without restriction, including without limitation the rights
// to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
// copies of the Software.

//!HOOK MAIN
//!BIND HOOKED
//!DESC FidelityFX Contrast Adaptive Sharpening

// User variables - Intensity
#define SHARPENING 0.0 // 0.0 to 1.0 (higher = more contrast sharpening)

#define CAS_BETTER_DIAGONALS 1
#define CAS_GO_SLOWER 0

#if (CAS_GO_SLOWER == 0)
float APrxLoSqrtF1(float a) {
    return uintBitsToFloat((floatBitsToUint(a) >> uint(1)) + uint(0x1fbc4639));
}

float APrxLoRcpF1(float a) {
    return uintBitsToFloat(uint(0x7ef07ebb) - floatBitsToUint(a));
}

float APrxMedRcpF1(float a) {
    float b = uintBitsToFloat(uint(0x7ef19fff) - floatBitsToUint(a));
    return b * (-b * a + float(2.0));
}
#endif

vec4 hook() {
    vec4 e_rgba = HOOKED_tex(HOOKED_pos);
    float e = dot(vec3(0.299, 0.587, 0.114), e_rgba.rgb);
    float f = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(1.0, 0.0)).rgb);
    float h = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(0.0, 1.0)).rgb);
    float b = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(0.0, -1.0)).rgb);
    float d = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(-1.0, 0.0)).rgb);

#if (CAS_BETTER_DIAGONALS == 1)
    float a = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(-1.0, -1.0)).rgb);
    float i = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(1.0, 1.0)).rgb);
    float c = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(1.0, -1.0)).rgb);
    float g = dot(vec3(0.299, 0.587, 0.114), HOOKED_texOff(vec2(-1.0, 1.0)).rgb);
#endif

    float mnL = min(min(min(d, e), min(f, b)), h);
    float mxL = max(max(max(d, e), max(f, b)), h);
#if (CAS_BETTER_DIAGONALS == 1)
    float mnL2 = min(mnL, min(min(a, c), min(g, i)));
    mnL += mnL2;

    float mxL2 = max(mxL, max(max(a, c), max(g, i)));
    mxL += mxL2;
#endif

    const float bdval = bool(CAS_BETTER_DIAGONALS) ? 2.0 : 1.0;
#if (CAS_GO_SLOWER == 1)
    float ampL = clamp(min(mnL, bdval - mxL) / mxL, 0.0, 1.0);
    ampL = sqrt(ampL);
#else
    float ampL = clamp(min(mnL, bdval - mxL) * APrxLoRcpF1(mxL), 0.0, 1.0);
    ampL = APrxLoSqrtF1(ampL);
#endif

    const float peak = -(mix(8.0, 5.0, clamp(SHARPENING, 0.0, 1.0)));
    float wL = ampL / peak;

    float Weight = 1.0 + 4.0 * wL;
    vec4 pix = (HOOKED_texOff(vec2(0.0, -1.0)) + HOOKED_texOff(vec2(-1.0, 0.0)) +
                HOOKED_texOff(vec2(1.0, 0.0)) + HOOKED_texOff(vec2(0.0, 1.0))) * wL + e_rgba;
#if (CAS_GO_SLOWER == 1)
    pix /= Weight;
#else
    pix *= APrxMedRcpF1(Weight);
#endif
    return clamp(pix, 0.0, 1.0);
}
