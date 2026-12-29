// The light of the hour on the mountain, which the frame is multiplied by. The picture is the ground: its height in red, the
// sky in blue. The detail is the direction each slope looks at: to the right in red, away in green. The pixels are mixed
// here, since the pictures are read without smoothing.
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

vec2 facing(vec2 pixel)
{
    vec2 size = pictureSize();
    vec2 corner = floor(pixel - 0.5) + 0.5;
    vec2 share = pixel - corner;
    vec2 low = clamp(corner, vec2(0.5), size - 0.5) / size;
    vec2 high = clamp(corner + 1.0, vec2(0.5), size - 0.5) / size;
    return mix(mix(detail(low).rg, detail(vec2(high.x, low.y)).rg, share.x),
               mix(detail(vec2(low.x, high.y)).rg, detail(high).rg, share.x),
               share.y) * 2.0 - 1.0;
}

vec4 shade(vec2 pixel, vec4 color)
{
    vec4 ground = place(pixel);
    vec2 slope = facing(pixel);
    float up = sqrt(max(0.0, 1.0 - dot(slope, slope)));
    float faced = slope.x * sourceX + slope.y * sourceY + up * sourceZ;
    float lit = smoothstep(-0.05, 0.4, faced) * smoothstep(reach - 0.15, reach + 0.15, ground.r);
    vec3 light = mix(vec3(shadeRed, shadeGreen, shadeBlue), vec3(litRed, litGreen, litBlue), lit);
    // A bit over the ridges, so that no edge stays as light as the day.
    return vec4(light, 1.0 - smoothstep(0.7, 1.0, ground.b));
}
