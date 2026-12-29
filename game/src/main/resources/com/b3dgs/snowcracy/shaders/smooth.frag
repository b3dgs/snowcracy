// Mixes the four nearest pixels. Those outside the picture are the ones of its edge.
vec4 pick(vec2 pixel)
{
    vec4 found = texel(clamp(pixel, vec2(0.5), pictureSize() - 0.5));
    return vec4(found.rgb * found.a, found.a);
}

vec4 shade(vec2 pixel, vec4 color)
{
    vec2 corner = floor(pixel - 0.5) + 0.5;
    vec2 share = pixel - corner;
    vec4 mixed = mix(mix(pick(corner), pick(corner + vec2(1.0, 0.0)), share.x),
                     mix(pick(corner + vec2(0.0, 1.0)), pick(corner + vec2(1.0, 1.0)), share.x),
                     share.y);
    return mixed.a > 0.0 ? vec4(mixed.rgb / mixed.a, mixed.a) : vec4(0.0);
}
