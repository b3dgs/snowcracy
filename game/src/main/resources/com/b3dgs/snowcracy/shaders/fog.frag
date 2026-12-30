// The fog and the clouds. The picture is the ground: its height in red, its depth in green, the sky in blue. The detail
// is the clouds: large ones in red, thin ones in green, those of the sky in blue. The pixels are mixed here, since the
// pictures are read without smoothing.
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

vec4 shade(vec2 pixel, vec4 color)
{
    vec4 ground = place(pixel);
    float height = ground.r;
    float sky = smoothstep(0.4, 0.6, ground.b);
    // The clouds go on from a panel of the map to the next one.
    vec2 coord = pixel / pictureSize().x + vec2(panel, 0.0);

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

    vec2 above = coord * vec2(2.4, 3.6);
    float cover = cloud(above - vec2(drift, 0.11)).b * 0.75 + thin * 0.25;
    float covered = smoothstep(1.02 - clouds, 1.32 - clouds, cover + 0.12) * min(1.0, clouds * 2.0);

    // White where the light comes on them, blue as the shadows of the map elsewhere.
    vec3 light = mix(vec3(1.0, 1.0, 1.0), vec3(0.80, 0.85, 0.91), darkness);
    vec3 shadow = mix(vec3(0.72, 0.82, 0.94), vec3(0.50, 0.58, 0.69), darkness);
    vec3 shaded = vec3(shadeRed, shadeGreen, shadeBlue);
    light *= mix(shaded, vec3(litRed, litGreen, litBlue), smoothstep(reach - 0.15, reach + 0.15, height));
    shadow *= shaded;
    vec3 fog = mix(shadow, light, smoothstep(0.25, 0.7, shape));
    vec3 clouded = mix(light, shadow, smoothstep(0.35, 0.95, cover) * 0.8);
    return vec4(mix(fog, clouded, sky), mix(hidden * 0.92, covered, sky));
}
