package com.pixelglass.launcher.ui.theme

/**
 * AGSL shaders crafted for Android 17's Vulkan 1.4 / ANGLE pipeline on Tensor G6 (Pixel 11 Pro).
 */
object LiquidGlassShaders {
    /**
     * Refractive frosted Liquid Glass pill/panel surface shader.
     * Computes a rounded-box signed distance field to render Fresnel edge lensing,
     * a top-left directional caustic sheen, subtle chromatic dispersion near the rim,
     * and micro-dithering to eliminate banding on 10-bit OLED panels.
     */
    const val LIQUID_GLASS_SURFACE_AGSL: String = """
        uniform float2 iResolution;
        uniform float iCornerRadius;
        uniform half4 iTintColor;
        uniform half4 iSpecularColor;
        uniform float iIntensity;
        uniform float iTime;

        float sdRoundedBox(float2 p, float2 halfSize, float r) {
            float2 q = abs(p) - halfSize + float2(r);
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        float hash12(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 size = max(iResolution, float2(1.0));
            float2 halfSize = size * 0.5;
            float2 centered = fragCoord - halfSize;
            float r = min(iCornerRadius, min(halfSize.x, halfSize.y));

            float sdf = sdRoundedBox(centered, halfSize, r);
            float inside = smoothstep(1.0, -0.5, sdf);
            if (inside <= 0.001) {
                return half4(0.0);
            }

            float2 uv = fragCoord / size;
            float edgeDist = clamp(-sdf / max(min(size.x, size.y) * 0.28, 1.0), 0.0, 1.0);
            float fresnel = pow(1.0 - edgeDist, 3.2);

            // Top-left studio light vector for glass rim highlight
            float2 dirNorm = normalize(centered + float2(0.0001));
            float topLeftLight = clamp(dot(dirNorm, float2(-0.68, -0.73)), 0.0, 1.0);
            float bottomRightBounce = clamp(dot(dirNorm, float2(0.68, 0.73)), 0.0, 1.0) * 0.35;

            // Gentle moving caustic sheen inside the glass volume
            float causticWave = sin((uv.x * 4.2 + uv.y * 2.1) + iTime * 0.35) * 0.5 + 0.5;
            float innerSheen = (1.0 - smoothstep(0.0, 0.78, uv.y)) * 0.10 * iIntensity;
            float caustic = pow(causticWave, 4.0) * (0.045 * iIntensity) * (0.4 + 0.6 * (1.0 - uv.y));

            // Subtle chromatic refraction along the outer bevel
            float rimMask = smoothstep(16.0, 0.0, -sdf);
            half3 chroma = half3(
                rimMask * 0.06 * iIntensity * (0.5 + 0.5 * sin(uv.x * 6.283 + iTime * 0.25)),
                rimMask * 0.045 * iIntensity,
                rimMask * 0.08 * iIntensity * (0.5 + 0.5 * cos(uv.y * 6.283 - iTime * 0.20))
            );

            // Subtle vertical body depth gradient
            float verticalDepth = mix(1.12, 0.86, uv.y);
            half3 baseRgb = iTintColor.rgb * verticalDepth;
            half baseAlpha = clamp(iTintColor.a * (0.85 + 0.25 * fresnel), 0.08, 0.85);

            half rimSpec = half(fresnel * (0.28 + 0.52 * topLeftLight + bottomRightBounce) * iIntensity);
            half3 rgb = baseRgb + iSpecularColor.rgb * (rimSpec + half(innerSheen + caustic)) + chroma;

            // Micro-dither to prevent OLED gradient banding
            float dither = (hash12(fragCoord) - 0.5) * 0.008;
            rgb = clamp(rgb + half3(dither), half3(0.0), half3(1.0));
            half outAlpha = clamp(baseAlpha + rimSpec * 0.22, 0.0, 1.0) * half(inside);

            // AGSL expects premultiplied alpha output
            return half4(rgb * outAlpha, outAlpha);
        }
    """

    /**
     * Animated Gemini-inspired iridescent border shader for the bottom search pill.
     * Renders a luminous angular sweep around the pill stroke with spring-boosted focus bloom.
     */
    const val GEMINI_BORDER_AGSL: String = """
        uniform float2 iResolution;
        uniform float iCornerRadius;
        uniform float iTime;
        uniform float iFocusBoost;
        uniform float iStrokeWidth;
        uniform half4 iAccentA;
        uniform half4 iAccentB;
        uniform half4 iAccentC;
        uniform half4 iAccentD;

        float sdRoundedBox(float2 p, float2 halfSize, float r) {
            float2 q = abs(p) - halfSize + float2(r);
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        half4 main(float2 fragCoord) {
            float2 size = max(iResolution, float2(1.0));
            float2 halfSize = size * 0.5;
            float2 centered = fragCoord - halfSize;
            float r = min(iCornerRadius, min(halfSize.x, halfSize.y));

            float sdf = sdRoundedBox(centered, halfSize, r);
            float distFromEdge = abs(sdf + iStrokeWidth * 0.5);
            float stroke = smoothstep(iStrokeWidth * 0.72, 0.0, distFromEdge);
            float haloWidth = iStrokeWidth * (2.6 + iFocusBoost * 2.4);
            float halo = exp(-distFromEdge / max(haloWidth * 0.38, 1.0)) * (0.20 + 0.38 * iFocusBoost);
            // Keep glow tightly hugging the outer edge and softly inside
            float mask = clamp(stroke + halo * smoothstep(8.0, -2.0, abs(sdf)), 0.0, 1.0);
            if (mask <= 0.002) {
                return half4(0.0);
            }

            // Smooth periodic angular phase around the pill perimeter
            float angle = atan(centered.y * (size.x / max(size.y, 1.0)) * 0.42, centered.x);
            float phase = fract((angle / 6.2831853) + iTime * 0.14 + 1.0);

            half3 col;
            if (phase < 0.25) {
                col = mix(iAccentA.rgb, iAccentB.rgb, phase * 4.0);
            } else if (phase < 0.5) {
                col = mix(iAccentB.rgb, iAccentC.rgb, (phase - 0.25) * 4.0);
            } else if (phase < 0.75) {
                col = mix(iAccentC.rgb, iAccentD.rgb, (phase - 0.5) * 4.0);
            } else {
                col = mix(iAccentD.rgb, iAccentA.rgb, (phase - 0.75) * 4.0);
            }

            float shimmer = 0.78 + 0.22 * sin(angle * 2.0 - iTime * 1.15);
            half intensity = half((0.40 + 0.58 * iFocusBoost) * shimmer);
            half outAlpha = clamp(half(mask) * intensity, 0.0, 1.0);
            return half4(col * outAlpha, outAlpha);
        }
    """
}
