#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float Own;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float far;
in vec4 tint;
in vec4 lamp;
in vec4 overlay;
in vec2 uv;

out vec4 fragColor;

void main() {
    vec4 c = texture(Sampler0, uv);
    if (c.a < 0.1) {
        discard;
    }
    c *= tint * ColorModulator;
    if (Own < 0.5) {
        c.rgb = mix(overlay.rgb, c.rgb, overlay.a);
        c *= lamp;
        fragColor = linear_fog(c, far, FogStart, FogEnd, FogColor);
    } else {
        fragColor = c * linear_fog_fade(far, FogStart, FogEnd);
    }
}
