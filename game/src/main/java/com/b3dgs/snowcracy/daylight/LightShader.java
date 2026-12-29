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
 * Gives the mountain the light of the hour, from the direction each slope looks at. A display without a graphics card
 * keeps the light of the middle of the day.
 */
final class LightShader implements CustomShader
{
    /** What is lit: red, green, blue. */
    static final List<String> LIT = List.of("litRed", "litGreen", "litBlue");
    /** What is not lit: red, green, blue. */
    static final List<String> SHADE = List.of("shadeRed", "shadeGreen", "shadeBlue");
    /** The part of the light to the right. */
    static final String X = "sourceX";
    /** The part of the light away from the viewer. */
    static final String Y = "sourceY";
    /** The part of the light up. */
    static final String Z = "sourceZ";
    /** How high the shadow of the ranges around is. */
    static final String REACH = "reach";
    /** The largest value of a parameter. */
    private static final float MOST = 2;
    /** The file of the shader. */
    private static final ResourceKey FILE = new ResourceKey("shaders/light.frag");
    /** The parameters. */
    private static final List<FilterParameter> PARAMETERS = List.of(create(LIT.get(0)),
                                                                    create(LIT.get(1)),
                                                                    create(LIT.get(2)),
                                                                    create(SHADE.get(0)),
                                                                    create(SHADE.get(1)),
                                                                    create(SHADE.get(2)),
                                                                    create(X),
                                                                    create(Y),
                                                                    create(Z),
                                                                    create(REACH));

    /**
     * Create the shader.
     */
    LightShader()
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
