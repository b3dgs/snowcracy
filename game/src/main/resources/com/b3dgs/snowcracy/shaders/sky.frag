// The sky of the hour behind the mountain. The picture is the ground, with the sky in blue. Places are in widths of the
// picture.
float sky(vec2 pixel)
{
    vec2 corner = floor(pixel - 0.5) + 0.5;
    vec2 share = pixel - corner;
    vec2 last = pictureSize() - 0.5;
    vec2 low = clamp(corner, vec2(0.5), last);
    vec2 high = clamp(corner + 1.0, vec2(0.5), last);
    return smoothstep(0.4, 0.6, mix(mix(texel(low).b, texel(vec2(high.x, low.y)).b, share.x),
                                    mix(texel(vec2(low.x, high.y)).b, texel(high).b, share.x),
                                    share.y));
}

vec3 random(vec2 cell)
{
    vec3 part = fract(vec3(cell.xyx) * vec3(0.1031, 0.1030, 0.0973));
    part += dot(part, part.yxz + 33.33);
    return fract((part.xxy + part.yzz) * part.zyx);
}

float stars(vec2 coord, float cells, float shown)
{
    vec2 place = coord * cells;
    vec3 chance = random(floor(place) + 200.0);
    float bright = smoothstep(1.0 - shown, 1.0, chance.z);
    bright *= bright;
    float far = length(fract(place) - 0.25 - 0.5 * chance.xy) / cells;
    float radius = (0.00035 + 0.0006 * bright) * starSize;
    return bright * (1.0 - smoothstep(radius * 0.4, radius * 1.4, far));
}

// Puts a color over another one, both with their opacity.
vec4 over(vec4 below, vec3 color, float opacity)
{
    float all = opacity + below.a * (1.0 - opacity);
    return vec4(mix(below.rgb * below.a, color, opacity) / max(all, 0.001), all);
}

vec4 shade(vec2 pixel, vec4 color)
{
    float seen = sky(pixel);
    vec2 coord = pixel / pictureSize().x;
    float height = sunHeight * 90.0;
    float low = clamp(coord.y / horizon, 0.0, 1.0);
    vec2 toSun = coord - vec2(sunX, sunY);
    float near = 0.45 + 0.55 * exp(-toSun.x * toSun.x * 6.0);

    // The painted sky stays the one of the day; the evening is over it, then the night.
    float evening = (1.0 - smoothstep(3.0, 13.0, height)) * smoothstep(-15.0, -5.0, height);
    float night = 1.0 - smoothstep(-12.0, 3.0, height);
    vec3 dark = mix(vec3(0.020, 0.040, 0.125), vec3(0.085, 0.135, 0.300), low * low);
    vec3 warm = mix(vec3(0.80, 0.33, 0.38), vec3(1.0, 0.62, 0.27), smoothstep(-6.0, 4.0, height));
    vec4 result = vec4(dark, night);
    float band = smoothstep(0.0, 0.85, low);
    result = over(result, mix(vec3(0.55, 0.38, 0.62), warm, band), evening * near * band);
    result.a *= depth;

    // The stars turn around the pole.
    vec2 around = coord - vec2(poleX, poleY);
    vec2 turned = vec2(around.x * turnCos - around.y * turnSin, around.x * turnSin + around.y * turnCos);
    float dim = (1.0 - smoothstep(-12.0, -4.0, height)) * depth * (1.0 - 0.6 * low);
    result = over(result, vec3(0.90, 0.94, 1.0), dim * max(stars(turned, 60.0, 0.5), 0.6 * stars(turned, 130.0, 0.5)));

    // The moon, a ball lit by the sun, with its darker seas.
    vec2 disc = (coord - vec2(moonX, moonY)) * vec2(1.0, -1.0) / 0.0105;
    float round = length(disc);
    float lunar = 1.0 - smoothstep(0.93, 1.05, round);
    vec3 side = vec3(disc, sqrt(max(0.0, 1.0 - round * round)));
    float lit = smoothstep(-0.05, 0.25, dot(side, vec3(limbX, limbY, limbZ)));
    float seas = smoothstep(0.55, 0.0, length(disc - vec2(-0.30, 0.32))) + smoothstep(0.42, 0.0, length(disc - vec2(0.32, 0.28)))
                 + smoothstep(0.5, 0.0, length(disc - vec2(-0.42, -0.18))) + smoothstep(0.3, 0.0, length(disc - vec2(0.12, -0.5)));
    float full = 0.5 + 0.5 * limbZ;
    float glow = full * full * exp(-max(0.0, round - 1.0) * 0.55) * 0.30 * dim;
    result = over(result, vec3(0.70, 0.80, 1.0), glow);
    result = over(result, vec3(0.05, 0.075, 0.17), lunar * dim * 0.9);
    vec3 grey = vec3(0.98, 0.97, 0.92) * (1.0 - 0.20 * min(1.0, seas));
    result = over(result, grey, lunar * lit * mix(0.55, 1.0, max(dim, night * depth)));

    // The sun, larger and redder when it is low.
    float down = 1.0 - smoothstep(0.0, 14.0, height);
    float radius = mix(0.0125, 0.0165, down);
    float away = length(toSun);
    vec3 fire = mix(vec3(1.0, 0.97, 0.80), vec3(1.0, 0.70, 0.34), down);
    float shining = smoothstep(-6.0, 0.0, height);
    float halo = 0.55 * exp(-max(0.0, away - radius) * 34.0) + 0.25 * exp(-max(0.0, away - radius) * 9.0);
    result = over(result, fire, halo * shining);
    vec3 core = mix(vec3(1.0, 1.0, 0.94), vec3(1.0, 0.88, 0.56), down);
    result = over(result, core, (1.0 - smoothstep(radius * 0.90, radius * 1.06, away)) * shining);
    return vec4(result.rgb, result.a * seen);
}
