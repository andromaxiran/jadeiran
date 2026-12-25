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
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat3 uNormalMatrix;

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
                vWorldPos = worldPos.xyz;
                vNormal = normalize(uNormalMatrix * aNormal);
                vColor = aColor;
                vEmissive = aEmissive;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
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
                float specBroad = s4 * uSpecularStrength * 0.28;
                float specSharp = s4 * s4 * s4 * uSpecularStrength * 0.78;

                // Subtle environment sky/horizon reflection on glossy automotive paint & glass
                vec3 rDir = reflect(-v, n);
                float envMix = clamp(rDir.y * 0.75 + 0.35, 0.0, 1.0);
                vec3 envReflect = mix(uGroundBounce * 1.15, uSkyColor * 1.15, envMix);
                float reflStrength = clamp(fresnel * 0.48 * uSpecularStrength, 0.0, 0.55) * (1.0 - step(0.5, vEmissive));

                vec3 litColor = vColor * (ambient + uSunColor * diff * uSunIntensity)
                              + uSunColor * (specBroad + specSharp)
                              + envReflect * reflStrength;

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
            varying vec2 vUv;
            void main() {
                float t = clamp((vUv.y - uHorizonY) / max(1.0 - uHorizonY, 0.01), 0.0, 1.0);
                vec3 col = mix(uHorizonColor, uTopColor, t * (2.0 - t));
                float below = clamp((uHorizonY - vUv.y) / 0.14, 0.0, 1.0);
                col = mix(col, uHorizonColor * 0.72, below);
                float sunDist = distance(vUv, uSunPos);
                float halo = clamp(1.0 - sunDist * 2.8, 0.0, 1.0);
                halo = halo * halo * 0.42;
                float disc = smoothstep(0.065, 0.045, sunDist);
                col += uSunColor * (halo + disc * 0.9);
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
    }
}
