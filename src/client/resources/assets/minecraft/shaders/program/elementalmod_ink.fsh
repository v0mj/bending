#version 150

// Bending: the world as a picture painted with ink on paper.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Strength;

in vec2 texCoord;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float light(vec2 at) {
    return dot(texture(DiffuseSampler, at).rgb, vec3(0.299, 0.587, 0.114));
}

// In blocks, near enough for the near plane of the game.
float far(vec2 at) {
    float depth = texture(DepthSampler, at).r;
    return 0.05 / max(1.0 - depth, 0.00006);
}

void main() {
    vec3 before = texture(DiffuseSampler, texCoord).rgb;
    // Pixels of the picture, about as large as those of the blocks.
    float grain = max(1.0, floor(InSize.y / 360.0));
    vec2 texel = grain / InSize;
    vec2 cell = floor(texCoord * InSize / grain);
    vec2 at = texCoord;

    float distance = far(at);
    float left = far(at - vec2(texel.x, 0.0));
    float right = far(at + vec2(texel.x, 0.0));
    float low = far(at - vec2(0.0, texel.y));
    float high = far(at + vec2(0.0, texel.y));
    // Against the middle of both sides, or every floor would be one large edge.
    float bend = abs(left + right - 2.0 * distance) + abs(low + high - 2.0 * distance);
    float outline = smoothstep(0.05, 0.16, bend / max(distance, 1.0));

    float middle = light(at);
    float change = abs(light(at + vec2(texel.x, 0.0)) - light(at - vec2(texel.x, 0.0))) + abs(light(at + vec2(0.0, texel.y)) - light(at - vec2(0.0, texel.y)));
    float hatch = smoothstep(0.10, 0.34, change) * 0.55;

    // A few tones of ink, with an uneven border between them.
    float wet = noise(cell * 0.045) * 0.6 + noise(cell * 0.16) * 0.4;
    float tone = pow(clamp(middle * 1.35, 0.0, 1.0), 0.62);
    tone = floor(tone * 5.0 + 0.35 + 0.5 * (wet - 0.5)) / 5.0;
    tone = mix(tone, 1.0, 0.22);

    vec3 ink = vec3(0.075, 0.07, 0.095);
    vec3 paper = vec3(0.955, 0.92, 0.84) * (0.965 + 0.035 * hash(cell)) - 0.03 * noise(cell * 0.02);
    vec3 picture = mix(ink, paper, clamp(tone, 0.0, 1.0));
    picture = mix(picture, ink, max(outline, hatch) * (1.0 - smoothstep(20.0, 70.0, distance) * 0.7));

    // Far away there is only mist.
    float mist = smoothstep(14.0, 95.0, distance + 14.0 * (wet - 0.5)) * 0.93;
    picture = mix(picture, paper, mist);

    // Bent ink stays black.
    picture = mix(picture, ink, 1.0 - smoothstep(0.025, 0.06, length(before - vec3(0.086, 0.082, 0.114))));

    // The seal and everything else in its red stays as it is.
    float red = smoothstep(0.18, 0.34, before.r - max(before.g, before.b) * 1.15);
    picture = mix(picture, mix(before, vec3(0.80, 0.20, 0.12), 0.5), red);

    // It soaks in from many places at once.
    float soaked = noise(cell * 0.022) * 0.65 + noise(cell * 0.09) * 0.25 + 0.1 * hash(cell);
    float share = smoothstep(soaked - 0.06, soaked + 0.06, Strength * 1.14 - 0.06);
    float edge = share * (1.0 - share) * 4.0;
    vec3 result = mix(before, picture, share);
    fragColor = vec4(mix(result, ink, edge * 0.75), 1.0);
}
