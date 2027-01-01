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
    /** The light on the clouds: red, green, blue. */
    static final List<String> LIT = List.of("litRed", "litGreen", "litBlue");
    /** The light under them: red, green, blue. */
    static final List<String> SHADE = List.of("shadeRed", "shadeGreen", "shadeBlue");
    /** How high the shadow of the ranges around is. */
    static final String REACH = "reach";
    /** The number of the panel of the map, whose clouds go on from the one beside it. */
    static final String PANEL = "panel";
    /** The share of the wind that is seen on the lowest ground. */
    static final String WIND_LOW = "windLow";
    /** The share of the wind that is seen on the highest ground. */
    static final String WIND_HIGH = "windHigh";
    /** The height from which there is snow on the ground. */
    static final String SNOW_LINE = "snowLine";
    /** How much of the snow the wind takes is shown. */
    static final String SNOW = "snow";
    /** 1 for what is in front of the runs and the lifts, 0 for what is behind them. */
    static final String FRONT = "front";
    /** The largest value of the shadow. */
    private static final float MOST = 2;
    /** The file of the shader. */
    private static final ResourceKey FILE = new ResourceKey("shaders/fog.frag");
    /** The parameters, from 0 to 1 but for the shadow and the panel. */
    private static final List<FilterParameter> PARAMETERS = List.of(create(CLOUDS),
                                                                    create(DARKNESS),
                                                                    create(HAZE),
                                                                    create(VALLEY),
                                                                    create(VALLEY_TOP),
                                                                    create(SUMMITS),
                                                                    create(SUMMITS_BOTTOM),
                                                                    create(DRIFT),
                                                                    create(LIT.get(0)),
                                                                    create(LIT.get(1)),
                                                                    create(LIT.get(2)),
                                                                    create(SHADE.get(0)),
                                                                    create(SHADE.get(1)),
                                                                    create(SHADE.get(2)),
                                                                    new FilterParameter(REACH, 0, -MOST, MOST),
                                                                    new FilterParameter(PANEL, 0, -1, 1),
                                                                    new FilterParameter(WIND_LOW, 0, -MOST, MOST),
                                                                    new FilterParameter(WIND_HIGH, 0, -MOST, MOST),
                                                                    new FilterParameter(SNOW_LINE, 0, -MOST, MOST),
                                                                    create(SNOW),
                                                                    create(FRONT));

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
