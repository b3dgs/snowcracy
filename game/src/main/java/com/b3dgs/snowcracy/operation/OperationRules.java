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
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * When lifts and runs open by themselves, read from a file.
 * 
 * @param runDepth The snow a run needs, in centimeters.
 * @param dragDepth The snow a drag lift needs on its way, in centimeters.
 * @param cover The share of a run that must have this snow, from 0 to 1: the grooming brings some to the rest.
 * @param gusts The strongest gusts each kind of lift runs in, in kilometers per hour.
 */
public record OperationRules(double runDepth, double dragDepth, double cover, Map<LiftType, Double> gusts)
{
    /** The format of the file. */
    public static final String FORMAT = "game.operation";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the gusts. */
    private static final Schema GUSTS_SCHEMA = new Schema();
    /** The gusts a drag lift runs in. */
    private static final Parameter<Double> DRAG = createGusts("drag");
    /** The gusts a chairlift runs in. */
    private static final Parameter<Double> CHAIR = createGusts("chair");
    /** The gusts a fast chairlift runs in. */
    private static final Parameter<Double> EXPRESS = createGusts("express");
    /** The gusts a gondola runs in. */
    private static final Parameter<Double> GONDOLA = createGusts("gondola");
    /** The snow a run needs. */
    private static final Parameter<Double> RUN_DEPTH = SCHEMA.real("runDepth")
                                                             .description("Snow a run needs, in cm.")
                                                             .min(0.0)
                                                             .required();
    /** The snow a drag lift needs. */
    private static final Parameter<Double> DRAG_DEPTH = SCHEMA.real("dragLiftDepth")
                                                              .description("Snow a drag lift needs, in cm.")
                                                              .min(0.0)
                                                              .required();
    /** The share of a run that must have this snow. */
    private static final Parameter<Double> COVER = SCHEMA.real("cover")
                                                         .description("Share of a run that must have this snow.")
                                                         .min(0.0)
                                                         .max(1.0)
                                                         .required();
    /** The gusts each kind of lift runs in. */
    private static final Parameter<Configuration> GUSTS = SCHEMA.object("gusts", GUSTS_SCHEMA)
                                                                .description("Strongest gusts of each lift, in km/h.")
                                                                .required();

    /**
     * Create the rules.
     */
    public OperationRules
    {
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
        final Configuration limits = GUSTS.read(file);
        final Map<LiftType, Double> gusts = new EnumMap<>(LiftType.class);
        gusts.put(LiftType.DRAG, DRAG.read(limits));
        gusts.put(LiftType.CHAIR, CHAIR.read(limits));
        gusts.put(LiftType.EXPRESS, EXPRESS.read(limits));
        gusts.put(LiftType.GONDOLA, GONDOLA.read(limits));
        final OperationRules rules = new OperationRules(RUN_DEPTH.readDouble(file),
                                                        DRAG_DEPTH.readDouble(file),
                                                        COVER.readDouble(file),
                                                        gusts);
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the gusts a kind of lift runs in.
     * 
     * @param name The name of the member.
     * @return The member.
     */
    private static Parameter<Double> createGusts(String name)
    {
        return GUSTS_SCHEMA.real(name).description("Strongest gusts it runs in, in km/h.").min(0.0).required();
    }
}
