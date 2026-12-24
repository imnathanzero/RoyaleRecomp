// The touch controls and optional FPS/frametime pill over the picture (platform_android_input.cpp, touch_layout.cpp,
// nvn_present.cpp), drawn by overlay.vert and overlay.frag after the picture pass: up to 32 entries.
// - Normal entry (shape[i].z >= 0): circle in upright uv (x, y, radius in target heights, alpha + 4 * label).
// - FPS pill sentinel (shape[i].z < 0): rounded pill in upright swapchain pixel coordinates.
// `font` holds 32 glyphs of 7 rows (nvn_present.cpp kFont), four rows per uvec4 (32 * 7 = 224 = 56 * 4).
layout(push_constant) uniform P {
    vec4 rot;   // mat2 columns (x, y) (z, w): host uv -> upright uv
    vec4 off;   // xy: rot offset; w: target width / height (upright)
    vec4 box;
    vec4 crop;
} p;
layout(set = 0, binding = 1) uniform Overlay {
    vec4 shape[32];
    uvec4 font[56];
    vec4 fps_rect;       // xy = center (upright px), zw = half-size (upright px)
    vec4 fps_meta;       // xy = upright target (w, h) px, z = int glyph scale (px), w = fps state (0=ok, 1=warn, 2=drop)
    vec4 fps_text;       // x = text left (px), y = text top (px), z = char count, w = fps_end + ms_end * 32
    uvec4 fps_chars[6];  // [0..23] glyph indices (0..31, 255=space)
} ov;
