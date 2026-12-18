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

float sd_round_box(vec2 pt, vec2 b, float r) {
    vec2 q = abs(pt) - b + vec2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float mul = 1.0;
vec3 add = vec3(0.0);
void mix_to(vec3 v, float t) { mul *= 1.0 - t; add = add * (1.0 - t) + v * t; }

void main() {
    vec4 s = ov.shape[index];
    if (s.z < 0.0) {
        vec2 px = up * ov.fps_meta.xy;
        float radius = ov.fps_rect.w;
        float d = sd_round_box(px - ov.fps_rect.xy, ov.fps_rect.zw, radius);
        float fill_cov = smoothstep(0.5, -0.5, d);
        if (fill_cov <= 0.001) discard;

        // #111415 dark slate translucent fill + ultra-subtle 1px hairline border
        mix_to(vec3(0.067, 0.078, 0.082), 0.75 * fill_cov);
        float border_cov = smoothstep(1.0, 0.0, abs(d));
        mix_to(vec3(1.0), 0.09 * border_cov);

        float scale = ov.fps_meta.z;
        // Status dot on the left of the text
        float dot_r = max(2.5, scale * 1.1);
        float dot_cx = ov.fps_text.x - scale * 4.0 - dot_r;
        float dot_cy = ov.fps_rect.y;
        float dot_d = length(px - vec2(dot_cx, dot_cy)) - dot_r;
        float dot_cov = smoothstep(0.6, -0.6, dot_d);
        if (dot_cov > 0.0) {
            int st = int(ov.fps_meta.w + 0.5);
            vec3 dot_col = st == 0 ? vec3(0.290, 0.871, 0.502)   // #4ADE80
                         : st == 1 ? vec3(0.984, 0.749, 0.141)   // #FBBF24
                                   : vec3(0.973, 0.443, 0.443);  // #F87171
            mix_to(dot_col, dot_cov * 0.95);
        }

        // Crisp integer-scaled 5x7 bitmap glyphs
        uint count = min(uint(ov.fps_text.z + 0.5), 16u);
        uint bright_n = uint(ov.fps_text.w + 0.5);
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
                        vec3 tcol = ci < bright_n ? vec3(0.945, 0.961, 0.976) : vec3(0.796, 0.835, 0.878);
                        float ta = ci < bright_n ? 0.95 : 0.78;
                        mix_to(tcol, gcov * ta);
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
