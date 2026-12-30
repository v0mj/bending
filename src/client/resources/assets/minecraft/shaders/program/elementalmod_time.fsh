#version 150

// Bending: the world while time stands still, or runs backward.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Strength;
uniform float Warp;

in vec2 texCoord;

out vec4 fragColor;

// In blocks, near enough for the near plane of the game.
float far(vec2 at) {
    return 0.05 / max(1.0 - texture(DepthSampler, at).r, 0.00006);
}

void main() {
    vec2 out1 = texCoord - 0.5;
    vec3 color = texture(DiffuseSampler, texCoord).rgb;
    if (Warp > 0.0) {
        // Everything is pulled toward the middle, as if the view went backward.
        vec3 sum = vec3(0.0);
        for (int i = 0; i < 12; i++) {
            float back = 1.0 - Warp * 0.22 * float(i) / 11.0 * smoothstep(0.08, 0.7, length(out1));
            sum += texture(DiffuseSampler, 0.5 + out1 * back).rgb;
        }
        color = sum / 12.0;
        float old = dot(color, vec3(0.299, 0.587, 0.114));
        color = mix(color, vec3(1.08, 0.86, 0.56) * old, 0.6 * Warp);
        color += vec3(0.35, 0.22, 0.06) * Warp * smoothstep(0.35, 0.85, length(out1));
    }
    // The wave takes the colors away from near to far.
    float distance = far(texCoord);
    float front = pow(Strength, 1.6) * 70.0;
    float share = Strength >= 1.0 ? 1.0 : clamp((front - distance) / 3.0, 0.0, 1.0);
    float edge = Strength >= 1.0 ? 0.0 : exp(-abs(front - distance) * 0.45) * step(0.01, Strength) * (1.0 - Strength);
    float light = dot(color, vec3(0.299, 0.587, 0.114));
    // Gold is time itself, and goes on shining.
    float gold = smoothstep(0.26, 0.42, color.r - color.b) * smoothstep(0.45, 0.6, color.r) * step(color.b, color.g) * smoothstep(-0.02, 0.06, color.r - color.g);
    vec3 still = vec3(0.86, 0.95, 1.06) * (smoothstep(-0.05, 1.05, light) * 0.94 + 0.015);
    still *= 1.0 - 0.45 * smoothstep(0.35, 0.8, length(out1));
    color = mix(color, mix(still, color, gold), share);
    color += vec3(1.0, 0.74, 0.32) * edge * 0.9;
    fragColor = vec4(color, 1.0);
}
