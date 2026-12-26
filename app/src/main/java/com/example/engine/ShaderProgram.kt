package com.example.engine

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(
    vertexSource: String,
    fragmentSource: String,
) {
    val programId: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val status = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Link error: ${GLES20.glGetProgramInfoLog(programId)}")
            GLES20.glDeleteProgram(programId)
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
    }

    fun use() = GLES20.glUseProgram(programId)
    fun attrib(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        const val LIT_VERTEX_SHADER = """
            uniform mat4 uVpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat3 uNormalMatrix;
            uniform float uHillEnabled;
            uniform float uHillA1;
            uniform float uHillF1;
            uniform float uHillP1;
            uniform float uHillA2;
            uniform float uHillF2;
            uniform float uHillP2;

            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute float aEmissive;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vEmissive;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                if (uHillEnabled > 0.5) {
                    float rz = worldPos.z;
                    float elev = (sin(uHillP1 - rz * uHillF1) - sin(uHillP1)) * uHillA1
                               + (sin(uHillP2 - rz * uHillF2) - sin(uHillP2)) * uHillA2;
                    worldPos.y += elev;
                }
                vWorldPos = worldPos.xyz;
                vNormal = normalize(uNormalMatrix * aNormal);
                vColor = aColor;
                vEmissive = aEmissive;
                gl_Position = uVpMatrix * worldPos;
            }
        """

        const val LIT_FRAGMENT_SHADER = """
            precision mediump float;

            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundBounce;
            uniform vec3 uFogColor;
            uniform vec3 uCameraPos;
            uniform float uFogDensity;
            uniform float uSunIntensity;
            uniform float uAmbientIntensity;
            uniform float uSpecularStrength;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vEmissive;

            void main() {
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uSunDir);
                vec3 v = normalize(uCameraPos - vWorldPos);
                vec3 h = normalize(l + v);

                float diff = max(dot(n, l), 0.0);
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundBounce, uSkyColor, hemi) * uAmbientIntensity;

                // Fast Fresnel rim & Dual-Lobe Metallic Clearcoat highlight
                float ndv = 1.0 - max(dot(n, v), 0.0);
                float fresnel = ndv * ndv * ndv;
                float s = max(dot(n, h), 0.0);
                float s2 = s * s;
                float s4 = s2 * s2;
                float specBroad = s4 * uSpecularStrength * 0.30;
                float specSharp = s4 * s4 * s4 * s4 * uSpecularStrength * 0.92;

                // Dual-band automotive studio reflection (ground -> bright horizon ribbon -> sky zenith)
                vec3 rDir = reflect(-v, n);
                float horizonBand = exp(-abs(rDir.y - 0.08) * 11.0);
                float skyBand = clamp(rDir.y * 1.45, 0.0, 1.0);
                vec3 envReflect = mix(uGroundBounce * 0.65, uSkyColor * 1.28, skyBand)
                                + mix(uSunColor, uSkyColor, 0.35) * horizonBand * 0.65;
                float reflStrength = clamp((0.06 + fresnel * 0.62) * uSpecularStrength * 0.72, 0.0, 0.62) * (1.0 - step(0.45, vEmissive));

                // Subtle cool sky rim light keeps dark cars crisp against dusk/desert asphalt
                float rim = fresnel * smoothstep(-0.2, 0.85, n.y) * 0.22 * (1.0 - step(0.5, vEmissive));

                vec3 litColor = vColor * (ambient + uSunColor * diff * uSunIntensity)
                              + uSunColor * (specBroad + specSharp)
                              + envReflect * reflStrength
                              + uSkyColor * rim;

                vec3 baseColor = mix(litColor, vColor * (1.15 + vEmissive * 0.4), clamp(vEmissive, 0.0, 1.0));

                float dist = length(uCameraPos - vWorldPos);
                float f = clamp(dist * uFogDensity, 0.0, 1.0);
                float fogFactor = f * f * (3.0 - 2.0 * f) * (1.0 - vEmissive * 0.55);

                gl_FragColor = vec4(mix(baseColor, uFogColor, fogFactor), 1.0);
            }
        """

        const val SKY_VERTEX_SHADER = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.9999, 1.0);
            }
        """

        const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunColor;
            uniform vec2 uSunPos;
            uniform float uHorizonY;
            uniform float uAspect;
            uniform float uTime;
            uniform float uStarAmount;
            varying vec2 vUv;

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            void main() {
                float t = clamp((vUv.y - uHorizonY) / max(1.0 - uHorizonY, 0.01), 0.0, 1.0);
                vec3 col = mix(uHorizonColor, uTopColor, t * (1.85 - 0.85 * t));
                float below = clamp((uHorizonY - vUv.y) / 0.14, 0.0, 1.0);
                col = mix(col, uHorizonColor * 0.68, below);

                // Soft atmospheric cirrus cloud ribbons drifting across the sky
                if (vUv.y > uHorizonY - 0.02) {
                    float cx = vUv.x * 3.8 + uTime * 0.008;
                    float cy = (vUv.y - uHorizonY) * 10.5;
                    float c1 = sin(cx * 2.1 + sin(cy * 1.4)) * cos(cy * 2.3 + cx * 0.6);
                    float c2 = sin(cx * 4.7 - cy * 1.9 + uTime * 0.012);
                    float cloud = smoothstep(0.32, 0.92, c1 * 0.6 + c2 * 0.4) * smoothstep(0.0, 0.22, t) * (1.0 - t * 0.55);
                    vec3 cloudCol = mix(uHorizonColor * 1.15, vec3(1.0, 0.96, 0.92), 0.35);
                    col = mix(col, cloudCol, cloud * (0.28 * (1.0 - uStarAmount * 0.65)));
                }

                // Aspect-corrected PERFECT circular sun disc & atmospheric corona halo
                vec2 sunDelta = vUv - uSunPos;
                sunDelta.x *= uAspect;
                float sunDist = length(sunDelta);
                float haloWide = clamp(1.0 - sunDist * 2.2, 0.0, 1.0);
                float haloTight = clamp(1.0 - sunDist * 7.5, 0.0, 1.0);
                float disc = smoothstep(0.056, 0.046, sunDist);
                float sunFade = 1.0 - uStarAmount * 0.85;
                col += uSunColor * ((haloWide * haloWide * 0.30 + haloTight * haloTight * 0.38 + disc * 1.05) * sunFade);

                // Subtle horizon glow ring around the sun azimuth
                float horizonGlow = exp(-abs(vUv.y - uHorizonY) * 16.0) * (1.0 - clamp(abs(sunDelta.x) * 1.6, 0.0, 1.0));
                col += uSunColor * horizonGlow * 0.20 * sunFade;

                // Crisp twilight/night stars when sky cycles into dusk
                if (uStarAmount > 0.05 && t > 0.18) {
                    vec2 starGrid = floor(vec2(vUv.x * uAspect * 95.0, vUv.y * 95.0));
                    float rnd = hash21(starGrid);
                    if (rnd > 0.992) {
                        float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + rnd * 120.0);
                        col += vec3(0.95, 0.97, 1.0) * uStarAmount * smoothstep(0.18, 0.55, t) * twinkle * 0.85;
                    }
                }

                gl_FragColor = vec4(col, 1.0);
            }
        """

        const val TEX_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            attribute vec3 aPosition;
            attribute vec2 aTexCoord;

            varying vec2 vTexCoord;
            varying vec3 vWorldPos;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        const val TEX_FRAGMENT_SHADER = """
            precision mediump float;

            uniform sampler2D uTexture;
            uniform vec3 uFogColor;
            uniform vec3 uCameraPos;
            uniform float uFogDensity;
            uniform float uEmissiveBoost;

            varying vec2 vTexCoord;
            varying vec3 vWorldPos;

            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                if (tex.a < 0.1) discard;
                vec3 col = tex.rgb * uEmissiveBoost;
                float dist = length(uCameraPos - vWorldPos);
                float f = clamp(dist * uFogDensity, 0.0, 1.0);
                float fogFactor = f * f * (3.0 - 2.0 * f) * 0.52;
                gl_FragColor = vec4(mix(col, uFogColor, fogFactor), tex.a);
            }
        """

        // Pure dark soft-oval contact shadow shader (immune to desert sunlight, fog washout & specular!)
        const val SHADOW_VERTEX_SHADER = """
            uniform mat4 uVpMatrix;
            uniform mat4 uModelMatrix;
            uniform float uHillEnabled;
            uniform float uHillA1;
            uniform float uHillF1;
            uniform float uHillP1;
            uniform float uHillA2;
            uniform float uHillF2;
            uniform float uHillP2;
            attribute vec3 aPosition;
            varying vec2 vLocalPos;
            varying vec3 vWorldPos;
            void main() {
                vec4 wp = uModelMatrix * vec4(aPosition, 1.0);
                if (uHillEnabled > 0.5) {
                    float rz = wp.z;
                    float elev = (sin(uHillP1 - rz * uHillF1) - sin(uHillP1)) * uHillA1
                               + (sin(uHillP2 - rz * uHillF2) - sin(uHillP2)) * uHillA2;
                    wp.y += elev;
                }
                vWorldPos = wp.xyz;
                vLocalPos = aPosition.xz * 2.0; // -1..+1
                gl_Position = uVpMatrix * wp;
            }
        """

        const val SHADOW_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uCameraPos;
            uniform float uStrength;
            varying vec2 vLocalPos;
            varying vec3 vWorldPos;
            void main() {
                // Rounded rectangular-ellipse chassis shadow footprint
                vec2 p = abs(vLocalPos);
                float rounded = length(max(p - vec2(0.18, 0.28), 0.0)) + min(max(p.x - 0.18, p.y - 0.28), 0.0);
                float d = length(vLocalPos);
                float core = smoothstep(0.68, 0.02, rounded);
                float soft = smoothstep(1.0, 0.25, d);
                float alpha = clamp((core * 0.72 + soft * 0.34) * uStrength, 0.0, 0.92);
                if (alpha < 0.01) discard;
                float dist = length(uCameraPos - vWorldPos);
                float fade = clamp(1.0 - max(dist - 90.0, 0.0) / 140.0, 0.25, 1.0);
                gl_FragColor = vec4(0.01, 0.01, 0.015, alpha * fade);
            }
        """
    }
}
