#version 150

#moj_import <fog.glsl>

// Polished metal. It mirrors a sky, a horizon and the ground, so it changes as it or you turn; what's engraved in the picture stands out and catches the light.

uniform sampler2D Sampler0;
uniform mat3 IViewRotMat;
uniform vec4 ColorModulator;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float far;
in vec4 tint;
in vec4 lamp;
in vec4 overlay;
in vec2 uv;
in vec3 place;
in vec3 facing;

out vec4 fragColor;

float high(vec2 at) {
    return dot(texture(Sampler0, at, 0.8).rgb, vec3(0.3, 0.5, 0.2));
}

vec3 around(vec3 r) {
    vec3 sky = mix(vec3(0.50, 0.57, 0.68), vec3(0.98, 1.0, 1.04), smoothstep(0.0, 0.75, r.y));
    vec3 land = mix(vec3(0.40, 0.37, 0.35), vec3(0.14, 0.14, 0.16), smoothstep(0.0, 0.7, -r.y));
    vec3 c = mix(land, sky, smoothstep(-0.10, 0.12, r.y));
    float a = atan(r.z, r.x), level = 1.0 - smoothstep(0.35, 0.95, abs(r.y - 0.15));
    c += vec3(0.75, 0.78, 0.82) * pow(max(0.0, cos(a * 1.5 + 0.7)), 10.0) * level; // tall bright windows, all the way round
    c += vec3(0.42, 0.40, 0.38) * pow(max(0.0, cos(a * 2.5 - 1.1)), 22.0) * level;
    return c;
}

void main() {
    vec4 skin = texture(Sampler0, uv);
    float alpha = skin.a * tint.a * ColorModulator.a;
    if (alpha < 0.02) {
        discard;
    }
    vec3 n = normalize(facing), eye = normalize(place);
    // what's cut into the picture is cut into the metal
    vec3 px = dFdx(place), py = dFdy(place);
    vec2 ux = dFdx(uv), uy = dFdy(uv);
    float h = high(uv), hx = high(uv + ux) - h, hy = high(uv + uy) - h;
    vec3 cx = cross(py, n), cy = cross(n, px);
    float det = dot(px, cx);
    float deep = 0.006 * length(px) / max(length(ux), 1e-7);
    vec3 slope = sign(det) * (hx * cx + hy * cy) * deep;
    slope /= 1.0 + 2.2 * length(slope) / max(abs(det), 1e-12); // however steep it is, it never tears the shine apart
    vec3 bent = abs(det) * n - slope;
    n = dot(bent, bent) > 1e-24 ? normalize(bent) : n;

    vec3 world = IViewRotMat * reflect(eye, n);
    vec3 color = skin.rgb * tint.rgb * ColorModulator.rgb;
    float edge = pow(1.0 - clamp(dot(-eye, n), 0.0, 1.0), 4.0);
    float day = min(1.0, 0.45 + 0.6 * (max(0.0, dot(n, Light0_Direction)) + max(0.0, dot(n, Light1_Direction))));
    vec3 half0 = normalize(Light0_Direction - eye), half1 = normalize(Light1_Direction - eye);
    float star = pow(max(0.0, dot(n, half0)), 70.0) + 0.6 * pow(max(0.0, dot(n, half1)), 70.0);
    vec3 mirror = mix(color * 1.12, vec3(1.0), 0.45 * edge);
    vec3 c = color * day * 0.32 + around(world) * mirror * 0.88 + mix(color, vec3(1.0), 0.6) * star;
    c = mix(overlay.rgb, c, overlay.a) * lamp.rgb;
    fragColor = linear_fog(vec4(c, alpha), far, FogStart, FogEnd, FogColor);
}
