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
package com.b3dgs.snowcracy.snowpark;

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What a snowpark follows, read from a file.
 * 
 * @param gentlest The least slope of a park, in percent.
 * @param steepest The most slope of a park, in percent.
 * @param gusts The gusts that close the jumps and the halfpipe, in kilometers by hour.
 * @param care What the shapers cost each day, as a share of the price of what is open.
 * @param again What the second feature of the same type still gives, then the third one of the second one, and so on.
 * @param enough The appeal that gives riders nearly two thirds of all they can wish.
 * @param features What each feature costs, needs and gives.
 */
public record ParkRules(double gentlest,
                        double steepest,
                        double gusts,
                        double care,
                        double again,
                        double enough,
                        Map<Feature, FeatureRule> features)
{
    /** The format of the file. */
    public static final String FORMAT = "game.snowpark";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The least appeal that is enough. */
    private static final double LEAST = 0.1;
    /** The members of the features. */
    private static final Schema FEATURE_SCHEMA = new Schema();
    /** The least slope. */
    private static final Parameter<Double> GENTLEST_KEY = SCHEMA.real("gentlest")
                                                                .description("Least slope of a park, in percent.")
                                                                .min(0.0)
                                                                .required();
    /** The most slope. */
    private static final Parameter<Double> STEEPEST_KEY = SCHEMA.real("steepest")
                                                                .description("Most slope of a park, in percent.")
                                                                .min(0.0)
                                                                .required();
    /** The gusts. */
    private static final Parameter<Double> GUSTS_KEY = SCHEMA.real("gusts")
                                                             .description("Gusts that close the jumps, in km/h.")
                                                             .min(0.0)
                                                             .required();
    /** The care. */
    private static final Parameter<Double> CARE_KEY = SCHEMA.real("care")
                                                            .description("Share of the price paid for a day of care.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The same feature again. */
    private static final Parameter<Double> AGAIN_KEY = SCHEMA.real("again")
                                                             .description("Appeal left to the same feature again.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** What is enough. */
    private static final Parameter<Double> ENOUGH_KEY = SCHEMA.real("enough")
                                                              .description("Appeal of a good park.")
                                                              .min(LEAST)
                                                              .required();
    /** Each feature, under its name in lower case. */
    private static final Map<Feature, Parameter<Configuration>> FEATURE_KEYS = createFeatures();
    /** The features. */
    private static final Parameter<Configuration> FEATURES_KEY = SCHEMA.object("features", FEATURE_SCHEMA)
                                                                       .description("What can be ridden.")
                                                                       .required();

    /**
     * Create the rules.
     */
    public ParkRules
    {
        features = Map.copyOf(features);
    }

    /**
     * Declare the features.
     * 
     * @return The member of each one.
     */
    private static Map<Feature, Parameter<Configuration>> createFeatures()
    {
        final Map<Feature, Parameter<Configuration>> members = new EnumMap<>(Feature.class);
        for (final Feature feature : Feature.values())
        {
            members.put(feature,
                        FEATURE_SCHEMA.object(feature.getName(), FeatureRule.SCHEMA)
                                      .description("This feature.")
                                      .required());
        }
        return members;
    }

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    public static ParkRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration all = FEATURES_KEY.read(file);
        final Map<Feature, FeatureRule> features = new EnumMap<>(Feature.class);
        FEATURE_KEYS.forEach((feature, member) -> features.put(feature, FeatureRule.read(member.read(all))));
        final ParkRules rules = new ParkRules(GENTLEST_KEY.readDouble(file),
                                              STEEPEST_KEY.readDouble(file),
                                              GUSTS_KEY.readDouble(file),
                                              CARE_KEY.readDouble(file),
                                              AGAIN_KEY.readDouble(file),
                                              ENOUGH_KEY.readDouble(file),
                                              features);
        file.checkAllRead();
        return rules;
    }

    /**
     * Get the rules of a difficulty, from these ones.
     * 
     * @param difficulty The difficulty.
     * @return The rules.
     */
    public ParkRules weigh(Difficulty difficulty)
    {
        final double building = difficulty.getFactor(Weight.BUILDING);
        final double running = difficulty.getFactor(Weight.RUNNING);
        final Map<Feature, FeatureRule> weighed = new EnumMap<>(Feature.class);
        features.forEach((feature, rule) -> weighed.put(feature, rule.weigh(building)));
        // The care is a share of the price, which is already weighed.
        final double share = building > 0 ? Math.min(1, care * running / building) : care;
        return new ParkRules(gentlest, steepest, gusts, share, again, enough, weighed);
    }

    /**
     * Get what a feature costs, needs and gives.
     * 
     * @param feature The feature.
     * @return Its rule.
     */
    public FeatureRule get(Feature feature)
    {
        return features.get(feature);
    }
}
