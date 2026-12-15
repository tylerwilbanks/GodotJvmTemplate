shader_type canvas_item;
render_mode unshaded;

uniform float progress : hint_range(0.0, 1.0) = 0.0;
uniform bool revealing = false;

void fragment() {
    // Pixel-space slope keeps the edge angle stable as the viewport changes aspect ratio.
    vec2 viewport_size = 1.0 / SCREEN_PIXEL_SIZE;
    float slant = 0.35 * viewport_size.y / viewport_size.x;
    float position = (SCREEN_UV.x + SCREEN_UV.y * slant) / (1.0 + slant);
    float softness = 0.012;
    float edge = mix(-softness, 1.0 + softness, progress);
    float covered = 1.0 - smoothstep(edge - softness, edge + softness, position);
    COLOR = vec4(vec3(0.0), revealing ? 1.0 - covered : covered);
}
