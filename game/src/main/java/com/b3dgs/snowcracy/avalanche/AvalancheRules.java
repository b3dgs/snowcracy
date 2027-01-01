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
package com.b3dgs.snowcracy.avalanche;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the danger of avalanches follows, read from a file.
 * 
 * @param settling The share of the recent snow still unstable a day later.
 * @param mild The same share when it does not freeze.
 * @param calm The gusts that move no snow, in kilometers per hour.
 * @param gale The gusts that move the most snow, in kilometers per hour.
 * @param drift What these gusts add to the recent snow, as a share of it.
 * @param thaw The recent snow a millimeter of thawed water or of rain counts for, in centimeters.
 * @param ground The snow under which nothing slides, in centimeters.
 * @param steep The slope that can slide, in percent.
 * @param gentle What the danger is multiplied by on a mountain without such a slope.
 * @param sheer What it is multiplied by on a mountain where all of it is so steep.
 * @param moderate The unstable snow of the second level, in centimeters.
 * @param considerable The one of the third level.
 * @param high The one of the fourth level.
 * @param veryHigh The one of the fifth level.
 */
public record AvalancheRules(double settling,
                             double mild,
                             double calm,
                             double gale,
                             double drift,
                             double thaw,
                             double ground,
                             double steep,
                             double gentle,
                             double sheer,
                             double moderate,
                             double considerable,
                             double high,
                             double veryHigh)
{
    /** The format of the file. */
    public static final String FORMAT = "game.avalanche";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The share of the recent snow still unstable a day later. */
    private static final Parameter<Double> SETTLING_KEY = SCHEMA.real("settling")
                                                                .description("Recent snow still unstable a day later.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The same share when it does not freeze. */
    private static final Parameter<Double> MILD_KEY = SCHEMA.real("mild")
                                                            .description("The same share when it does not freeze.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The gusts that move no snow, in kilometers per hour. */
    private static final Parameter<Double> CALM_KEY = SCHEMA.real("calm")
                                                            .description("Gusts that move no snow, in km/h.")
                                                            .min(0.0)
                                                            .required();
    /** The gusts that move the most snow, in kilometers per hour. */
    private static final Parameter<Double> GALE_KEY = SCHEMA.real("gale")
                                                            .description("Gusts that move the most snow, in km/h.")
                                                            .min(0.0)
                                                            .required();
    /** What these gusts add to the recent snow, as a share of it. */
    private static final Parameter<Double> DRIFT_KEY = SCHEMA.real("drift")
                                                             .description("Share of snow these gusts add.")
                                                             .min(0.0)
                                                             .required();
    /** The recent snow a millimeter of thawed water or of rain counts for, in centimeters. */
    private static final Parameter<Double> THAW_KEY = SCHEMA.real("thaw")
                                                            .description("Snow a millimeter of thaw counts for.")
                                                            .min(0.0)
                                                            .required();
    /** The snow under which nothing slides, in centimeters. */
    private static final Parameter<Double> GROUND_KEY = SCHEMA.real("ground")
                                                              .description("Snow under which nothing slides, in cm.")
                                                              .min(0.0)
                                                              .required();
    /** The slope that can slide, in percent. */
    private static final Parameter<Double> STEEP_KEY = SCHEMA.real("steep")
                                                             .description("Slope that can slide, in percent.")
                                                             .min(0.0)
                                                             .required();
    /** What the danger is multiplied by on a mountain without such a slope. */
    private static final Parameter<Double> GENTLE_KEY = SCHEMA.real("gentle")
                                                              .description("Factor without any steep slope.")
                                                              .min(0.0)
                                                              .required();
    /** What it is multiplied by on a mountain where all of it is so steep. */
    private static final Parameter<Double> SHEER_KEY = SCHEMA.real("sheer")
                                                             .description("Factor when all is steep.")
                                                             .min(0.0)
                                                             .required();
    /** The unstable snow of the second level, in centimeters. */
    private static final Parameter<Double> MODERATE_KEY = SCHEMA.real("moderate")
                                                                .description("Unstable snow of the level 2, in cm.")
                                                                .min(0.0)
                                                                .required();
    /** The one of the third level. */
    private static final Parameter<Double> CONSIDERABLE_KEY = SCHEMA.real("considerable")
                                                                    .description("Unstable snow of the level 3, in cm.")
                                                                    .min(0.0)
                                                                    .required();
    /** The one of the fourth level. */
    private static final Parameter<Double> HIGH_KEY = SCHEMA.real("high")
                                                            .description("Unstable snow of the level 4, in cm.")
                                                            .min(0.0)
                                                            .required();
    /** The one of the fifth level. */
    private static final Parameter<Double> VERY_HIGH_KEY = SCHEMA.real("very_high")
                                                                 .description("Unstable snow of the level 5, in cm.")
                                                                 .min(0.0)
                                                                 .required();

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws DefinitionException If it is invalid.
     */
    public static AvalancheRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final AvalancheRules rules = new AvalancheRules(SETTLING_KEY.readDouble(file),
                                                        MILD_KEY.readDouble(file),
                                                        CALM_KEY.readDouble(file),
                                                        GALE_KEY.readDouble(file),
                                                        DRIFT_KEY.readDouble(file),
                                                        THAW_KEY.readDouble(file),
                                                        GROUND_KEY.readDouble(file),
                                                        STEEP_KEY.readDouble(file),
                                                        GENTLE_KEY.readDouble(file),
                                                        SHEER_KEY.readDouble(file),
                                                        MODERATE_KEY.readDouble(file),
                                                        CONSIDERABLE_KEY.readDouble(file),
                                                        HIGH_KEY.readDouble(file),
                                                        VERY_HIGH_KEY.readDouble(file));
        file.checkAllRead();
        if (rules.calm >= rules.gale)
        {
            throw new DefinitionException("The gale is stronger than the calm", FORMAT, GALE_KEY.getName());
        }
        if (rules.moderate >= rules.considerable || rules.considerable >= rules.high || rules.high >= rules.veryHigh)
        {
            throw new DefinitionException("Each level needs more snow than the one before",
                                          FORMAT,
                                          CONSIDERABLE_KEY.getName());
        }
        return rules;
    }

    /**
     * Get the level of an amount of unstable snow.
     * 
     * @param snow The snow, in centimeters.
     * @return The level.
     */
    DangerLevel getLevel(double snow)
    {
        final DangerLevel level;
        if (snow >= veryHigh)
        {
            level = DangerLevel.VERY_HIGH;
        }
        else if (snow >= high)
        {
            level = DangerLevel.HIGH;
        }
        else if (snow >= considerable)
        {
            level = DangerLevel.CONSIDERABLE;
        }
        else
        {
            level = snow >= moderate ? DangerLevel.MODERATE : DangerLevel.LOW;
        }
        return level;
    }
}
