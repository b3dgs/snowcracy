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
package com.b3dgs.snowcracy.road;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * How the cars fill the road, and what those who wait in them do.
 * 
 * @param cars The cars that go up in a morning without any queue.
 * @param people The people in a car.
 * @param coach The people in a coach.
 * @param coaches The share of the day visitors who like better to come by coach.
 * @param jam The time lost with twice as many cars as the road takes, in minutes.
 * @param longest The longest time lost, in minutes.
 * @param bearable The time lost from which some day visitors turn back, in minutes.
 * @param unbearable The time lost from which all of them do, in minutes.
 * @param patience The time lost that halves the opinion of the way, in minutes.
 */
public record TrafficRule(double cars,
                          double people,
                          double coach,
                          double coaches,
                          double jam,
                          double longest,
                          double bearable,
                          double unbearable,
                          double patience)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The cars of a morning. */
    private static final Parameter<Double> CARS_KEY = SCHEMA.real("cars")
                                                            .description("Cars of a morning without any queue.")
                                                            .min(1.0)
                                                            .required();
    /** The people in a car. */
    private static final Parameter<Double> PEOPLE_KEY = SCHEMA.real("people")
                                                              .description("People in a car.")
                                                              .min(1.0)
                                                              .required();
    /** The people in a coach. */
    private static final Parameter<Double> COACH_KEY = SCHEMA.real("coach")
                                                             .description("People in a coach.")
                                                             .min(1.0)
                                                             .required();
    /** The share of the coaches. */
    private static final Parameter<Double> COACHES_KEY = SCHEMA.real("coaches")
                                                               .description("Share of the day visitors in coaches.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The time lost in a queue. */
    private static final Parameter<Double> JAM_KEY = SCHEMA.real("jam")
                                                           .description("Time lost with twice the cars, in min.")
                                                           .min(0.0)
                                                           .required();
    /** The longest time lost. */
    private static final Parameter<Double> LONGEST_KEY = SCHEMA.real("longest")
                                                               .description("Longest time lost, in min.")
                                                               .min(0.0)
                                                               .required();
    /** The time from which some turn back. */
    private static final Parameter<Double> BEARABLE_KEY = SCHEMA.real("bearable")
                                                                .description("Time lost before some turn back, in min.")
                                                                .min(0.0)
                                                                .required();
    /** The time from which all turn back. */
    private static final Parameter<Double> UNBEARABLE_KEY = SCHEMA.real("unbearable")
                                                                  .description("Time lost when all turn back, in min.")
                                                                  .min(1.0)
                                                                  .required();
    /** The time that halves the opinion. */
    private static final Parameter<Double> PATIENCE_KEY = SCHEMA.real("patience")
                                                                .description("Time that halves the opinion, in min.")
                                                                .min(1.0)
                                                                .required();
    /** The cars a coach or a shuttle counts for. */
    private static final double WIDE = 3;

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static TrafficRule read(Configuration file)
    {
        return new TrafficRule(CARS_KEY.readDouble(file),
                               PEOPLE_KEY.readDouble(file),
                               COACH_KEY.readDouble(file),
                               COACHES_KEY.readDouble(file),
                               JAM_KEY.readDouble(file),
                               LONGEST_KEY.readDouble(file),
                               BEARABLE_KEY.readDouble(file),
                               UNBEARABLE_KEY.readDouble(file),
                               PATIENCE_KEY.readDouble(file));
    }

    /**
     * Get the rule with another weight.
     * 
     * @param factor What the time lost in a queue is multiplied by.
     * @return The rule.
     */
    TrafficRule weigh(double factor)
    {
        return new TrafficRule(cars,
                               people,
                               coach,
                               coaches,
                               jam * factor,
                               longest,
                               bearable,
                               unbearable,
                               patience);
    }

    /**
     * Get the cars that take as much of the road as some people in coaches.
     * 
     * @param passengers The people.
     * @return The cars.
     */
    double getCoachCars(double passengers)
    {
        return WIDE * passengers / coach;
    }

    /**
     * Get the cars that take as much of the road as some rides of shuttles.
     * 
     * @param rides The rides.
     * @return The cars.
     */
    static double getShuttleCars(double rides)
    {
        return WIDE * rides;
    }

    /**
     * Get the time lost on the road.
     * 
     * @param load The cars against those that go up without any queue.
     * @param usual The time lost without any queue, in minutes.
     * @return The time, in minutes.
     */
    double getDelay(double load, double usual)
    {
        return Math.min(longest, usual + jam * Math.max(0, load - 1));
    }

    /**
     * Get the day visitors who turn back.
     * 
     * @param delay The time lost, in minutes.
     * @return Their share, from 0 to 1.
     */
    double getTurningBack(double delay)
    {
        return Maths.clamp((delay - bearable) / Math.max(1, unbearable - bearable), 0, 1);
    }

    /**
     * Get what people think of their way.
     * 
     * @param lost The time lost, in minutes.
     * @return From nearly 0 to 1, for no time.
     */
    double getMark(double lost)
    {
        final double wait = lost / patience;
        return 1 / (1 + wait * wait);
    }
}
