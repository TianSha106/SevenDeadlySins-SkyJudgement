#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 base = texture(DiffuseSampler, texCoord).rgb;
    float luminance = dot(base, vec3(0.299, 0.587, 0.114));

    // Black-red duotone: light -> red, dark -> black.
    vec3 black = vec3(0.02, 0.0, 0.0);
    vec3 red = vec3(0.80, 0.04, 0.03);
    vec3 duotone = mix(black, red, smoothstep(0.05, 0.85, luminance));

    // Blend with the original scene instead of replacing it outright.
    // Previously the sky branch painted the whole far plane solid red, which
    // flooded the screen and hid everything; keeping most of the base image
    // keeps blocks, mobs and the sky readable under the black-red tint.
    fragColor = vec4(mix(base, duotone, 0.45), 1.0);
}
