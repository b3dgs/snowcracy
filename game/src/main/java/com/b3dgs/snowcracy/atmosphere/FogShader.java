/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.snowcracy.atmosphere;

import java.util.List;

import com.b3dgs.lionengine.render.CustomShader;
import com.b3dgs.lionengine.render.FilterParameter;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Draws the fog and the clouds from how high and how far the ground is. A display without a graphics card has none.
 */
final class FogShader implements CustomShader
{
    /** The share of the sky under clouds. */
    static final String CLOUDS = "clouds";
    /** How dark the clouds are. */
    static final String DARKNESS = "darkness";
    /** How much the distance fades. */
    static final String HAZE = "haze";
    /** How thick the fog of the valley is. */
    static final String VALLEY = "valley";
    /** The height of its top. */
    static final String VALLEY_TOP = "valleyTop";
    /** How thick the clouds on the summits are. */
    static final String SUMMITS = "summits";
    /** The height of their bottom. */
    static final String SUMMITS_BOTTOM = "summitsBottom";
    /** How far the wind carried the clouds, in widths of their picture. */
    static final String DRIFT = "drift";
    /** The file of the shader. */
    private static final ResourceKey FILE = new ResourceKey("shaders/fog.frag");
    /** The parameters, all from 0 to 1. */
    private static final List<FilterParameter> PARAMETERS = List.of(create(CLOUDS),
                                                                    create(DARKNESS),
                                                                    create(HAZE),
                                                                    create(VALLEY),
                                                                    create(VALLEY_TOP),
                                                                    create(SUMMITS),
                                                                    create(SUMMITS_BOTTOM),
                                                                    create(DRIFT));

    /**
     * Create the shader.
     */
    FogShader()
    {
        super();
    }

    /**
     * Create a parameter.
     * 
     * @param name Its name.
     * @return The parameter.
     */
    private static FilterParameter create(String name)
    {
        return new FilterParameter(name, 0, 0, 1);
    }

    @Override
    public ResourceKey getFragmentShader()
    {
        return FILE;
    }

    @Override
    public List<FilterParameter> getParameters()
    {
        return PARAMETERS;
    }
}
