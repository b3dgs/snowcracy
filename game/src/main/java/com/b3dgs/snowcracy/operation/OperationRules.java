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
package com.b3dgs.snowcracy.operation;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunProfile;

/**
 * When lifts and runs open by themselves, read from a file.
 * 
 * @param runDepth The snow a run needs, in centimeters.
 * @param orderDepth The snow a run needs when the player opens it, in centimeters.
 * @param routeDepth The snow a ski route needs, in centimeters: nobody brings or flattens any.
 * @param routeSteep The slope from which a ski route closes one level of danger of avalanches earlier, in percent.
 * @param dragDepth The snow a drag lift needs on its way, in centimeters.
 * @param cover The share of a run that must have this snow, from 0 to 1: the grooming brings some to the rest.
 * @param grooming What makes the runs need the groomers.
 * @param icyShare The share of the hours of skiing with ice from which a run can be dangerous, from 0 to 1.
 * @param icySlopes The steepest slope the skiers of each level hold on when it is icy, in percent.
 * @param gusts The strongest gusts each kind of lift runs in, in kilometers per hour.
 */
public record OperationRules(double runDepth,
                             double orderDepth,
                             double routeDepth,
                             double routeSteep,
                             double dragDepth,
                             double cover,
                             GroomingRules grooming,
                             double icyShare,
                             Map<Grade, Double> icySlopes,
                             Map<LiftType, Double> gusts)
{
    /** The format of the file. */
    public static final String FORMAT = "game.operation";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the gusts. */
    private static final Schema GUSTS_SCHEMA = new Schema();
    /** The gusts each kind of lift runs in, each kind under its name in lower case. */
    private static final Map<LiftType, Parameter<Double>> LIMITS = createLimits();
    /** The snow a run needs. */
    private static final Parameter<Double> RUN_DEPTH = SCHEMA.real("runDepth")
                                                             .description("Snow a run needs, in cm.")
                                                             .min(0.0)
                                                             .required();
    /** The snow a run needs when the player opens it. */
    private static final Parameter<Double> ORDER_DEPTH = SCHEMA.real("orderDepth")
                                                               .description("Snow a run opened by hand needs, in cm.")
                                                               .min(0.0)
                                                               .required();
    /** The snow a ski route needs. */
    private static final Parameter<Double> ROUTE_DEPTH = SCHEMA.real("routeDepth")
                                                               .description("Snow a ski route needs, in cm.")
                                                               .min(0.0)
                                                               .required();
    /** The slope from which a ski route closes earlier. */
    private static final Parameter<Double> ROUTE_STEEP = SCHEMA.real("routeSteep")
                                                               .description("Slope of a steep ski route, in %.")
                                                               .min(0.0)
                                                               .required();
    /** The snow a drag lift needs. */
    private static final Parameter<Double> DRAG_DEPTH = SCHEMA.real("dragLiftDepth")
                                                              .description("Snow a drag lift needs, in cm.")
                                                              .min(0.0)
                                                              .required();
    /** The share of a run that must have this snow. */
    private static final Parameter<Double> COVER_KEY = SCHEMA.real("cover")
                                                             .description("Share of a run that must have this snow.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** What makes the runs need the groomers. */
    private static final Parameter<Configuration> GROOMING_KEY = SCHEMA.object("grooming", GroomingRules.SCHEMA)
                                                                       .description("Need of grooming of the runs.")
                                                                       .required();
    /** The share of the day with ice. */
    private static final Parameter<Double> ICY_SHARE = SCHEMA.real("icyShare")
                                                             .description("Share of the day with ice to be dangerous.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The members of the slopes on ice. */
    private static final Schema ICY_SCHEMA = new Schema();
    /** The steepest slope of each level on ice, each level under its name in lower case. */
    private static final Map<Grade, Parameter<Double>> ICY_LIMITS = createSlopes();
    /** The steepest slopes on ice. */
    private static final Parameter<Configuration> ICY_KEY = SCHEMA.object("icySlopes", ICY_SCHEMA)
                                                                  .description("Steepest icy slope by level, in %.")
                                                                  .required();
    /** The gusts each kind of lift runs in. */
    private static final Parameter<Configuration> GUSTS_KEY = SCHEMA.object("gusts", GUSTS_SCHEMA)
                                                                    .description("Gusts each lift runs in, in km/h.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public OperationRules
    {
        icySlopes = Map.copyOf(icySlopes);
        gusts = Map.copyOf(gusts);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static OperationRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration limits = GUSTS_KEY.read(file);
        final Map<LiftType, Double> gusts = new EnumMap<>(LiftType.class);
        LIMITS.forEach((type, limit) -> gusts.put(type, limit.read(limits)));
        final Configuration slopes = ICY_KEY.read(file);
        final Map<Grade, Double> icy = new EnumMap<>(Grade.class);
        ICY_LIMITS.forEach((grade, limit) -> icy.put(grade, limit.read(slopes)));
        final OperationRules rules = new OperationRules(RUN_DEPTH.readDouble(file),
                                                        ORDER_DEPTH.readDouble(file),
                                                        ROUTE_DEPTH.readDouble(file),
                                                        ROUTE_STEEP.readDouble(file),
                                                        DRAG_DEPTH.readDouble(file),
                                                        COVER_KEY.readDouble(file),
                                                        GroomingRules.read(GROOMING_KEY.read(file)),
                                                        ICY_SHARE.readDouble(file),
                                                        icy,
                                                        gusts);
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the gusts each kind of lift runs in.
     * 
     * @return The members.
     */
    private static Map<LiftType, Parameter<Double>> createLimits()
    {
        final Map<LiftType, Parameter<Double>> limits = new EnumMap<>(LiftType.class);
        for (final LiftType type : LiftType.values())
        {
            limits.put(type,
                       GUSTS_SCHEMA.real(type.name().toLowerCase(Locale.ENGLISH))
                                   .description("Strongest gusts it runs in, in km/h.")
                                   .min(0.0)
                                   .required());
        }
        return limits;
    }

    /**
     * Declare the steepest slope of each level on ice.
     * 
     * @return The members.
     */
    private static Map<Grade, Parameter<Double>> createSlopes()
    {
        final Map<Grade, Parameter<Double>> slopes = new EnumMap<>(Grade.class);
        for (final Grade grade : Grade.values())
        {
            slopes.put(grade,
                       ICY_SCHEMA.real(grade.name().toLowerCase(Locale.ENGLISH))
                                 .description("Steepest icy slope its skiers hold on, in %.")
                                 .min(0.0)
                                 .required());
        }
        return slopes;
    }

    /**
     * Get the steepest slope the skiers of a level hold on when it is icy.
     * 
     * @param grade The level.
     * @return The slope, in percent.
     */
    public double getIcySlope(Grade grade)
    {
        return icySlopes.get(grade).doubleValue();
    }

    /**
     * Get the strongest gusts a kind of lift runs in.
     * 
     * @param type The kind of lift.
     * @return The gusts, in kilometers per hour.
     */
    public double getGusts(LiftType type)
    {
        return gusts.get(type).doubleValue();
    }

    /**
     * Get the snow a run needs to open by itself.
     * 
     * @param run The run.
     * @return The depth, in centimeters.
     */
    public double getDepth(Run run)
    {
        return run.grade().isRoute() ? routeDepth : runDepth;
    }

    /**
     * Get the danger of avalanches that closes a ski route.
     * 
     * @param profile Its measures.
     * @return The lowest level that closes it: the steep ones are the first to slide.
     */
    public DangerLevel getLimit(RunProfile profile)
    {
        return profile.steepestSlope() >= routeSteep ? DangerLevel.CONSIDERABLE : DangerLevel.HIGH;
    }

    /**
     * Get the snow a kind of lift needs on its way.
     * 
     * @param type The kind of lift.
     * @return The depth, in centimeters, 0 when its skiers are not on the ground.
     */
    public double getDepth(LiftType type)
    {
        return type.getFamily() == LiftFamily.SURFACE ? dragDepth : 0;
    }
}
