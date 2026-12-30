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
package com.b3dgs.snowcracy.visitors;

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.snowcracy.town.Amenities;
import com.b3dgs.snowcracy.town.Service;

/**
 * What the visitors find in the town on a day.
 */
public final class TownDay
{
    /** How much more leisure is wanted when the weather is bad. */
    private static final double WET = 2;
    /** How much each service counts for those who use it. */
    private static final Map<Service, Double> WEIGHTS = Map.of(Service.MEALS,
                                                               Double.valueOf(3),
                                                               Service.GROCERIES,
                                                               Double.valueOf(2),
                                                               Service.RENTAL,
                                                               Double.valueOf(2),
                                                               Service.SCHOOL,
                                                               Double.valueOf(1),
                                                               Service.LEISURE,
                                                               Double.valueOf(2));

    /** The people each service is for. */
    private final Map<Service, Double> people = new EnumMap<>(Service.class);
    /** The part of the needs of each service that is covered. */
    private final Map<Service, Double> covers = new EnumMap<>(Service.class);
    /** What the town can offer. */
    private final Amenities amenities;

    /**
     * Share what the town offers.
     * 
     * @param amenities What it can offer.
     * @param present The visitors.
     * @param wet Whether it snows or rains.
     */
    TownDay(Amenities amenities, Summary present, boolean wet)
    {
        super();
        this.amenities = amenities;
        final int all = present.getPeople();
        final int staying = all - present.getDayVisitors();
        people.put(Service.MEALS, Double.valueOf(all));
        people.put(Service.GROCERIES, Double.valueOf(staying));
        people.put(Service.RENTAL, Double.valueOf(present.getRenting() * all));
        people.put(Service.SCHOOL, Double.valueOf(present.getPeople(SkiLevel.BEGINNER)));
        people.put(Service.LEISURE, Double.valueOf(wet ? staying * WET : staying));
        for (final Map.Entry<Service, Double> user : people.entrySet())
        {
            final double cover = amenities.getCover(user.getKey(), user.getValue().doubleValue());
            covers.put(user.getKey(), Double.valueOf(cover));
        }
    }

    /**
     * Get how many use a service today.
     * 
     * @param service The service, neither the beds nor the places.
     * @return The people.
     */
    public int getNeed(Service service)
    {
        return (int) Math.round(amenities.getNeed(service, people.get(service).doubleValue()));
    }

    /**
     * Get the part of what all the visitors look for that they find.
     * 
     * @return From 0 to 1.
     */
    public double getMark()
    {
        double sum = 0;
        double all = 0;
        for (final Map.Entry<Service, Double> cover : covers.entrySet())
        {
            final double weight = WEIGHTS.get(cover.getKey()).doubleValue() * people.get(cover.getKey()).doubleValue();
            sum += weight * cover.getValue().doubleValue();
            all += weight;
        }
        return all > 0 ? sum / all : 1;
    }

    /**
     * Get the part of what a party looks for that it finds.
     * 
     * @param party The party.
     * @return From 0 to 1.
     */
    double getMark(Party party)
    {
        double sum = 0;
        double all = 0;
        for (final Map.Entry<Service, Double> cover : covers.entrySet())
        {
            if (isFor(cover.getKey(), party))
            {
                final double weight = WEIGHTS.get(cover.getKey()).doubleValue();
                sum += weight * cover.getValue().doubleValue();
                all += weight;
            }
        }
        return sum / all;
    }

    /**
     * Tell whether a service is for a party.
     * 
     * @param service The service.
     * @param party The party.
     * @return <code>true</code> if it is.
     */
    private static boolean isFor(Service service, Party party)
    {
        return switch (service)
        {
            case GROCERIES, LEISURE -> party.getDays() > 1;
            case RENTAL -> party.isRenting();
            case SCHOOL -> party.getLevel() == SkiLevel.BEGINNER;
            default -> true;
        };
    }
}
