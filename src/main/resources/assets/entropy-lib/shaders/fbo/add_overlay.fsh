#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 texColor = texture(Sampler0, texCoord0);
    vec4 overlayColor = texture(Sampler1, texCoord0) * vertexColor;

    vec4 color = mix(texColor, overlayColor, overlayColor.a);

    fragColor = color;
}