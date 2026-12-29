#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

// A body with bones in it. The skin is bent here, on the graphics card, and not one corner at a time by the game.

in vec3 Position;
in vec2 UV0;
in vec3 Normal;
in vec4 Bone;
in vec4 Weight;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform mat4 Bones[32];
uniform vec4 Tint;
uniform vec4 Lamp; // where on the light's picture, and where on the overlay's
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform int FogShape;

out float far;
out vec4 tint;
out vec4 lamp;
out vec4 overlay;
out vec2 uv;

void main() {
    mat4 b = Bones[int(Bone.x + 0.5)] * Weight.x + Bones[int(Bone.y + 0.5)] * Weight.y + Bones[int(Bone.z + 0.5)] * Weight.z;
    vec4 p = ModelViewMat * vec4((b * vec4(Position, 1.0)).xyz / 16.0, 1.0);
    vec3 n = normalize(mat3(ModelViewMat) * (mat3(b) * Normal));
    gl_Position = ProjMat * p;
    far = fog_distance(mat4(1.0), IViewRotMat * p.xyz, FogShape);
    tint = minecraft_mix_light(Light0_Direction, Light1_Direction, n, Tint);
    lamp = texelFetch(Sampler2, ivec2(Lamp.xy) / 16, 0);
    overlay = texelFetch(Sampler1, ivec2(Lamp.zw), 0);
    uv = UV0;
}
