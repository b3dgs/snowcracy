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
package com.b3dgs.snowcracy.events;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What an event changes while it lasts.
 * 
 * @param day What the visitors who come for the day are multiplied by.
 * @param stay What the visitors who come to stay are multiplied by.
 * @param mood What the opinion of a day is multiplied by, from 0 to 1.
 * @param energy What the electricity of the lifts and of the snow cannons is multiplied by.
 * @param money What the resort gets once, when it starts, in Flakes.
 * @param reputation What is added to the reputation once, when it starts.
 */
public record Effect(double day, double stay, double mood, double energy, double money, double reputation)
{
    /** Nothing changes. */
    public static final Effect NONE = new Effect(1, 1, 1, 1, 0, 0);
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The visitors of the day. */
    private static final Parameter<Double> DAY_KEY = createFactor("day", "Factor of the visitors for a day.");
    /** The visitors who stay. */
    private static final Parameter<Double> STAY_KEY = createFactor("stay", "Factor of the visitors who stay.");
    /** The opinion. */
    private static final Parameter<Double> MOOD_KEY = SCHEMA.real("mood")
                                                            .description("Factor of the opinion of a day.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .defaultValue(1.0);
    /** The electricity. */
    private static final Parameter<Double> ENERGY_KEY = createFactor("energy", "Factor of the electricity.");
    /** The money. */
    private static final Parameter<Double> MONEY_KEY = SCHEMA.real("money")
                                                             .description("Money received when it starts.")
                                                             .min(0.0)
                                                             .defaultValue(0.0);
    /** The reputation. */
    private static final Parameter<Double> REPUTATION_KEY = SCHEMA.real("reputation")
                                                                  .description("Change of the reputation.")
                                                                  .defaultValue(0.0);

    /**
     * Declare a factor.
     * 
     * @param name Its name.
     * @param description What it is.
     * @return The member, 1 when it is not in the file.
     */
    private static Parameter<Double> createFactor(String name, String description)
    {
        return SCHEMA.real(name).description(description).min(0.0).defaultValue(1.0);
    }

    /**
     * Read an effect.
     * 
     * @param file The object.
     * @return The effect.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static Effect read(Configuration file)
    {
        return new Effect(DAY_KEY.readDouble(file),
                          STAY_KEY.readDouble(file),
                          MOOD_KEY.readDouble(file),
                          ENERGY_KEY.readDouble(file),
                          MONEY_KEY.readDouble(file),
                          REPUTATION_KEY.readDouble(file));
    }
}
