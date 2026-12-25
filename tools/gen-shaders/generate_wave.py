#!/usr/bin/env python3
"""Generate AGSL genart engines + stills + wiring snippets for Arthur."""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WAVE = json.loads((Path(__file__).parent / "wave.json").read_text())
ENGINES_DIR = ROOT / "genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines"
STILLS_DIR = ROOT / "genart-engine/src/main/kotlin/fr/geoking/arthur/genart/stills"
DOCS_DIR = ROOT / "docs/shaders"
GENART_DOCS = ROOT / "docs/genart"

AGSL = {
    "domain_warp": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iOctaves;
    uniform float iWarp;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(123.34, 456.21));
        p += dot(p, p + 45.32);
        return fract(p.x * p.y);
    }
    float valueNoise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        float a = hash21(i);
        float b = hash21(i + float2(1.0, 0.0));
        float c = hash21(i + float2(0.0, 1.0));
        float d = hash21(i + float2(1.0, 1.0));
        return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    }
    float fbm(float2 p, float oct) {
        float v = 0.0;
        float a = 0.5;
        for (int i = 0; i < 6; i++) {
            if (float(i) >= oct) break;
            v += a * valueNoise(p);
            p *= 2.02;
            a *= 0.5;
        }
        return v;
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float t = iTime * 0.15;
        float2 q = float2(fbm(p + t, iOctaves), fbm(p + float2(5.2, 1.3) + t * 0.9, iOctaves));
        float2 r = float2(
            fbm(p + iWarp * q + float2(1.7, 9.2) + 0.15 * t, iOctaves),
            fbm(p + iWarp * q + float2(8.3, 2.8) + 0.126 * t, iOctaves)
        );
        float f = fbm(p + iWarp * r, iOctaves);
        float3 mid = f < 0.5 ? mix(iColor0, iColor1, f * 2.0) : mix(iColor1, iColor2, (f - 0.5) * 2.0);
        float vig = smoothstep(1.2, 0.2, length(uv - float2(0.5, 0.48)));
        float3 deep = float3(0.02, 0.03, 0.06);
        float3 col = mix(deep, mid, (0.25 + 0.75 * f) * iEnergy * vig);
        return half4(half3(col), 1.0);
    }
""",
    "curl_noise": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iDensity;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(127.1, 311.7));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    float n2(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i + float2(1,0)), f.x),
                   mix(hash21(i + float2(0,1)), hash21(i + float2(1,1)), f.x), f.y);
    }
    float2 curl(float2 p) {
        float e = 0.01;
        float n1 = n2(p + float2(0.0, e));
        float n2v = n2(p - float2(0.0, e));
        float n3 = n2(p + float2(e, 0.0));
        float n4 = n2(p - float2(e, 0.0));
        return normalize(float2(n1 - n2v, n4 - n3) + 1e-5);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * iScale;
        float t = iTime * 0.2;
        float2 c = curl(p + t);
        float field = 0.0;
        float2 q = p;
        float dens = clamp(iDensity, 2.0, 8.0);
        for (int i = 0; i < 8; i++) {
            if (float(i) >= dens) break;
            q += c * 0.08;
            c = curl(q + t * 0.5);
            field += 0.12 * n2(q * 1.7);
        }
        float n = clamp(field, 0.0, 1.0);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, n), n);
        float vig = smoothstep(1.15, 0.25, length(uv - 0.5));
        float3 deep = float3(0.015, 0.02, 0.05);
        return half4(half3(mix(deep, mid, (0.3 + 0.7 * n) * iEnergy * vig)), 1.0);
    }
""",
    "hex_truchet": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iStroke;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(269.5, 183.3));
        p += dot(p, p + 33.33);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution.y;
        float scale = max(iScale, 2.0);
        float2 g = uv * scale;
        float2 cell = floor(g);
        float2 f = fract(g);
        float flip = step(0.5, hash21(cell));
        if (flip > 0.5) f.x = 1.0 - f.x;
        float d1 = abs(length(f) - 0.5);
        float d2 = abs(length(f - 1.0) - 0.5);
        float d = min(d1, d2);
        float stroke = max(iStroke, 0.02);
        float line = smoothstep(stroke, stroke * 0.35, d);
        float pulse = 0.5 + 0.5 * sin(iTime * 0.4 + hash21(cell) * 6.28318);
        float3 tint = mix(iColor0, mix(iColor1, iColor2, pulse), line);
        float3 deep = float3(0.04, 0.05, 0.08);
        float3 col = mix(deep, tint, line * iEnergy);
        return half4(half3(col), 1.0);
    }
""",
    "ridge_fbm": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iOctaves;
    uniform float iSharp;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(91.17, 37.91));
        p += dot(p, p + 23.17);
        return fract(p.x * p.y);
    }
    float vn(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i+float2(1,0)), f.x),
                   mix(hash21(i+float2(0,1)), hash21(i+float2(1,1)), f.x), f.y);
    }
    float ridge(float2 p, float oct) {
        float v = 0.0; float a = 0.5;
        for (int i = 0; i < 6; i++) {
            if (float(i) >= oct) break;
            float n = 1.0 - abs(vn(p) * 2.0 - 1.0);
            n = pow(n, max(iSharp, 1.0));
            v += a * n;
            p *= 2.1;
            a *= 0.5;
        }
        return v;
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * 3.0 + float2(iTime * 0.05, iTime * 0.03);
        float f = ridge(p, iOctaves);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, f), f);
        float vig = smoothstep(1.2, 0.25, length(uv - float2(0.5, 0.45)));
        float3 deep = float3(0.03, 0.04, 0.07);
        return half4(half3(mix(deep, mid, f * iEnergy * vig)), 1.0);
    }
""",
    "cosine_plasma": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iFreq;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float3 palette(float t, float3 a, float3 b, float3 c, float3 d) {
        return a + b * cos(6.2831853 * (c * t + d));
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float freq = max(iFreq, 1.0);
        float v = sin(p.x * freq + iTime * 0.3);
        v += sin((p.y * freq * 1.3) + iTime * 0.27);
        v += sin((p.x + p.y) * freq * 0.7 + iTime * 0.2);
        v = v / 3.0 * 0.5 + 0.5;
        float3 a = iColor0 * 0.55 + 0.25;
        float3 b = abs(iColor1 - iColor0) * 0.5 + 0.25;
        float3 c = float3(1.0, 0.8, 0.6);
        float3 d = iColor2 * 0.35;
        float3 col = palette(v, a, b, c, d);
        float vig = smoothstep(1.15, 0.2, length(uv - 0.5));
        col *= iEnergy * vig;
        return half4(half3(col), 1.0);
    }
""",
    "metaballs": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iBalls;
    uniform float iBlend;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float field = 0.0;
        float n = clamp(iBalls, 2.0, 6.0);
        for (int i = 0; i < 6; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float2 c = float2(
                cos(iTime * (0.2 + fi * 0.07) + fi * 2.1) * (0.35 + fi * 0.04),
                sin(iTime * (0.17 + fi * 0.05) + fi * 1.7) * (0.28 + fi * 0.03)
            );
            float r = 0.18 - fi * 0.015;
            field += (r * r) / (dot(p - c, p - c) + 1e-4);
        }
        float edge = smoothstep(iBlend * 0.7, iBlend * 1.4, field);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, edge), edge);
        float3 deep = float3(0.02, 0.025, 0.05);
        float vig = smoothstep(1.2, 0.2, length(uv - 0.5));
        return half4(half3(mix(deep, mid, edge * iEnergy * vig)), 1.0);
    }
""",
    "polar_plasma": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iRings;
    uniform float iTwist;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float r = length(p);
        float a = atan(p.y, p.x);
        float rings = max(iRings, 2.0);
        float twist = iTwist;
        float v = sin(r * rings * 6.28318 - iTime * 0.5 + a * twist);
        v += 0.5 * sin(r * rings * 3.0 + iTime * 0.3 - a);
        v = v * 0.5 + 0.5;
        float3 mid = mix(iColor0, mix(iColor1, iColor2, v), v);
        float vig = smoothstep(1.1, 0.15, r);
        float3 deep = float3(0.015, 0.02, 0.045);
        return half4(half3(mix(deep, mid, v * iEnergy * vig)), 1.0);
    }
""",
    "hex_tunnel": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iSides;
    uniform float iFog;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float z = fract(iTime * 0.08);
        float2 p = uv / (0.35 + z);
        float ang = atan(p.y, p.x);
        float sides = max(iSides, 3.0);
        float sector = 6.2831853 / sides;
        float a = mod(ang + 3.14159, sector) - sector * 0.5;
        float r = length(p);
        float d = cos(a) * r;
        float rings = abs(fract(d * 4.0 - iTime * 0.15) - 0.5);
        float line = smoothstep(0.08, 0.02, rings);
        float fog = exp(-r * max(iFog, 0.5));
        float3 mid = mix(iColor0, mix(iColor1, iColor2, fog), line);
        float3 deep = float3(0.01, 0.015, 0.04);
        return half4(half3(mix(deep, mid, (0.25 + 0.75 * line) * fog * iEnergy)), 1.0);
    }
""",
    "sdf_orbs": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iOrbs;
    uniform float iSmoothK;
    uniform float iMaxSteps;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float smin(float a, float b, float k) {
        float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
        return mix(b, a, h) - k * h * (1.0 - h);
    }
    float mapScene(float3 p, float t) {
        float d = 1e5;
        float n = clamp(iOrbs, 2.0, 4.0);
        for (int i = 0; i < 4; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float3 c = float3(
                cos(t * (0.3 + fi * 0.1) + fi) * 0.55,
                sin(t * (0.25 + fi * 0.08) + fi * 1.3) * 0.35,
                sin(t * 0.2 + fi) * 0.25
            );
            d = smin(d, length(p - c) - (0.28 - fi * 0.03), max(iSmoothK, 0.05));
        }
        return d;
    }
    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float3 ro = float3(0.0, 0.0, -2.2);
        float3 rd = normalize(float3(uv, 1.6));
        float t = 0.0;
        float hit = 0.0;
        float steps = clamp(iMaxSteps, 12.0, 48.0);
        for (int i = 0; i < 48; i++) {
            if (float(i) >= steps) break;
            float3 p = ro + rd * t;
            float d = mapScene(p, iTime * 0.4);
            if (d < 0.004) { hit = 1.0; break; }
            t += d;
            if (t > 6.0) break;
        }
        float3 deep = float3(0.02, 0.03, 0.06);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, hit * 0.6), hit);
        float shade = hit * (0.55 + 0.45 * (1.0 - t / 6.0));
        return half4(half3(mix(deep, mid, shade * iEnergy)), 1.0);
    }
""",
    "spiral_corridor": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iTwist;
    uniform float iFog;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float a = atan(uv.y, uv.x);
        float r = length(uv);
        float z = fract(log(r + 1e-3) * 2.0 - iTime * 0.12);
        float ang = a + r * iTwist + iTime * 0.15;
        float spokes = abs(fract(ang / 6.2831853 * 8.0) - 0.5);
        float line = smoothstep(0.08, 0.02, spokes);
        float rings = abs(fract(z * 6.0) - 0.5);
        float ring = smoothstep(0.1, 0.03, rings);
        float fog = exp(-r * max(iFog, 0.8));
        float m = max(line, ring);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, fog), m);
        float3 deep = float3(0.01, 0.015, 0.035);
        return half4(half3(mix(deep, mid, m * fog * iEnergy)), 1.0);
    }
""",
    "polar_star": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iSegments;
    uniform float iStroke;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float seg = max(iSegments, 4.0);
        float a = atan(uv.y, uv.x);
        float r = length(uv);
        float sector = 6.2831853 / seg;
        float aa = abs(mod(a, sector) - sector * 0.5);
        float star = cos(aa * seg * 0.5) * r;
        float d = abs(star - (0.25 + 0.08 * sin(iTime * 0.5 + r * 6.0)));
        float line = smoothstep(max(iStroke, 0.01), max(iStroke, 0.01) * 0.3, d);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, r), line);
        float3 deep = float3(0.03, 0.035, 0.06);
        return half4(half3(mix(deep, mid, line * iEnergy)), 1.0);
    }
""",
    "diamond_lattice": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iPulse;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * max(iScale, 2.0);
        float2 g = abs(fract(p) - 0.5);
        float d = abs(g.x + g.y - 0.5);
        float pulse = 0.5 + 0.5 * sin(iTime * max(iPulse, 0.2) + (p.x + p.y) * 1.5);
        float line = smoothstep(0.08, 0.02, d);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, pulse), line);
        float3 deep = float3(0.04, 0.045, 0.07);
        return half4(half3(mix(deep, mid, line * pulse * iEnergy)), 1.0);
    }
""",
    "circle_pack": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iDensity;
    uniform float iRipple;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(43.17, 97.31));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution.y;
        float dens = max(iDensity, 3.0);
        float2 g = uv * dens;
        float2 cell = floor(g);
        float2 f = fract(g) - 0.5;
        float rad = 0.28 + 0.12 * hash21(cell);
        float phase = hash21(cell + 17.0) * 6.28318;
        float ripple = sin(iTime * max(iRipple, 0.2) + phase) * 0.04;
        float d = length(f) - (rad + ripple);
        float edge = smoothstep(0.04, 0.0, abs(d));
        float fill = smoothstep(0.02, -0.02, d);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, fill), edge + fill * 0.5);
        float3 deep = float3(0.03, 0.04, 0.07);
        return half4(half3(mix(deep, mid, (edge + fill * 0.35) * iEnergy)), 1.0);
    }
""",
    "julia_wash": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iIters;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float2 z = uv * 1.6;
        float2 c = float2(-0.4 + 0.2 * sin(iTime * 0.07), 0.55 * cos(iTime * 0.05));
        float n = 0.0;
        float maxI = clamp(iIters, 8.0, 48.0);
        for (int i = 0; i < 48; i++) {
            if (float(i) >= maxI) break;
            z = float2(z.x * z.x - z.y * z.y, 2.0 * z.x * z.y) + c;
            if (dot(z, z) > 4.0) break;
            n += 1.0;
        }
        float t = n / maxI;
        float3 mid = mix(iColor0, mix(iColor1, iColor2, t), t);
        float3 deep = float3(0.02, 0.025, 0.05);
        float vig = smoothstep(1.2, 0.2, length(uv));
        return half4(half3(mix(deep, mid, t * iEnergy * vig)), 1.0);
    }
""",
    "apollonian": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iDepth;
    uniform float iGlow;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float2 p = uv;
        float scale = 1.0;
        float minD = 1e5;
        float depth = clamp(iDepth, 2.0, 8.0);
        for (int i = 0; i < 8; i++) {
            if (float(i) >= depth) break;
            p = abs(p);
            if (p.x < p.y) p = p.yx;
            p -= float2(1.0, 0.0);
            float k = 1.5 / max(dot(p, p), 0.05);
            p *= k;
            scale *= k;
            minD = min(minD, abs(length(p) - 1.0) / scale);
        }
        float glow = exp(-minD * 40.0 * max(iGlow, 0.3));
        float pulse = 0.5 + 0.5 * sin(iTime * 0.35 + length(uv) * 4.0);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, pulse), glow);
        float3 deep = float3(0.02, 0.025, 0.05);
        return half4(half3(mix(deep, mid, glow * iEnergy)), 1.0);
    }
""",
    "orbit_dust": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iCount;
    uniform float iEcc;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash11(float n) { return fract(sin(n) * 43758.5453); }
    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float acc = 0.0;
        float3 col = float3(0.0);
        float n = clamp(iCount, 8.0, 40.0);
        for (int i = 0; i < 40; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float a = iTime * (0.15 + hash11(fi) * 0.25) + fi;
            float rx = 0.15 + hash11(fi + 3.0) * 0.55;
            float ry = rx * (0.55 + iEcc * 0.35);
            float2 c = float2(cos(a) * rx, sin(a) * ry);
            float d = length(uv - c);
            float g = exp(-d * d * 900.0);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, hash11(fi + 7.0)), hash11(fi + 9.0));
            col += tint * g;
            acc += g;
        }
        float3 deep = float3(0.015, 0.02, 0.045);
        return half4(half3(mix(deep, col, clamp(acc, 0.0, 1.0) * iEnergy)), 1.0);
    }
""",
    "particle_swarm": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iCount;
    uniform float iGlow;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash11(float n) { return fract(sin(n * 127.1) * 43758.5453); }
    float n1(float x) {
        float i = floor(x); float f = fract(x);
        f = f * f * (3.0 - 2.0 * f);
        return mix(hash11(i), hash11(i + 1.0), f);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float3 col = float3(0.0);
        float n = clamp(iCount, 10.0, 48.0);
        float wind = n1(iTime * 0.2) * 0.15;
        for (int i = 0; i < 48; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float px = fract(hash11(fi) + iTime * (0.02 + hash11(fi + 1.0) * 0.04) + wind);
            float py = fract(hash11(fi + 2.0) + sin(iTime * 0.3 + fi) * 0.02);
            float2 c = float2(px, py);
            float d = length((uv - c) * float2(iResolution.x / iResolution.y, 1.0));
            float g = exp(-d * d * (400.0 / max(iGlow, 0.4)));
            float3 tint = mix(iColor0, mix(iColor1, iColor2, hash11(fi + 5.0)), hash11(fi + 8.0));
            col += tint * g;
        }
        float3 deep = float3(0.02, 0.03, 0.06);
        return half4(half3(mix(deep, col, clamp(length(col), 0.0, 1.0) * iEnergy)), 1.0);
    }
""",
    "aurora_ribbons": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iBands;
    uniform float iOctaves;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(67.13, 91.17));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    float vn(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i+float2(1,0)), f.x),
                   mix(hash21(i+float2(0,1)), hash21(i+float2(1,1)), f.x), f.y);
    }
    float fbm(float2 p, float oct) {
        float v = 0.0; float a = 0.5;
        for (int i = 0; i < 5; i++) {
            if (float(i) >= oct) break;
            v += a * vn(p); p *= 2.0; a *= 0.5;
        }
        return v;
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float bands = clamp(iBands, 2.0, 6.0);
        float acc = 0.0;
        float3 col = float3(0.0);
        for (int i = 0; i < 6; i++) {
            if (float(i) >= bands) break;
            float fi = float(i);
            float y = 0.35 + fi * 0.08 + 0.08 * sin(uv.x * 3.0 + iTime * 0.2 + fi);
            float n = fbm(float2(uv.x * 2.0 + fi, iTime * 0.1 + fi), iOctaves);
            float d = abs(uv.y - (y + n * 0.12));
            float g = exp(-d * 40.0) * (0.55 + 0.45 * n);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, fi / bands), n);
            col += tint * g;
            acc += g;
        }
        float3 deep = float3(0.02, 0.04, 0.08);
        float vig = smoothstep(1.2, 0.2, length(uv - float2(0.5, 0.4)));
        return half4(half3(mix(deep, col, clamp(acc, 0.0, 1.0) * iEnergy * vig)), 1.0);
    }
""",
    "god_rays": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iRays;
    uniform float iSpread;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 light = float2(0.5 + 0.08 * sin(iTime * 0.1), 0.18);
        float2 d = uv - light;
        float ang = atan(d.y, d.x);
        float rays = max(iRays, 4.0);
        float spoke = abs(sin(ang * rays + iTime * 0.2));
        float beam = pow(spoke, 8.0 / max(iSpread, 0.5));
        float dist = length(d);
        float fall = exp(-dist * 2.2);
        float disc = smoothstep(0.08, 0.02, dist);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, beam), beam);
        float3 deep = float3(0.03, 0.04, 0.07);
        float m = max(beam * fall, disc);
        return half4(half3(mix(deep, mid, m * iEnergy)), 1.0);
    }
""",
    "nebula_veil": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iLayers;
    uniform float iParallax;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(113.17, 271.9));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    float vn(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i+float2(1,0)), f.x),
                   mix(hash21(i+float2(0,1)), hash21(i+float2(1,1)), f.x), f.y);
    }
    float fbm(float2 p) {
        float v = 0.0; float a = 0.5;
        for (int i = 0; i < 5; i++) { v += a * vn(p); p *= 2.05; a *= 0.5; }
        return v;
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float layers = clamp(iLayers, 2.0, 5.0);
        float3 col = float3(0.0);
        for (int i = 0; i < 5; i++) {
            if (float(i) >= layers) break;
            float fi = float(i);
            float2 p = uv * (1.5 + fi * 0.4) + float2(iTime * (0.02 + fi * 0.01) * iParallax, fi * 3.1);
            float f = fbm(p);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, fi / layers), f);
            col += tint * f * (0.35 / (fi + 1.0));
        }
        float3 deep = float3(0.02, 0.025, 0.06);
        float vig = smoothstep(1.2, 0.2, length(uv - 0.5));
        return half4(half3(mix(deep, col, iEnergy * vig)), 1.0);
    }
""",
    "cellular_bloom": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iBloom;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(127.1, 311.7));
        p += dot(p, p + 74.17);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution.y;
        float2 p = uv * max(iScale, 2.0);
        float2 i = floor(p);
        float2 f = fract(p);
        float md = 1.0;
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                float2 b = float2(float(x), float(y));
                float2 pt = float2(hash21(i + b), hash21(i + b + 19.0));
                pt = 0.5 + 0.5 * sin(iTime * 0.4 + 6.28318 * pt);
                md = min(md, length(b + pt - f));
            }
        }
        float bloom = pow(1.0 - clamp(md, 0.0, 1.0), max(iBloom, 1.0));
        float3 mid = mix(iColor0, mix(iColor1, iColor2, bloom), bloom);
        float3 deep = float3(0.03, 0.05, 0.04);
        return half4(half3(mix(deep, mid, bloom * iEnergy)), 1.0);
    }
""",
    "vein_wash": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iDensity;
    uniform float iThick;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(89.17, 53.91));
        p += dot(p, p + 27.13);
        return fract(p.x * p.y);
    }
    float vn(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i+float2(1,0)), f.x),
                   mix(hash21(i+float2(0,1)), hash21(i+float2(1,1)), f.x), f.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * max(iDensity, 2.0);
        float n = vn(p + iTime * 0.05);
        float ridge = abs(n - 0.5);
        float vein = smoothstep(max(iThick, 0.02), 0.0, ridge);
        float branch = smoothstep(0.15, 0.0, abs(vn(p.yx * 1.7 + 3.0) - 0.5));
        float m = max(vein, branch * 0.65);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, m), m);
        float3 deep = float3(0.04, 0.03, 0.035);
        return half4(half3(mix(deep, mid, m * iEnergy)), 1.0);
    }
""",
    "vhs_wash": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iChroma;
    uniform float iScan;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(17.13, 41.97));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float drift = (hash21(float2(floor(uv.y * 80.0), floor(iTime * 2.0))) - 0.5) * iChroma * 0.02;
        float2 uvr = uv + float2(drift, 0.0);
        float2 uvb = uv - float2(drift, 0.0);
        float band = 0.5 + 0.5 * sin((uv.y + iTime * 0.05) * 40.0);
        float3 base = mix(iColor0, mix(iColor1, iColor2, uv.x), uv.y);
        float3 col = float3(base.r * (0.9 + 0.1 * uvr.x), base.g, base.b * (0.9 + 0.1 * uvb.x));
        float scan = 1.0 - iScan * 0.15 * band;
        float vig = smoothstep(1.2, 0.25, length(uv - 0.5));
        return half4(half3(col * scan * iEnergy * vig), 1.0);
    }
""",
    "phosphor": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iTrail;
    uniform float iGlow;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float acc = 0.0;
        float3 col = float3(0.0);
        float trails = clamp(iTrail, 3.0, 12.0);
        for (int i = 0; i < 12; i++) {
            if (float(i) >= trails) break;
            float fi = float(i);
            float t = iTime * 0.4 - fi * 0.08;
            float2 c = float2(cos(t * 1.3 + fi) * 0.45, sin(t * 0.9 + fi * 0.7) * 0.3);
            float d = length(uv - c);
            float g = exp(-d * d * (500.0 * max(iGlow, 0.4))) * (1.0 - fi / trails);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, fi / trails), g);
            col += tint * g;
            acc += g;
        }
        float scan = 0.92 + 0.08 * sin(fragCoord.y * 3.0);
        float3 deep = float3(0.01, 0.03, 0.02);
        return half4(half3(mix(deep, col, clamp(acc, 0.0, 1.0) * iEnergy) * scan), 1.0);
    }
""",
    "caustic_lattice": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iWaves;
    uniform float iScale;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * max(iScale, 2.0);
        float waves = clamp(iWaves, 2.0, 6.0);
        float v = 0.0;
        for (int i = 0; i < 6; i++) {
            if (float(i) >= waves) break;
            float fi = float(i);
            float2 dir = float2(cos(fi * 1.7), sin(fi * 1.3));
            v += sin(dot(p, dir) * (3.0 + fi) + iTime * (0.4 + fi * 0.05));
        }
        v = v / waves * 0.5 + 0.5;
        float edge = smoothstep(0.45, 0.55, v) * smoothstep(0.7, 0.55, v);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, v), edge + v * 0.35);
        float3 deep = float3(0.02, 0.05, 0.08);
        float vig = smoothstep(1.2, 0.25, length(uv - 0.5));
        return half4(half3(mix(deep, mid, (0.35 + 0.65 * v) * iEnergy * vig)), 1.0);
    }
""",
    "wave_pool": r"""
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iSources;
    uniform float iWave;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float sources = clamp(iSources, 2.0, 5.0);
        float field = 0.0;
        for (int i = 0; i < 5; i++) {
            if (float(i) >= sources) break;
            float fi = float(i);
            float2 c = float2(cos(fi * 2.2) * 0.35, sin(fi * 1.7) * 0.25);
            float d = length(p - c);
            field += sin(d * max(iWave, 4.0) - iTime * 0.8 + fi);
        }
        field = field / sources * 0.5 + 0.5;
        float3 mid = mix(iColor0, mix(iColor1, iColor2, field), field);
        float3 deep = float3(0.02, 0.045, 0.07);
        float vig = smoothstep(1.15, 0.2, length(uv - 0.5));
        return half4(half3(mix(deep, mid, field * iEnergy * vig)), 1.0);
    }
""",
}

# Uniform extras per kind: (name, low, med, high) quality mapping OR fixed
# Primary quality uniform + secondary
QUALITY_UNIFORMS = {
    "domain_warp": [("iOctaves", 3.0, 4.0, 5.0), ("iWarp", 3.5, 4.0, 4.5)],
    "curl_noise": [("iScale", 2.5, 3.5, 4.5), ("iDensity", 3.0, 5.0, 7.0)],
    "hex_truchet": [("iScale", 5.0, 7.0, 9.0), ("iStroke", 0.08, 0.06, 0.045)],
    "ridge_fbm": [("iOctaves", 3.0, 4.0, 5.0), ("iSharp", 1.2, 1.6, 2.0)],
    "cosine_plasma": [("iFreq", 2.5, 3.5, 4.5)],
    "metaballs": [("iBalls", 3.0, 4.0, 5.0), ("iBlend", 0.9, 1.0, 1.1)],
    "polar_plasma": [("iRings", 3.0, 4.0, 5.0), ("iTwist", 1.5, 2.0, 2.5)],
    "hex_tunnel": [("iSides", 6.0, 6.0, 6.0), ("iFog", 1.2, 1.5, 1.8)],
    "sdf_orbs": [("iOrbs", 2.0, 3.0, 4.0), ("iSmoothK", 0.2, 0.25, 0.3), ("iMaxSteps", 20.0, 32.0, 44.0)],
    "spiral_corridor": [("iTwist", 2.0, 2.5, 3.0), ("iFog", 1.2, 1.5, 1.8)],
    "polar_star": [("iSegments", 6.0, 8.0, 10.0), ("iStroke", 0.04, 0.03, 0.025)],
    "diamond_lattice": [("iScale", 4.0, 6.0, 8.0), ("iPulse", 0.6, 0.8, 1.0)],
    "circle_pack": [("iDensity", 4.0, 6.0, 8.0), ("iRipple", 0.6, 0.9, 1.2)],
    "julia_wash": [("iIters", 16.0, 28.0, 40.0)],
    "apollonian": [("iDepth", 4.0, 6.0, 8.0), ("iGlow", 0.6, 0.8, 1.0)],
    "orbit_dust": [("iCount", 12.0, 24.0, 36.0), ("iEcc", 0.4, 0.5, 0.6)],
    "particle_swarm": [("iCount", 16.0, 28.0, 40.0), ("iGlow", 0.7, 1.0, 1.2)],
    "aurora_ribbons": [("iBands", 3.0, 4.0, 5.0), ("iOctaves", 3.0, 4.0, 5.0)],
    "god_rays": [("iRays", 6.0, 8.0, 10.0), ("iSpread", 1.0, 1.2, 1.4)],
    "nebula_veil": [("iLayers", 2.0, 3.0, 4.0), ("iParallax", 0.8, 1.0, 1.2)],
    "cellular_bloom": [("iScale", 3.0, 4.5, 6.0), ("iBloom", 1.5, 2.0, 2.5)],
    "vein_wash": [("iDensity", 3.0, 4.5, 6.0), ("iThick", 0.08, 0.06, 0.045)],
    "vhs_wash": [("iChroma", 0.6, 0.9, 1.1), ("iScan", 0.5, 0.7, 0.9)],
    "phosphor": [("iTrail", 5.0, 8.0, 11.0), ("iGlow", 0.7, 1.0, 1.2)],
    "caustic_lattice": [("iWaves", 3.0, 4.0, 5.0), ("iScale", 3.0, 4.0, 5.0)],
    "wave_pool": [("iSources", 2.0, 3.0, 4.0), ("iWave", 8.0, 10.0, 12.0)],
}

DEFAULT_COLORS = {
    "noise_flow": ("0xFF67E8F9", "0xFFA78BFA", "0xFFF472B6"),
    "fluids_plasma": ("0xFF22D3EE", "0xFF818CF8", "0xFFF472B6"),
    "tunnels_raymarch": ("0xFF38BDF8", "0xFFC084FC", "0xFFFB7185"),
    "geometric_tilings": ("0xFF5EEAD4", "0xFF93C5FD", "0xFFF0ABFC"),
    "fractals": ("0xFF2DD4BF", "0xFF818CF8", "0xFFF9A8D4"),
    "particles": ("0xFFFDE68A", "0xFF7DD3FC", "0xFFFDA4AF"),
    "light_aurora": ("0xFF34D399", "0xFF60A5FA", "0xFFC4B5FD"),
    "organic": ("0xFF86EFAC", "0xFF6EE7B7", "0xFFFDE68A"),
    "retro_crt": ("0xFF4ADE80", "0xFF86EFAC", "0xFFA3E635"),
    "water_caustics": ("0xFF67E8F9", "0xFF38BDF8", "0xFFA5F3FC"),
}


def engine_kt(e: dict) -> str:
    kind = e["agsl_kind"]
    enum = e["enum"]
    eid = e["id"]
    agsl = AGSL[kind].strip()
    qvars = QUALITY_UNIFORMS[kind]
    colors = DEFAULT_COLORS[e["theme"]]
    const_name = f"{enum.upper()}_AGSL" if False else f"{''.join('_'+c if c.isupper() else c for c in enum).upper().lstrip('_')}_AGSL"
    # simpler const: ENUM_AGSL from enum name
    const_name = "".join([("_%s" % c if c.isupper() else c) for c in enum]).upper().lstrip("_") + "_AGSL"

    q_block_lines = []
    for name, lo, med, hi in qvars:
        kname = name[1].lower() + name[2:]
        q_block_lines.append(
            "    val %s = when (quality) {\n"
            "        GenartQuality.Low -> %sf\n"
            "        GenartQuality.Medium -> %sf\n"
            "        GenartQuality.High -> %sf\n"
            "    }" % (kname, lo, med, hi)
        )
    q_block = "\n".join(q_block_lines)

    set_uniforms = "\n".join(
        f'            shader.setFloatUniform("{name}", {name[1].lower() + name[2:]})'
        for name, *_ in qvars
    )

    # CPU fallback: simple radial + grid sampling using palette
    return (f'''package fr.geoking.arthur.genart.engines

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import fr.geoking.arthur.genart.GenartQuality
import fr.geoking.arthur.genart.TonalPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * {e["title"]} — {e["desc"]}
 *
 * Inspiration: {e["inspiration"]}
 * License: {e["license"]}
 * Theme: {e["theme"]}
 */
@Composable
internal fun {enum}Engine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {{
    val transition = rememberInfiniteTransition(label = "{eid}")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "{eid}_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) {{ Color({colors[0]}) }}, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) {{ Color({colors[1]}) }}, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) {{ Color({colors[2]}) }}, brightness)
    val energy = if (isActive) 1f else 0.55f
{q_block}

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {{
        val shader = remember {{ RuntimeShader({const_name}) }}
        val brush = remember(shader) {{ ShaderBrush(shader) }}
        Canvas(modifier = modifier) {{
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
{set_uniforms}
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }}
    }} else {{
        {enum}Cpu(
            t = t,
            energy = energy,
            c0 = c0,
            c1 = c1,
            c2 = c2,
            quality = quality,
            modifier = modifier,
        )
    }}
}}

@Composable
private fun {enum}Cpu(
    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,
) {{
    val cells = when (quality) {{
        GenartQuality.Low -> 28
        GenartQuality.Medium -> 40
        GenartQuality.High -> 52
    }}
    Canvas(modifier = modifier) {{
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(c0.copy(alpha = 0.35f * energy), Color(0xFF020617)),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = maxOf(w, h) * 0.9f,
            ),
        )
        val cellW = w / cells
        val cellH = h / cells
        val time = t * 0.15f
        for (iy in 0 until cells) {{
            for (ix in 0 until cells) {{
                val u = ix / cells.toFloat()
                val v = iy / cells.toFloat()
                val field = (
                    sin((u * 3.2f + v * 2.1f) * 2f * PI.toFloat() + time) +
                        cos((u * 2.4f - v * 3.1f) * 2f * PI.toFloat() - time * 0.7f)
                    ) * 0.25f + 0.5f
                val n = field.coerceIn(0f, 1f)
                val mid = if (n < 0.5f) {{
                    lerp{enum}(c0, c1, n * 2f)
                }} else {{
                    lerp{enum}(c1, c2, (n - 0.5f) * 2f)
                }}
                drawRect(
                    color = mid.copy(alpha = (0.2f + 0.55f * n) * energy),
                    topLeft = Offset(ix * cellW, iy * cellH),
                    size = androidx.compose.ui.geometry.Size(cellW + 1f, cellH + 1f),
                )
            }}
        }}
    }}
}}

private fun lerp{enum}(a: Color, b: Color, t: Float): Color {{
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}}

internal const val {const_name} = """
__AGSL_BODY__
"""
''').replace('__AGSL_BODY__', agsl)


def still_kt(e: dict) -> str:
    enum = e["enum"]
    colors = DEFAULT_COLORS[e["theme"]]
    return f'''package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Bakes one frozen frame of {e["title"]} for Auto/Ambient album art. */
internal object {enum}Still {{
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    fun draw(
        canvas: Canvas,
        size: Int,
        generation: Long,
        phase: Float,
        rotationDeg: Float,
        pulse: Float,
        palette: AnimationPalette,
    ) {{
        val rnd = Random(generation)
        val w = size.toFloat()
        val h = size.toFloat()
        val minDim = minOf(w, h)
        val dim = 0.65f + 0.35f * pulse
        val cx = w * 0.5f
        val cy = h * 0.48f
        val time = phase + rotationDeg * 0.01f

        paint.shader = RadialGradient(
            cx, cy, minDim * 0.95f,
            intArrayOf(0xFF0B1220.toInt(), 0xFF060810.toInt(), 0xFF020408.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        for (i in 0 until 18) {{
            val ang = time * 0.4f + i * 0.35f + rnd.nextFloat()
            val rad = minDim * (0.08f + (i % 6) * 0.06f)
            val x = cx + cos(ang) * rad * (0.6f + 0.4f * sin(time + i))
            val y = cy + sin(ang * 0.9f) * rad * 0.55f
            val tint = palette.colorAt(i)
            val alpha = ((0.12f + 0.1f * (0.5f + 0.5f * sin(time + i))) * dim * 255f).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x, y, minDim * (0.08f + (i % 4) * 0.02f),
                intArrayOf(
                    Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT,
                ),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, minDim * (0.08f + (i % 4) * 0.02f), paint)
        }}
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = minDim * 0.01f
        for (i in 0 until 6) {{
            val tint = palette.colorAt(i)
            val alpha = ((0.18f + 0.1f * sin(time + i)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            val r = minDim * (0.12f + i * 0.06f)
            canvas.drawCircle(cx, cy, r, paint)
        }}
        paint.style = Paint.Style.FILL
    }}
}}
'''


def const_name_for(enum: str) -> str:
    return "".join([("_%s" % c if c.isupper() else c) for c in enum]).upper().lstrip("_")


def main() -> None:
    engines = WAVE["engines"]
    for e in engines:
        (ENGINES_DIR / f"{e['enum']}Engine.kt").write_text(engine_kt(e))
        (STILLS_DIR / f"{e['enum']}Still.kt").write_text(still_kt(e))
        # per-engine genart music doc (short)
        doc = f"""# {e['title']}

- **Genart ID** : `genart.{e['id']}`
- **Numéro** : {e['num']}
- **Engine** : `{e['enum']}Engine` (`GenartEngineId.{e['enum']}`)
- **Theme** : `{e['theme']}`
- **Source / inspiration** : {e['inspiration']}
- **Author** : {e['author']}
- **License** : {e['license']}

## Visuel

{e['desc']}

## Paramètres

{chr(10).join('- ' + p for p in e['params'])}

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: set WatchFaceCapability (still only / still + light animation / frame sequence); live AGSL on Wear: no
- Still bake: yes
"""
        (GENART_DOCS / f"{e['id']}.md").write_text(doc)

    print(f"Generated {len(engines)} engines + stills + docs")


if __name__ == "__main__":
    main()
