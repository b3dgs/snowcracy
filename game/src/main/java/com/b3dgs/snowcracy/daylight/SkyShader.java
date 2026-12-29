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
package com.b3dgs.snowcracy.daylight;

import java.util.List;

import com.b3dgs.lionengine.render.CustomShader;
import com.b3dgs.lionengine.render.FilterParameter;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Draws the sky of the hour behind the mountain: its colors, the sun, the moon and the stars. Places are in widths of
 * the picture. A display without a graphics card keeps the painted sky.
 */
final class SkyShader implements CustomShader
{
    /** The column of the sun. */
    static final String SUN_X = "sunX";
    /** The line of the sun. */
    static final String SUN_Y = "sunY";
    /** The height of the sun, in quarters of a turn. */
    static final String HEIGHT = "sunHeight";
    /** The column of the moon. */
    static final String MOON_X = "moonX";
    /** The line of the moon. */
    static final String MOON_Y = "moonY";
    /** The part to the right of the direction from the moon to the sun. */
    static final String LIMB_X = "limbX";
    /** The part up of this direction. */
    static final String LIMB_Y = "limbY";
    /** The part of this direction towards the viewer. */
    static final String LIMB_Z = "limbZ";
    /** The column of the point the stars turn around. */
    static final String POLE_X = "poleX";
    /** The line of the point the stars turn around. */
    static final String POLE_Y = "poleY";
    /** The cosine of the turn of the stars. */
    static final String TURN_COS = "turnCos";
    /** The sine of the turn of the stars. */
    static final String TURN_SIN = "turnSin";
    /** How much of the night is shown. */
    static final String DEPTH = "depth";
    /** The size of the stars: smaller on a map seen closer. */
    static final String SIZE = "starSize";
    /** The line of the horizon. */
    static final String HORIZON = "horizon";
    /** The largest value of a parameter. */
    private static final float MOST = 4;
    /** The file of the shader. */
    private static final ResourceKey FILE = new ResourceKey("shaders/sky.frag");
    /** The parameters. */
    private static final List<FilterParameter> PARAMETERS = List.of(create(SUN_X),
                                                                    create(SUN_Y),
                                                                    create(HEIGHT),
                                                                    create(MOON_X),
                                                                    create(MOON_Y),
                                                                    create(LIMB_X),
                                                                    create(LIMB_Y),
                                                                    create(LIMB_Z),
                                                                    create(POLE_X),
                                                                    create(POLE_Y),
                                                                    create(TURN_COS),
                                                                    create(TURN_SIN),
                                                                    create(DEPTH),
                                                                    create(SIZE),
                                                                    create(HORIZON));

    /**
     * Create the shader.
     */
    SkyShader()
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
        return new FilterParameter(name, 0, -MOST, MOST);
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
