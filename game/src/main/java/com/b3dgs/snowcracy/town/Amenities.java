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
package com.b3dgs.snowcracy.town;

import java.util.Arrays;
import java.util.Map;

/**
 * What the town offers to the visitors.
 */
public final class Amenities
{
    /** A town where nobody ever misses anything. */
    public static final Amenities ENDLESS = createEndless();
    /** The services. */
    private static final int COUNT = Service.values().length;

    /** The people of each service. */
    private final int[] capacities;
    /** The part of the people of a service who use it each day. */
    private final Map<Service, Double> needs;
    /** What a full night brings, in Flakes. */
    private final double rent;

    /**
     * Count what buildings offer.
     * 
     * @param structures The buildings that are open.
     * @param rules What they offer.
     */
    Amenities(Iterable<Structure> structures, TownRules rules)
    {
        super();
        needs = rules.needs();
        capacities = new int[COUNT];
        double rents = 0;
        for (final Structure structure : structures)
        {
            final Service service = structure.type().getService();
            if (service != null)
            {
                final TownRules.Building building = rules.buildings().get(structure.type());
                capacities[service.ordinal()] += building.capacity();
                rents += building.rent() * building.capacity();
            }
        }
        rent = rents;
    }

    /**
     * Create the amenities.
     * 
     * @param capacities The people of each service.
     */
    private Amenities(int... capacities)
    {
        super();
        this.capacities = capacities;
        needs = Map.of();
        rent = 0;
    }

    /**
     * Create a town where nobody ever misses anything.
     * 
     * @return The amenities.
     */
    private static Amenities createEndless()
    {
        final int[] all = new int[Service.values().length];
        Arrays.fill(all, Integer.MAX_VALUE);
        return new Amenities(all);
    }

    /**
     * Get how many people a service can take.
     * 
     * @param service The service.
     * @return The people.
     */
    public int getCapacity(Service service)
    {
        return capacities[service.ordinal()];
    }

    /**
     * Get how many use a service in a day.
     * 
     * @param service The service.
     * @param people The people it is for.
     * @return Those who use it.
     */
    public double getNeed(Service service, double people)
    {
        return people * needs.getOrDefault(service, Double.valueOf(0)).doubleValue();
    }

    /**
     * Get the part of those who use a service who find a place.
     * 
     * @param service The service.
     * @param people The people it is for.
     * @return From 0 to 1.
     */
    public double getCover(Service service, double people)
    {
        final double need = getNeed(service, people);
        final int capacity = getCapacity(service);
        return need > capacity ? capacity / need : 1;
    }

    /**
     * Get what a night in a bed brings to the resort.
     * 
     * @return The mean of all the beds, in Flakes.
     */
    public double getRent()
    {
        return rent / Math.max(1, getCapacity(Service.BEDS));
    }
}
