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
package com.b3dgs.snowcracy.resort;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The roads, streets and buildings while they are planned.
 */
final class Settlement
{
    // CHECKSTYLE OFF: MagicNumber (distances between buildings, each read once beside what it is)

    /** A full turn, in radians. */
    private static final double TURN = 6.283;

    /** The ground. */
    private final Survey survey;
    /** The lifts and runs. */
    private final Network network;
    /** The generator of the resort. */
    private final RandomSource random;
    /** The roads. */
    private final List<List<Place>> roads = new ArrayList<>();
    /** The streets. */
    private final List<List<Place>> streets = new ArrayList<>();
    /** The buildings. */
    private final List<Plot> plots = new ArrayList<>();

    /**
     * Create an empty settlement.
     * 
     * @param survey The ground.
     * @param network The lifts and runs.
     * @param random The generator of the resort.
     */
    Settlement(Survey survey, Network network, RandomSource random)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.random = random;
    }

    /**
     * Get the ground.
     * 
     * @return The survey.
     */
    Survey getSurvey()
    {
        return survey;
    }

    /**
     * Get the place of the town.
     * 
     * @return The place.
     */
    Place getTown()
    {
        return Survey.getPlace(network.getTown());
    }

    /**
     * Get the roads.
     * 
     * @return The points of each road.
     */
    List<List<Place>> getRoads()
    {
        return roads;
    }

    /**
     * Get the streets.
     * 
     * @return The points of each street.
     */
    List<List<Place>> getStreets()
    {
        return streets;
    }

    /**
     * Get the buildings.
     * 
     * @return The plots.
     */
    List<Plot> getPlots()
    {
        return plots;
    }

    /**
     * Get how much a place is used by the runs.
     * 
     * @param place The place.
     * @return The use, from 0 to 1 on a run.
     */
    double getUse(Place place)
    {
        return network.getUse(Survey.getCell(place.u(), place.v()));
    }

    /**
     * Tell whether the ground may be built.
     * 
     * @param place The place.
     * @return <code>true</code> if it is gentle, away from the water and in the area.
     */
    boolean isFree(Place place)
    {
        final Terrain terrain = survey.getTerrain();
        final double u = place.u();
        final double v = place.v();
        final boolean inside = Math.abs(u - 0.5) < 0.48 && v > 0.01 && v < 0.9;
        return inside && survey.getSlope(Survey.getCell(u, v)) < 0.34
               && Math.abs(v - terrain.getValley(u)) > 0.0035
               && !isShore(u, v);
    }

    /**
     * Tell whether a place is in the lake or beside it.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> if it is.
     */
    private boolean isShore(double u, double v)
    {
        final Terrain terrain = survey.getTerrain();
        final boolean beside = terrain.isLake(u - 0.008, v) || terrain.isLake(u + 0.008, v);
        return beside || terrain.isLake(u, v) || terrain.isLake(u, v - 0.006) || terrain.isLake(u, v + 0.006);
    }

    /**
     * Build chalets around a place.
     * 
     * @param center The place.
     * @param count The number of chalets.
     * @param radius The distance around the place, in sides of the area.
     */
    void addHamlet(Place center, int count, double radius)
    {
        int left = count;
        for (int tries = 0; tries < left * 12; tries++)
        {
            final double angle = random.nextDouble() * TURN;
            final double distance = Maths.pow(random.nextDouble(), 0.8) * radius;
            final Place place = new Place(center.u() + Maths.cos(angle) * distance * 1.5,
                                          center.v() + Maths.sin(angle) * distance * 0.75);
            left -= addChalet(place, 0.0078, 0.8 + 0.25 * random.nextDouble()) ? 1 : 0;
        }
    }

    /**
     * Build chalets on the edge of the town, between the trees.
     * 
     * @param count The number of chalets.
     */
    void addOutskirts(int count)
    {
        final Place town = getTown();
        int left = count;
        for (int tries = 500; tries > 0 && left > 0; tries--)
        {
            final double angle = random.nextDouble() * TURN;
            final double distance = 0.75 + 0.65 * random.nextDouble();
            final Place place = new Place(town.u() + Maths.cos(angle) * distance * 0.085,
                                          town.v() - 0.012 + Maths.sin(angle) * distance * 0.045);
            left -= addChalet(place, 0.0085, 0.85 + 0.2 * random.nextDouble()) ? 1 : 0;
        }
    }

    /**
     * Build between the outskirts and around them, for a town that grows past what it is at the start.
     * 
     * @param kind What is built.
     * @param tries The number of places to try.
     * @param gap The least distance to another building, in sides of the area.
     */
    void addSuburbs(Building.Kind kind, int tries, double gap)
    {
        final Place town = getTown();
        for (int i = 0; i < tries; i++)
        {
            final double angle = random.nextDouble() * TURN;
            final double distance = 0.4 + 1.2 * random.nextDouble();
            final Place place = new Place(town.u() + Maths.cos(angle) * distance * 0.085,
                                          town.v() - 0.006 + Maths.sin(angle) * distance * 0.04);
            addBuilding(kind, place, gap, 0.85 + 0.2 * random.nextDouble());
        }
    }

    /**
     * Build a chalet if there is room for it.
     * 
     * @param place The place.
     * @param gap The least distance to another building, in sides of the area.
     * @param size Its size against an average one.
     * @return <code>true</code> if it is built.
     */
    private boolean addChalet(Place place, double gap, double size)
    {
        return addBuilding(Building.Kind.CHALET, place, gap, size);
    }

    /**
     * Build something if there is room for it.
     * 
     * @param kind What is built.
     * @param place The place.
     * @param gap The least distance to another building, in sides of the area.
     * @param size Its size against an average one.
     * @return <code>true</code> if it is built.
     */
    private boolean addBuilding(Building.Kind kind, Place place, double gap, double size)
    {
        final double shape = random.nextDouble();
        final boolean room = isFree(place) && getUse(place) <= 0.6
                             && plots.stream().noneMatch(plot -> plot.isNear(place, gap, gap * 1.9))
                             && roads.stream().noneMatch(road -> isBeside(road, place));
        if (room)
        {
            plots.add(new Plot(kind, place, size, shape, random.nextDouble()));
        }
        return room;
    }

    /**
     * Tell whether a building at a place would stand on a road or hide it.
     * 
     * @param road The points of the road.
     * @param place The place.
     * @return <code>true</code> if it would.
     */
    private static boolean isBeside(List<Place> road, Place place)
    {
        for (int i = 0; i < road.size(); i += 2)
        {
            final double behind = road.get(i).v() - place.v();
            if (Math.abs(road.get(i).u() - place.u()) < 0.0024 && behind < 0.013 && behind > -0.003)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get what is built.
     * 
     * @return The town.
     */
    Town getResult()
    {
        return new Town(List.of(roads.stream().map(Path::new).toArray(Path[]::new)),
                        List.of(streets.stream().map(Path::new).toArray(Path[]::new)),
                        List.of(plots.stream().map(Plot::getBuilding).toArray(Building[]::new)));
    }
}
