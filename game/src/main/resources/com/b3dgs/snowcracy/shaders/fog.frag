// The fog and the clouds. The picture is the ground: its height in red, its depth in green, the sky in blue, and it is
// half transparent beside a ridge. The detail is the clouds: large ones in red, thin ones in green, those of the sky in
// blue. The pixels are mixed here, since the pictures are read without smoothing.
vec4 place(vec2 pixel)
{
    vec2 corner = floor(pixel - 0.5) + 0.5;
    vec2 share = pixel - corner;
    vec2 last = pictureSize() - 0.5;
    vec2 low = clamp(corner, vec2(0.5), last);
    vec2 high = clamp(corner + 1.0, vec2(0.5), last);
    return mix(mix(texel(low), texel(vec2(high.x, low.y)), share.x),
               mix(texel(vec2(low.x, high.y)), texel(high), share.x),
               share.y);
}

vec4 cloud(vec2 coord)
{
    vec2 pixel = coord * 512.0 - 0.5;
    vec2 corner = (floor(pixel) + 0.5) / 512.0;
    vec2 share = fract(pixel);
    share = share * share * (3.0 - 2.0 * share);
    float next = 1.0 / 512.0;
    return mix(mix(detail(corner), detail(corner + vec2(next, 0.0)), share.x),
               mix(detail(corner + vec2(0.0, next)), detail(corner + vec2(next, next)), share.x),
               share.y);
}

// How much of the wind is seen at a height: as Air does.
float blow(float height)
{
    return smoothstep(0.05, 0.5, mix(windLow, windHigh, height));
}

// Whether there is snow on the ground at a height.
float white(float height)
{
    return smoothstep(snowLine - 0.02, snowLine + 0.08, height);
}

// How much of a plume is enough to see it whole.
const float FULL = 1.0 / 3.0;

// The snow the wind takes from a ridge, on the sky or on a mountain farther behind: how much of it comes here from the
// ridges on the left. The far range has none. Each ridge costs four readings of the picture, a lot without a graphics
// card: the class Ridges, which follows this function, tells where there is none to look for, and the next ones, always
// weaker, are left as soon as they cannot change what is seen.
float plume(vec2 pixel, vec4 ground, float thin)
{
    float most = 0.0;
    vec2 step = vec2(pictureSize().x * 0.012, 0.0);
    for (int i = 1; i <= 8; i++)
    {
        float far = (float(i) - 0.5 + thin) / 8.5;
        if (most >= min(FULL, 1.0 - far))
        {
            break;
        }
        vec2 from = pixel - step * float(i) + vec2(0.0, step.x * far * (1.6 - 2.0 * thin));
        vec4 ridge = place(max(from, vec2(0.5)));
        float apart = max(smoothstep(0.3, 0.7, ground.b), smoothstep(0.02, 0.06, ground.g - ridge.g));
        float solid = 1.0 - smoothstep(0.3, 0.7, ridge.b);
        most = max(most, apart * solid * blow(ridge.r) * white(ridge.r) * (1.0 - far) * (1.0 - smoothstep(0.26, 0.42, ridge.g)));
    }
    return most;
}

vec4 shade(vec2 pixel, vec4 color)
{
    vec4 ground = place(pixel);
    float height = ground.r;
    float sky = smoothstep(0.4, 0.6, ground.b);
    // The clouds go on from a panel of the map to the next one.
    vec2 coord = pixel / pictureSize().x + vec2(panel, 0.0);

    // Nothing to compute where the air is clear: most of the map on most of the days.
    bool covering = front < 0.5 && clouds > 0.0 && sky > 0.0;
    float blowing = windHigh > 0.0 ? blow(height) * white(height) * (1.0 - sky) : 0.0;
    bool ridge = windHigh > 0.0 && texel(pixel).a < 0.75;
    if (!covering && !ridge && blowing <= 0.0 && valley + summits + haze <= 0.0)
    {
        return vec4(0.0);
    }

    // The banks seem flatter and smaller far away.
    vec2 bank = coord * vec2(1.6, 2.6) * (1.0 + ground.g * (1.0 - sky));
    float large = cloud(bank - vec2(drift, 0.0)).r;
    float thin = cloud(bank * 2.0 - vec2(drift * 3.0, 0.37)).g;
    float shape = large * 0.68 + thin * 0.32;

    float top = valleyTop + (shape - 0.5) * 0.3;
    float low = valley * (1.0 - smoothstep(top - 0.09, top + 0.03, height)) * (0.78 + 0.3 * shape);
    float bottom = summitsBottom + (0.5 - shape) * 0.55;
    float high = summits * smoothstep(bottom, bottom + 0.2, height) * (0.6 + 0.6 * shape);
    float far = haze * (0.12 + 0.88 * smoothstep(0.1, 0.5, ground.g)) * (0.6 + 0.6 * shape);
    float hidden = 1.0 - (1.0 - clamp(low, 0.0, 1.0)) * (1.0 - clamp(high, 0.0, 1.0)) * (1.0 - far);

    // The wind, only at the heights where it is strong: bands of snow that run over the ground, and plumes on the ridges.
    float wind = 0.0;
    float band = 0.0;
    if (ridge || blowing > 0.0)
    {
        vec2 run = vec2(coord.x * 1.5 - drift * 8.0, coord.y * 11.0 + large * 0.6);
        band = smoothstep(0.35, 0.75, cloud(run).g);
        wind = blowing * (0.5 + 0.5 * band);
        if (ridge)
        {
            float gust = cloud(run * vec2(2.0, 1.0)).g;
            wind = max(wind, min(1.0, plume(pixel, ground, gust) / FULL) * (0.45 + 0.55 * smoothstep(0.3, 0.6, gust)));
        }
    }

    vec2 above = coord * vec2(2.4, 3.6);
    float cover = 0.0;
    if (covering)
    {
        cover = cloud(above - vec2(drift, 0.11)).b * 0.75 + thin * 0.25;
    }
    float covered = smoothstep(1.02 - clouds, 1.32 - clouds, cover + 0.12) * min(1.0, clouds * 2.0);

    // White where the light comes on them, blue as the shadows of the map elsewhere.
    vec3 light = mix(vec3(1.0, 1.0, 1.0), vec3(0.80, 0.85, 0.91), darkness);
    vec3 shadow = mix(vec3(0.72, 0.82, 0.94), vec3(0.50, 0.58, 0.69), darkness);
    vec3 shaded = vec3(shadeRed, shadeGreen, shadeBlue);
    light *= mix(shaded, vec3(litRed, litGreen, litBlue), smoothstep(reach - 0.15, reach + 0.15, height));
    shadow *= shaded;
    vec3 fog = mix(shadow, light, smoothstep(0.25, 0.7, shape));
    vec3 clouded = mix(light, shadow, smoothstep(0.35, 0.95, cover) * 0.8);
    // Bluer than the snow of the map on the ground, white on the sky.
    vec3 blown = mix(mix(shadow, light, band * band), light, max(sky, smoothstep(0.26, 0.42, ground.g) * 0.7));
    // Most of it is behind what is on the map, which is still read through the rest.
    float powder = wind * snow * 0.6;
    float mist = clamp(hidden * 0.92, 0.0, 1.0) * (1.0 - sky);
    if (front > 0.5)
    {
        powder = wind * snow * 0.4;
        mist = (0.5 * clamp(low, 0.0, 1.0) + 0.25 * clamp(high, 0.0, 1.0)) * (1.0 - sky);
    }
    float total = 1.0 - (1.0 - mist) * (1.0 - powder);
    vec3 air = mix(fog, blown, powder / max(total, 0.001));
    float over = covered * sky * (1.0 - front);
    return vec4(mix(air, clouded, over / max(over + total, 0.001)), 1.0 - (1.0 - total) * (1.0 - over));
}
