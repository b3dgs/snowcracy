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

/**
 * What the shuttles between the car parks and the lifts can do.
 * 
 * @param seats The people in one of them.
 * @param trips The times it goes up in a morning.
 * @param price What it costs with its driver, a day, in Flakes.
 * @param most The most shuttles there can be.
 * @param ride The time a ride from the valley takes, in minutes.
 */
public record ShuttleRule(int seats, int trips, double price, int most, double ride)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The people in one. */
    private static final Parameter<Integer> SEATS_KEY = SCHEMA.integer("seats")
                                                              .description("People in a shuttle.")
                                                              .min(1)
                                                              .required();
    /** The rides of a morning. */
    private static final Parameter<Integer> TRIPS_KEY = SCHEMA.integer("trips")
                                                              .description("Times it goes up in a morning.")
                                                              .min(1)
                                                              .required();
    /** The price of a day. */
    private static final Parameter<Double> PRICE_KEY = SCHEMA.real("price")
                                                             .description("Price of a day with its driver, in Flakes.")
                                                             .min(0.0)
                                                             .required();
    /** The most shuttles. */
    private static final Parameter<Integer> MOST_KEY = SCHEMA.integer("most")
                                                             .description("Most shuttles there can be.")
                                                             .min(0)
                                                             .required();
    /** The time of a ride. */
    private static final Parameter<Double> RIDE_KEY = SCHEMA.real("ride")
                                                            .description("Time of a ride from the valley, in min.")
                                                            .min(0.0)
                                                            .required();

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static ShuttleRule read(Configuration file)
    {
        return new ShuttleRule(SEATS_KEY.readInt(file),
                               TRIPS_KEY.readInt(file),
                               PRICE_KEY.readDouble(file),
                               MOST_KEY.readInt(file),
                               RIDE_KEY.readDouble(file));
    }

    /**
     * Get the people a shuttle takes up in a morning.
     * 
     * @return The people.
     */
    int getPeople()
    {
        return seats * trips;
    }

    /**
     * Get the rule with other prices.
     * 
     * @param factor What the price is multiplied by.
     * @return The rule.
     */
    ShuttleRule weigh(double factor)
    {
        return new ShuttleRule(seats, trips, price * factor, most, ride);
    }
}
