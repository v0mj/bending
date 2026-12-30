#version 150

// Bending: the world in the eyes of somebody who is a shadow.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Strength;
uniform float Time;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 middle = texCoord - 0.5;
    float turn = Time * 6.2831853;
    float angle = atan(middle.y, middle.x);
    // The dark creeps in from the edges and never holds still.
    float wave = 0.035 * sin(angle * 5.0 + turn) + 0.025 * sin(angle * 9.0 - turn * 2.0) + 0.02 * sin(angle * 14.0 + turn * 3.0);
    vec3 color = texture(DiffuseSampler, texCoord).rgb;
    float light = dot(color, vec3(0.299, 0.587, 0.114));
    vec3 dusk = mix(vec3(0.035, 0.015, 0.075), vec3(0.80, 0.70, 1.0), pow(light, 0.9));
    vec3 seen = mix(color, dusk, 0.72);
    float dark = smoothstep(0.36, 0.72, length(middle * vec2(1.0, 0.9)) + wave);
    seen = mix(seen, vec3(0.03, 0.012, 0.06), dark * 0.92);
    seen += vec3(0.30, 0.12, 0.62) * dark * (1.0 - dark) * 0.7;
    fragColor = vec4(mix(color, seen, Strength), 1.0);
}
