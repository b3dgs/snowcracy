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

/**
 * What a resort asks to merge with another one instead of being bought.
 * 
 * @param reputation The least reputation of the resort it joins, from 0 to 100.
 * @param share What its owners keep of all that it earns, from 0 to 1.
 */
public record MergerRules(double reputation, double share)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least reputation. */
    private static final Parameter<Double> REPUTATION_KEY = SCHEMA.real("reputation")
                                                                  .description("Least reputation to merge.")
                                                                  .min(0.0)
                                                                  .max(100.0)
                                                                  .required();
    /** What the owners keep. */
    private static final Parameter<Double> SHARE_KEY = SCHEMA.real("share")
                                                             .description("What the owners keep of the income.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();

    /** The parts of a whole. */
    private static final double PERCENT = 100;

    /**
     * Get what a resort that is not worth the usual one asks.
     * 
     * @param worth What it is worth against the usual one, from 0 to 1.
     * @return The same reputation, and that much of the share, in whole percents.
     */
    MergerRules scale(double worth)
    {
        return new MergerRules(reputation, Math.round(PERCENT * share * worth) / PERCENT);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static MergerRules read(Configuration file)
    {
        return new MergerRules(REPUTATION_KEY.readDouble(file), SHARE_KEY.readDouble(file));
    }
}
