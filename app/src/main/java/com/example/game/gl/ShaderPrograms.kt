package com.example.game.gl

import android.opengl.GLES30
import android.util.Log

/**
 * Compiles and links GLSL ES 3.0 shaders implementing:
 *  - Sun directional depth shadow pass
 *  - HDRI equirectangular sky dome with dynamic solar radiance
 *  - Real vertex displacement-mapped terrain with finite-difference normal reconstruction & PCF shadows
 *  - Cook-Torrance GGX PBR shader with HDRI environment reflections, clearcoat, shadows, and emissive lights
 *  - Soft billboard particle shader for diesel smoke, soil dust, and water spray
 */
object ShaderPrograms {
    private const val TAG = "NH007_Shaders"

    fun compileProgram(vertexSrc: String, fragmentSrc: String, label: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc, "$label VS")
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc, "$label FS")
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vs)
        GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error ($label): ${GLES30.glGetProgramInfoLog(program)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String, label: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($label): ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    // =========================================================================
    // 1. SHADOW DEPTH SHADER
    // =========================================================================
    const val SHADOW_VERTEX = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPosition;
uniform mat4 uLightMVP;
void main() {
    gl_Position = uLightMVP * vec4(aPosition, 1.0);
}
"""
    const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
void main() {
}
"""

    // =========================================================================
    // 2. HDRI EQUIRECTANGULAR SKY DOME SHADER
    // =========================================================================
    const val SKY_VERTEX = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPosition;
uniform mat4 uVPNoTrans;
out vec3 vDir;
void main() {
    vDir = aPosition;
    vec4 pos = uVPNoTrans * vec4(aPosition, 1.0);
    gl_Position = pos.xyww;
}
"""
    const val SKY_FRAGMENT = """#version 300 es
precision highp float;
in vec3 vDir;
uniform sampler2D uHdriMap;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyTint;
uniform vec3 uFogColor;
uniform float uExposure;
out vec4 fragColor;

vec2 dirToEquirect(vec3 d) {
    float phi = atan(d.z, d.x);
    float u = phi / (2.0 * 3.14159265) + 0.5;
    // Map upper hemisphere smoothly onto our wide horizon sky photo
    float v = clamp(1.0 - (d.y * 0.85 + 0.14), 0.01, 0.99);
    return vec2(u, v);
}

vec3 acesToneMap(vec3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec3 dir = normalize(vDir);
    vec2 uv = dirToEquirect(dir);
    // Mirror horizontally on seam to stay perfectly seamless
    float mirrorU = abs(fract(uv.x * 0.5 + 0.25) * 2.0 - 1.0);
    vec3 skySample = texture(uHdriMap, vec2(mirrorU, uv.y)).rgb;
    // Convert sRGB to linear for HDR lighting curve
    vec3 linearSky = pow(max(skySample, vec3(0.0)), vec3(2.2)) * uSkyTint * 1.45;

    // Horizon haze blend below eye level
    float horizonBlend = smoothstep(0.08, -0.06, dir.y);
    linearSky = mix(linearSky, pow(uFogColor, vec3(2.2)) * 1.15, horizonBlend);

    // Real HDR sun disc + warm Mie scattering glow
    float sunDot = max(dot(dir, normalize(uSunDir)), 0.0);
    float sunDisc = smoothstep(0.9985, 0.9996, sunDot) * 14.0;
    float sunGlow = pow(sunDot, 42.0) * 1.65 + pow(sunDot, 6.0) * 0.28;
    linearSky += uSunColor * (sunDisc + sunGlow);

    vec3 mapped = acesToneMap(linearSky * uExposure);
    vec3 srgb = pow(mapped, vec3(1.0 / 2.2));
    fragColor = vec4(srgb, 1.0);
}
"""

    // =========================================================================
    // 3. DISPLACEMENT-MAPPED PBR TERRAIN SHADER
    // =========================================================================
    const val TERRAIN_VERTEX = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aTexCoord;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform mat4 uLightSpace;
uniform sampler2D uDisplacementMap;
uniform float uWorldSize;
uniform float uFieldHalfSize;
uniform float uDispScale;

out vec3 vWorldPos;
out vec2 vWorldXZ;
out vec2 vFieldUV;
out vec2 vTileUV;
out vec4 vLightSpacePos;
out float vHeight;
out vec3 vBaseNormal;

float sampleDispHeight(vec2 fieldUv) {
    float d = texture(uDisplacementMap, clamp(fieldUv, 0.002, 0.998)).r;
    return (d - 0.5) * uDispScale;
}

void main() {
    vec4 worldBase = uModel * vec4(aPosition, 1.0);
    vec2 fieldUv = (worldBase.xz / (uFieldHalfSize * 2.0)) + 0.5;
    bool insideField = fieldUv.x >= 0.0 && fieldUv.x <= 1.0 && fieldUv.y >= 0.0 && fieldUv.y <= 1.0;

    // TRUE VERTEX DISPLACEMENT MAPPING from live furrow heightmap
    float dispY = 0.0;
    vec3 normalOut = vec3(0.0, 1.0, 0.0);
    if (insideField) {
        dispY = sampleDispHeight(fieldUv);
        float eps = 1.0 / 256.0;
        float hL = sampleDispHeight(fieldUv + vec2(-eps, 0.0));
        float hR = sampleDispHeight(fieldUv + vec2( eps, 0.0));
        float hD = sampleDispHeight(fieldUv + vec2(0.0, -eps));
        float hU = sampleDispHeight(fieldUv + vec2(0.0,  eps));
        float stepWorld = (uFieldHalfSize * 2.0) * eps;
        normalOut = normalize(vec3(hL - hR, stepWorld * 2.0, hD - hU));
    }

    // Subtle rolling natural border bund ('mend') around the main agricultural field
    vec2 distEdge = abs(worldBase.xz);
    float edgeX = smoothstep(uFieldHalfSize - 1.2, uFieldHalfSize + 0.3, distEdge.x) *
                  smoothstep(uFieldHalfSize + 2.6, uFieldHalfSize + 0.9, distEdge.x);
    float edgeZ = smoothstep(uFieldHalfSize - 1.2, uFieldHalfSize + 0.3, distEdge.y) *
                  smoothstep(uFieldHalfSize + 2.6, uFieldHalfSize + 0.9, distEdge.y);
    float onBundX = edgeX * step(distEdge.y, uFieldHalfSize + 2.5);
    float onBundZ = edgeZ * step(distEdge.x, uFieldHalfSize + 2.5);
    float bundHeight = max(onBundX, onBundZ) * 0.24;

    // Gentle distant rolling terrain outside the flat farm plot
    float farFactor = smoothstep(uFieldHalfSize + 10.0, uWorldSize * 0.55, max(distEdge.x, distEdge.y));
    float hills = (sin(worldBase.x * 0.045) * cos(worldBase.z * 0.038) * 1.4 +
                   sin(worldBase.x * 0.09 + worldBase.z * 0.06) * 0.55) * farFactor;

    worldBase.y += dispY + bundHeight + hills;

    vWorldPos = worldBase.xyz;
    vWorldXZ = worldBase.xz;
    vFieldUV = fieldUv;
    vTileUV = worldBase.xz * 0.22;
    vLightSpacePos = uLightSpace * worldBase;
    vHeight = worldBase.y;
    vBaseNormal = normalOut;

    gl_Position = uViewProj * worldBase;
}
"""

    const val TERRAIN_FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec2 vWorldXZ;
in vec2 vFieldUV;
in vec2 vTileUV;
in vec4 vLightSpacePos;
in float vHeight;
in vec3 vBaseNormal;

uniform sampler2D uSoilTex;
uniform sampler2D uGrassTex;
uniform sampler2D uDisplacementMap;
uniform sampler2D uStateMap;
uniform sampler2D uHdriMap;
uniform sampler2D uShadowMap;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform float uSunIntensity;
uniform vec3 uFogColor;
uniform float uExposure;
uniform float uAmbientStrength;
uniform float uFieldHalfSize;
uniform int uHeadlightsOn;
uniform vec3 uHeadlightPos;
uniform vec3 uHeadlightDir;
uniform float uDispScale;

out vec4 fragColor;

const float PI = 3.14159265359;

vec3 acesToneMap(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

float calcShadow(vec4 lightSpacePos, vec3 normal, vec3 lightDir) {
    vec3 proj = lightSpacePos.xyz / lightSpacePos.w;
    proj = proj * 0.5 + 0.5;
    if (proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0 || proj.z > 1.0) {
        return 1.0;
    }
    float bias = max(0.0022 * (1.0 - dot(normal, lightDir)), 0.0007);
    vec2 texelSize = 1.0 / vec2(textureSize(uShadowMap, 0));
    float shadow = 0.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy).r) ? 0.25 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texelSize.x, 0.0)).r) ? 0.25 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texelSize.x, 0.0)).r) ? 0.25 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(0.0,  texelSize.y)).r) ? 0.25 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(0.0, -texelSize.y)).r) ? 0.25 : 1.0;
    return shadow * 0.2;
}

vec3 sampleEnv(vec3 R) {
    float phi = atan(R.z, R.x);
    float u = abs(fract((phi / (2.0 * PI) + 0.5) * 0.5 + 0.25) * 2.0 - 1.0);
    float v = clamp(1.0 - (R.y * 0.8 + 0.16), 0.02, 0.98);
    return pow(max(texture(uHdriMap, vec2(u, v)).rgb, vec3(0.0)), vec3(2.2));
}

void main() {
    vec2 absXZ = abs(vWorldXZ);
    float maxEdge = max(absXZ.x, absXZ.y);

    // Smooth blend mask for central agricultural soil plot
    float fieldMask = 1.0 - smoothstep(uFieldHalfSize - 1.4, uFieldHalfSize + 0.35, maxEdge);

    // Dirt farm track running along staging yard (z in [fieldHalf+2, fieldHalf+14])
    float trackZ = smoothstep(uFieldHalfSize + 1.0, uFieldHalfSize + 3.0, vWorldXZ.y) *
                   (1.0 - smoothstep(uFieldHalfSize + 14.0, uFieldHalfSize + 18.0, vWorldXZ.y));
    float trackX = 1.0 - smoothstep(26.0, 32.0, abs(vWorldXZ.x));
    float entryPath = (1.0 - smoothstep(2.4, 3.8, abs(vWorldXZ.x))) *
                      smoothstep(uFieldHalfSize - 2.0, uFieldHalfSize + 0.5, vWorldXZ.y) *
                      (1.0 - smoothstep(uFieldHalfSize + 15.0, uFieldHalfSize + 17.5, vWorldXZ.y));
    float dirtTrackMask = clamp(max(trackZ * trackX * 0.88, entryPath), 0.0, 1.0);

    // High-res dual-octave texture sampling to prevent visible tiling
    vec3 soilTexA = texture(uSoilTex, vTileUV * 1.45).rgb;
    vec3 soilTexB = texture(uSoilTex, vTileUV * 0.37 + vec2(0.31, 0.71)).rgb;
    vec3 soilLinear = pow(mix(soilTexA, soilTexB, 0.42), vec3(2.2));

    vec3 grassTexA = texture(uGrassTex, vTileUV * 1.25).rgb;
    vec3 grassTexB = texture(uGrassTex, vTileUV * 0.28 + vec2(0.17, 0.53)).rgb;
    vec3 grassLinear = pow(mix(grassTexA, grassTexB, 0.48), vec3(2.2));

    // Dynamic field state: R = tilled/rotavated, G = deep ploughed, B = wet/watered
    vec3 state = vec3(0.0);
    float dispVal = 0.5;
    vec3 furrowNorm = vBaseNormal;
    if (fieldMask > 0.01) {
        vec2 fuv = clamp(vFieldUV, 0.002, 0.998);
        state = texture(uStateMap, fuv).rgb;
        dispVal = texture(uDisplacementMap, fuv).r;
        // Detail normal from displacement map texels for crisp micro-furrows!
        float eps = 1.0 / 256.0;
        float hL = texture(uDisplacementMap, clamp(fuv + vec2(-eps, 0.0), 0.0, 1.0)).r;
        float hR = texture(uDisplacementMap, clamp(fuv + vec2( eps, 0.0), 0.0, 1.0)).r;
        float hD = texture(uDisplacementMap, clamp(fuv + vec2(0.0, -eps), 0.0, 1.0)).r;
        float hU = texture(uDisplacementMap, clamp(fuv + vec2(0.0,  eps), 0.0, 1.0)).r;
        furrowNorm = normalize(vec3((hL - hR) * (uDispScale * 18.0), 1.0, (hD - hU) * (uDispScale * 18.0)));
    }

    // Subtle natural soil ridges + micro normal detail from albedo luminance
    float soilLum = dot(soilLinear, vec3(0.3, 0.59, 0.11));
    float dLumX = dFdx(soilLum) * 1.4;
    float dLumY = dFdy(soilLum) * 1.4;
    vec3 N = normalize(furrowNorm + vec3(-dLumX, 0.0, -dLumY) * 0.45);

    // Rich darkening progression: dry soil -> rotavated tilth -> deep ploughed -> wet watered mud
    vec3 drySoil = soilLinear * vec3(1.12, 1.00, 0.88);
    vec3 tilledSoil = soilLinear * vec3(0.68, 0.55, 0.43);
    vec3 ploughedSoil = soilLinear * vec3(0.46, 0.35, 0.25);
    vec3 fieldAlbedo = mix(drySoil, tilledSoil, state.r);
    fieldAlbedo = mix(fieldAlbedo, ploughedSoil, state.g);

    // Wet irrigation darkening + dramatic roughness drop
    float wetness = state.b;
    fieldAlbedo = mix(fieldAlbedo, fieldAlbedo * vec3(0.40, 0.37, 0.34), wetness * 0.88);

    // Subtle cavity ambient occlusion inside deep displaced furrows
    float furrowAO = clamp(0.68 + (dispVal * 0.65), 0.58, 1.08);
    fieldAlbedo *= furrowAO;

    // Combine field soil, dirt track, and green grass plains
    vec3 dirtTrackColor = soilLinear * vec3(0.95, 0.82, 0.66);
    vec3 outerColor = mix(grassLinear * vec3(0.86, 0.94, 0.72), dirtTrackColor, dirtTrackMask);
    vec3 albedo = mix(outerColor, fieldAlbedo, fieldMask);

    // Roughness: wet soil is glossy (~0.22), tilled soil is matte (~0.92), grass (~0.88)
    float roughness = mix(0.88, mix(0.92, 0.20, wetness), fieldMask);

    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);
    vec3 H = normalize(V + L);

    float NdotL = max(dot(N, L), 0.0);
    float NdotV = max(dot(N, V), 0.001);
    float NdotH = max(dot(N, H), 0.0);

    // Cook-Torrance specular (especially stunning on wet irrigated soil!)
    float a = roughness * roughness;
    float a2 = a * a;
    float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
    float D = a2 / (PI * denom * denom + 0.0001);
    float F0 = mix(0.03, 0.09, wetness * fieldMask);
    float F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);
    float spec = (D * F) * 0.35;

    float shadow = calcShadow(vLightSpacePos, N, L);
    vec3 direct = (albedo / PI + vec3(spec)) * uSunColor * uSunIntensity * NdotL * shadow;

    // Hemisphere + HDRI ambient + wet sky reflection
    vec3 envRefl = sampleEnv(reflect(-V, N));
    vec3 ambient = albedo * mix(vec3(0.18, 0.16, 0.13), vec3(0.42, 0.50, 0.62), N.y * 0.5 + 0.5) * uAmbientStrength * 2.1;
    ambient += envRefl * (wetness * fieldMask * 0.42) * pow(1.0 - NdotV, 2.2);

    // Tractor headlight ground cone boost
    vec3 headLight = vec3(0.0);
    if (uHeadlightsOn == 1) {
        vec3 toFrag = vWorldPos - uHeadlightPos;
        float dist = length(toFrag);
        if (dist < 28.0 && dist > 0.3) {
            vec3 ld = toFrag / dist;
            float spot = smoothstep(0.68, 0.94, dot(ld, normalize(uHeadlightDir)));
            float atten = 1.0 / (1.0 + 0.06 * dist + 0.015 * dist * dist);
            headLight = albedo * vec3(1.0, 0.94, 0.76) * spot * atten * 6.5;
        }
    }

    vec3 color = direct + ambient + headLight;

    // Smooth atmospheric perspective fog matching HDRI horizon
    float camDist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(camDist * 0.0095, 1.65));
    vec3 fogLinear = pow(uFogColor, vec3(2.2));
    color = mix(color, fogLinear * 1.15, clamp(fogFactor, 0.0, 1.0));

    vec3 mapped = acesToneMap(color * uExposure);
    fragColor = vec4(pow(mapped, vec3(1.0 / 2.2)), 1.0);
}
"""

    // =========================================================================
    // 4. COOK-TORRANCE PBR MESH SHADER WITH HDRI REFLECTIONS & SHADOWS
    // =========================================================================
    const val PBR_VERTEX = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aTexCoord;

uniform mat4 uModel;
uniform mat4 uNormalMat;
uniform mat4 uViewProj;
uniform mat4 uLightSpace;

out vec3 vWorldPos;
out vec3 vWorldNormal;
out vec2 vTexCoord;
out vec4 vLightSpacePos;

void main() {
    vec4 worldPos = uModel * vec4(aPosition, 1.0);
    vWorldPos = worldPos.xyz;
    vWorldNormal = normalize((uNormalMat * vec4(aNormal, 0.0)).xyz);
    vTexCoord = aTexCoord;
    vLightSpacePos = uLightSpace * worldPos;
    gl_Position = uViewProj * worldPos;
}
"""

    const val PBR_FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vWorldNormal;
in vec2 vTexCoord;
in vec4 vLightSpacePos;

uniform vec3 uAlbedo;
uniform float uMetallic;
uniform float uRoughness;
uniform vec3 uEmissive;
uniform float uClearcoat;
uniform float uUseTex;
uniform sampler2D uAlbedoTex;
uniform sampler2D uHdriMap;
uniform sampler2D uShadowMap;
uniform float uAlpha;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform float uSunIntensity;
uniform vec3 uFogColor;
uniform float uExposure;
uniform float uAmbientStrength;

out vec4 fragColor;

const float PI = 3.14159265359;

float distributionGGX(vec3 N, vec3 H, float roughness) {
    float a = roughness * roughness;
    float a2 = a * a;
    float NdotH = max(dot(N, H), 0.0);
    float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
    return a2 / max(PI * denom * denom, 0.0001);
}

float geometrySchlickGGX(float NdotV, float roughness) {
    float r = roughness + 1.0;
    float k = (r * r) / 8.0;
    return NdotV / max(NdotV * (1.0 - k) + k, 0.0001);
}

float geometrySmith(vec3 N, vec3 V, vec3 L, float roughness) {
    return geometrySchlickGGX(max(dot(N, V), 0.0), roughness) *
           geometrySchlickGGX(max(dot(N, L), 0.0), roughness);
}

vec3 fresnelSchlick(float cosTheta, vec3 F0) {
    return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

vec3 sampleHdriEnv(vec3 R, float roughness) {
    float phi = atan(R.z, R.x);
    float u = abs(fract((phi / (2.0 * PI) + 0.5) * 0.5 + 0.25) * 2.0 - 1.0);
    float v = clamp(1.0 - (R.y * 0.8 + 0.16), 0.02, 0.98);
    // Fake prefiltered roughness blur by pulling towards horizon average at high roughness
    vec3 sharp = pow(max(texture(uHdriMap, vec2(u, v)).rgb, vec3(0.0)), vec3(2.2));
    vec3 blurry = mix(vec3(0.24, 0.22, 0.18), vec3(0.50, 0.60, 0.72), clamp(R.y * 0.5 + 0.5, 0.0, 1.0));
    return mix(sharp * 1.4, blurry, clamp(roughness * roughness, 0.0, 0.92));
}

float calcShadow(vec4 lightSpacePos, vec3 normal, vec3 lightDir) {
    vec3 proj = lightSpacePos.xyz / lightSpacePos.w;
    proj = proj * 0.5 + 0.5;
    if (proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0 || proj.z > 1.0) {
        return 1.0;
    }
    float bias = max(0.0028 * (1.0 - dot(normal, lightDir)), 0.0009);
    vec2 texelSize = 1.0 / vec2(textureSize(uShadowMap, 0));
    float shadow = 0.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy).r) ? 0.30 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( texelSize.x, 0.0)).r) ? 0.30 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-texelSize.x, 0.0)).r) ? 0.30 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(0.0,  texelSize.y)).r) ? 0.30 : 1.0;
    shadow += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(0.0, -texelSize.y)).r) ? 0.30 : 1.0;
    return shadow * 0.2;
}

vec3 acesToneMap(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 albedo = uAlbedo;
    float alpha = uAlpha;
    if (uUseTex > 0.5) {
        vec4 tex = texture(uAlbedoTex, vTexCoord);
        albedo = pow(tex.rgb, vec3(2.2)) * uAlbedo;
        alpha *= tex.a;
        if (alpha < 0.12) discard;
    } else {
        albedo = pow(max(uAlbedo, vec3(0.0)), vec3(2.2));
    }

    vec3 N = normalize(vWorldNormal);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);
    vec3 H = normalize(V + L);

    float rough = clamp(uRoughness, 0.05, 1.0);
    vec3 F0 = mix(vec3(0.04), albedo, uMetallic);

    float NDF = distributionGGX(N, H, rough);
    float G = geometrySmith(N, V, L, rough);
    vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);

    vec3 kS = F;
    vec3 kD = (vec3(1.0) - kS) * (1.0 - uMetallic);

    float NdotL = max(dot(N, L), 0.0);
    float NdotV = max(dot(N, V), 0.001);
    vec3 specular = (NDF * G * F) / max(4.0 * NdotV * NdotL, 0.001);

    // Optional clearcoat lobe for glossy New Holland royal blue bonnet paint!
    float coatSpec = 0.0;
    if (uClearcoat > 0.01) {
        float coatD = distributionGGX(N, H, 0.09);
        float coatF = 0.04 + 0.96 * pow(1.0 - max(dot(H, V), 0.0), 5.0);
        coatSpec = coatD * coatF * uClearcoat * 0.45;
    }

    float shadow = calcShadow(vLightSpacePos, N, L);
    vec3 direct = (kD * albedo / PI + specular + vec3(coatSpec)) * uSunColor * uSunIntensity * NdotL * shadow;

    // HDRI Image-Based Lighting (IBL) reflections & hemisphere ambient
    vec3 R = reflect(-V, N);
    vec3 envColor = sampleHdriEnv(R, rough);
    vec3 F_ibl = fresnelSchlick(NdotV, F0);
    vec3 diffuseIbl = albedo * mix(vec3(0.22, 0.19, 0.14), vec3(0.45, 0.56, 0.72), N.y * 0.5 + 0.5) * uAmbientStrength * 2.0 * (1.0 - uMetallic * 0.85);
    vec3 specIbl = envColor * (F_ibl * mix(0.95, 0.25, rough) + vec3(uClearcoat * 0.22 * pow(1.0 - NdotV, 3.0)));
    vec3 ambient = diffuseIbl + specIbl * (0.65 + uMetallic * 0.75);

    vec3 color = direct + ambient + uEmissive;

    // Subtle distance fog matching sky horizon
    float camDist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(camDist * 0.0095, 1.65));
    color = mix(color, pow(uFogColor, vec3(2.2)) * 1.15, clamp(fogFactor, 0.0, 1.0));

    vec3 mapped = acesToneMap(color * uExposure);
    fragColor = vec4(pow(mapped, vec3(1.0 / 2.2)), alpha);
}
"""

    // =========================================================================
    // 5. SOFT PARTICLE SHADER (DIESEL SMOKE, SOIL DUST, WATER SPRAY)
    // =========================================================================
    const val PARTICLE_VERTEX = """#version 300 es
precision highp float;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec4 aColor;
layout(location = 2) in float aSize;

uniform mat4 uViewProj;
uniform float uPixelScale;
out vec4 vColor;

void main() {
    vColor = aColor;
    vec4 clip = uViewProj * vec4(aPos, 1.0);
    gl_Position = clip;
    gl_PointSize = clamp(aSize * uPixelScale / max(clip.w, 0.5), 2.0, 110.0);
}
"""

    const val PARTICLE_FRAGMENT = """#version 300 es
precision mediump float;
in vec4 vColor;
out vec4 fragColor;
void main() {
    vec2 c = gl_PointCoord - vec2(0.5);
    float d = dot(c, c) * 4.0;
    if (d > 1.0) discard;
    float soft = pow(1.0 - d, 1.8);
    fragColor = vec4(vColor.rgb, vColor.a * soft);
}
"""
}
