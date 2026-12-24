#version 450
#extension GL_GOOGLE_include_directive : require
// Touch-control circles and pixel-space anti-aliased FPS/frametime capsule over the picture.
// Blend mode is (ONE, SRC_ALPHA): out = under * color.a + color.rgb, keeping target alpha.
#include "overlay.glsl"
layout(location = 0) in vec2 up;
layout(location = 1) flat in int index;
layout(location = 0) out vec4 color;

float glyph(uint g, vec2 q) {
    if (g == 0u || g >= 32u || q.x < 0.0 || q.y < 0.0 || q.x >= 5.0 || q.y >= 7.0) return 0.0;
    uint f = g * 7u + uint(q.y);
    uint row = ov.font[f >> 2u][f & 3u];
    return float((row >> (4u - uint(q.x))) & 1u);
}

float label(uint g1, uint g2, vec2 q) {
    return max(glyph(g1, q), glyph(g2, q - vec2(6.0, 0.0)));
}

uint fps_char_at(uint i) {
    return ov.fps_chars[i >> 2u][i & 3u];
}

float sd_box(vec2 pt, vec2 b) {
    vec2 q = abs(pt) - b;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0);
}

float mul = 1.0;
vec3 add = vec3(0.0);
void mix_to(vec3 v, float t) { mul *= 1.0 - t; add = add * (1.0 - t) + v * t; }

void main() {
    vec4 s = ov.shape[index];
    if (s.z < 0.0) {
        vec2 px = up * ov.fps_meta.xy;
        float d = sd_box(px - ov.fps_rect.xy, ov.fps_rect.zw);
        if (d > 0.5) discard;
        float fill_cov = smoothstep(0.5, -0.5, d);

        // Sharp-cornered dark translucent rectangle (#101318 @ 0.78) + crisp 1.5px subtle border
        mix_to(vec3(0.063, 0.075, 0.094), 0.78 * fill_cov);
        float border_cov = smoothstep(1.5, 0.5, abs(d));
        mix_to(vec3(1.0), 0.26 * border_cov);

        float scale = ov.fps_meta.z;
        uint count = min(uint(ov.fps_text.z + 0.5), 24u);
        uint packed = uint(ov.fps_text.w + 0.5);
        uint fps_end = packed & 31u;
        uint ms_end = packed >> 5u;
        int st = int(ov.fps_meta.w + 0.5);
        vec3 fps_col = st == 0 ? vec3(0.400, 0.733, 0.416)   // #66BB6A
                     : st == 1 ? vec3(1.000, 0.792, 0.157)   // #FFCA28
                               : vec3(0.937, 0.325, 0.314);  // #EF5350

        // Crisp integer-scaled 5x7 bitmap glyphs ("35 FPS  28.6ms  907M")
        float tx = (px.x - ov.fps_text.x) / scale;
        float ty = (px.y - ov.fps_text.y) / scale;
        if (tx >= 0.0 && ty >= 0.0 && ty < 7.0) {
            uint ci = uint(floor(tx / 6.0));
            if (ci < count) {
                uint g = fps_char_at(ci);
                if (g < 32u) {
                    vec2 gq = vec2(tx - float(ci * 6u), ty);
                    float gcov = glyph(g, gq);
                    if (gcov > 0.0) {
                        vec3 tcol = ci < fps_end ? fps_col
                                  : ci < ms_end  ? vec3(0.925, 0.937, 0.945)  // #ECEFF1 white
                                                 : vec3(0.690, 0.745, 0.773); // #B0BEC5 muted gray
                        mix_to(tcol, gcov * 0.96);
                    }
                }
            }
        }
        color = vec4(add, mul);
        return;
    }

    float id = floor(s.w * 0.25);
    float a = s.w - id * 4.0;
    vec2 v = vec2((up.x - s.x) * p.off.w, up.y - s.y);
    float d = length(v);
    if (d < s.z) {
        mix_to(vec3(1.0), a);
        uint g1 = uint(id) & 31u, g2 = uint(id) >> 5u;
        if (g1 != 0u) {
            vec2 q = v / (s.z * 0.1) + vec2(g2 != 0u ? 5.5 : 2.5, 3.5);
            float k = a > 0.0 ? min(1.0, a * 3.5) : 1.0;
            mix_to(vec3(0.0), 0.6 * k * label(g1, g2, q - vec2(0.35)));
            mix_to(vec3(1.0), k * label(g1, g2, q));
        }
    } else if (d < s.z + 0.005) {
        mix_to(vec3(1.0), min(1.0, a * 3.0));
    } else {
        discard;
    }
    color = vec4(add, mul);
}
