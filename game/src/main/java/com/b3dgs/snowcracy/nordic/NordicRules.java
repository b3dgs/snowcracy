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
package com.b3dgs.snowcracy.nordic;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What the cross-country ski trails follow, read from a file.
 * 
 * @param depth The snow a trail needs, in centimeters.
 * @param covered The part of a trail that must have this snow.
 * @param share The cross-country skiers against all those who may come for a day.
 * @param kilometers The open trails that bring half of them, in kilometers.
 * @param room The skiers a kilometer takes in a day.
 * @param pass What a day costs them, in Flakes.
 * @param shops What each one leaves in the town, in Flakes.
 * @param care What grooming a kilometer costs a day, in Flakes.
 * @param pleasure What the trails add to the opinion of the guests who use them on a day without any lift.
 */
public record NordicRules(double depth, double covered, double share, double kilometers, double room, double pass,
                          double shops, double care, double pleasure)
{
    /** The format of the file. */
    public static final String FORMAT = "game.nordic";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The snow needed. */
    private static final Parameter<Double> DEPTH_KEY = SCHEMA.real("depth")
                                                             .description("Snow a trail needs, in cm.")
                                                             .min(1.0)
                                                             .required();
    /** The part that needs it. */
    private static final Parameter<Double> COVERED_KEY = SCHEMA.real("covered")
                                                               .description("Part of a trail that needs this snow.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The skiers who may come. */
    private static final Parameter<Double> SHARE_KEY = SCHEMA.real("share")
                                                             .description("Its skiers against all the day visitors.")
                                                             .min(0.0)
                                                             .required();
    /** The trails that bring half of them. */
    private static final Parameter<Double> KILOMETERS_KEY = SCHEMA.real("kilometers")
                                                                  .description("Trails that bring half of them, in km.")
                                                                  .min(1.0)
                                                                  .required();
    /** The room on a trail. */
    private static final Parameter<Double> ROOM_KEY = SCHEMA.real("room")
                                                            .description("Skiers a kilometer takes in a day.")
                                                            .min(1.0)
                                                            .required();
    /** The price of a day. */
    private static final Parameter<Double> PASS_KEY = SCHEMA.real("pass")
                                                            .description("Price of a day, in Flakes.")
                                                            .min(0.0)
                                                            .required();
    /** What is left in the town. */
    private static final Parameter<Double> SHOPS_KEY = SCHEMA.real("shops")
                                                             .description("What a skier leaves in the town, in Flakes.")
                                                             .min(0.0)
                                                             .required();
    /** The price of the grooming. */
    private static final Parameter<Double> CARE_KEY = SCHEMA.real("care")
                                                            .description("Grooming of a kilometer a day, in Flakes.")
                                                            .min(0.0)
                                                            .required();
    /** The opinion of the guests. */
    private static final Parameter<Double> PLEASURE_KEY = SCHEMA.real("pleasure")
                                                                .description("What a day without any lift gains.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws DefinitionException If it is invalid.
     */
    public static NordicRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final NordicRules rules = new NordicRules(DEPTH_KEY.readDouble(file),
                                                  COVERED_KEY.readDouble(file),
                                                  SHARE_KEY.readDouble(file),
                                                  KILOMETERS_KEY.readDouble(file),
                                                  ROOM_KEY.readDouble(file),
                                                  PASS_KEY.readDouble(file),
                                                  SHOPS_KEY.readDouble(file),
                                                  CARE_KEY.readDouble(file),
                                                  PLEASURE_KEY.readDouble(file));
        file.checkAllRead();
        return rules;
    }

    /**
     * Get the rules of a difficulty. Those who come follow the visitors of the resort, already weighed.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules.
     */
    public NordicRules weigh(Difficulty difficulty)
    {
        return new NordicRules(depth,
                               covered,
                               share,
                               kilometers,
                               room,
                               pass,
                               shops,
                               care * difficulty.getFactor(Weight.RUNNING),
                               pleasure);
    }
}
