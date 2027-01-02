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
package com.b3dgs.snowcracy.economy;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What a resort for sale is worth against the usual one, for what its snow and its runs bring: the sun takes the snow
 * of some sides sooner, and the steeper runs behind a ridge draw fewer people.
 * 
 * @param north What one that looks at the north is worth, from 0 to 1.
 * @param east What one that looks at the east is worth, from 0 to 1.
 * @param south What one that looks at the south is worth, from 0 to 1.
 * @param west What one that looks at the west is worth, from 0 to 1.
 * @param ridge What the worth of one behind a ridge is multiplied by, from 0 to 1.
 */
public record WorthRules(double north, double east, double south, double west, double ridge)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** Worth on the north. */
    private static final Parameter<Double> NORTH_KEY = declare("north", "Worth of a resort that looks at the north.");
    /** Worth on the east. */
    private static final Parameter<Double> EAST_KEY = declare("east", "Worth of a resort that looks at the east.");
    /** Worth on the south. */
    private static final Parameter<Double> SOUTH_KEY = declare("south", "Worth of a resort that looks at the south.");
    /** Worth on the west. */
    private static final Parameter<Double> WEST_KEY = declare("west", "Worth of a resort that looks at the west.");
    /** Worth behind a ridge. */
    private static final Parameter<Double> RIDGE_KEY = declare("ridge", "What the worth behind a ridge is times by.");

    /**
     * Declare a share.
     * 
     * @param name Its name.
     * @param description What it is.
     * @return The member.
     */
    private static Parameter<Double> declare(String name, String description)
    {
        return SCHEMA.real(name).description(description).min(0.0).max(1.0).required();
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static WorthRules read(Configuration file)
    {
        return new WorthRules(NORTH_KEY.readDouble(file),
                              EAST_KEY.readDouble(file),
                              SOUTH_KEY.readDouble(file),
                              WEST_KEY.readDouble(file),
                              RIDGE_KEY.readDouble(file));
    }

    /**
     * Get what the resort of a ground is worth against the usual one.
     * 
     * @param ground The ground, beside the one of the first resort or behind its ridge.
     * @return The worth, from 0 to 1.
     */
    public double get(Terrain ground)
    {
        final Exposure face = ground.getSettings().exposure();
        return ground.isOpposite() ? getBehind(face) : getBeside(face);
    }

    /**
     * Get what a resort beside the first one is worth against the usual one.
     * 
     * @param face The direction its main face looks at.
     * @return The worth, from 0 to 1.
     */
    public double getBeside(Exposure face)
    {
        return switch (face)
        {
            case NORTH -> north;
            case EAST -> east;
            case SOUTH -> south;
            case WEST -> west;
        };
    }

    /**
     * Get what a resort behind the ridge of the first one is worth against the usual one.
     * 
     * @param face The direction its main face looks at.
     * @return The worth, from 0 to 1.
     */
    public double getBehind(Exposure face)
    {
        return ridge * getBeside(face);
    }
}
