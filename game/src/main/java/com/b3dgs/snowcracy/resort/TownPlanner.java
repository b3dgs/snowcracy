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
import java.util.Comparator;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Building.Kind;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Builds the town: streets that follow the ground under the snow front, joined by lanes, with buildings beside them.
 * The church and the large residences are in the middle, chalets around, and the car park by the road of the valley.
 * The ground above the lift station stays open, since the runs come home there.
 */
final class TownPlanner
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the town, each read once beside what it does)

    /** The number of lanes. */
    private static final int LANES = 5;
    /** The beds of the town of a whole resort at the start. */
    private static final int WHOLE = 4140;
    /** The step of the points of a street, in sides of the area. */
    private static final double STEP = 0.002;

    /** The settlement to complete. */
    private final Settlement settlement;
    /** The generator of the resort. */
    private final RandomSource random;
    /** The place of the town. */
    private final Place center;
    /** The streets. */
    private final StreetPlan streets;
    /** The width of a pixel of the map at the town, in sides of the area. */
    private final double pixel;
    /** The buildings of the town. */
    private final List<Plot> plots = new ArrayList<>();

    /**
     * Create the planner.
     * 
     * @param settlement The settlement to complete.
     * @param random The generator of the resort.
     */
    TownPlanner(Settlement settlement, RandomSource random)
    {
        super();
        this.settlement = settlement;
        this.random = random;
        center = settlement.getTown();
        streets = new StreetPlan(center, random);
        pixel = 1000 / (settlement.getSurvey().getPanorama().getScale(center.v()) * Terrain.SIZE);
    }

    /**
     * Build the town, the chalets around it and the hamlets of the valley.
     */
    void plan()
    {
        for (int street = 0; street < StreetPlan.COUNT; street++)
        {
            streets.draw(street, random);
            addStreet(street);
            addBuildings(street);
        }
        for (int lane = 0; lane < LANES; lane++)
        {
            addLane(lane);
        }
        plots.add(new Plot(Kind.STATION, new Place(center.u() + 0.0002, center.v() + 0.001), 1.15, 0.5, 0.5));
        final double side = random.nextDouble() < 0.5 ? 1 : -1;
        if (!addCarPark(side))
        {
            addCarPark(-side);
        }
        settlement.getPlots().addAll(plots);
        settlement.addOutskirts(26 + random.nextInt(20));
        final List<Plot> town = List.copyOf(settlement.getPlots());
        addValleyHamlets();
        clear();
        grow(town);
    }

    /**
     * Tell from how many beds of the town each of its buildings is there, the nearest to the middle first, then build
     * what comes when it grows past the one of a whole resort.
     * 
     * @param town The buildings of the town, without the hamlets.
     */
    private void grow(List<Plot> town)
    {
        final List<Plot> all = settlement.getPlots();
        final List<Plot> first = new ArrayList<>(all);
        first.removeIf(plot -> !town.contains(plot));
        order(first, 0, WHOLE);
        final int before = all.size();
        settlement.addSuburbs(Kind.RESIDENCE, 150, 0.0075);
        settlement.addSuburbs(Kind.CHALET, 90, 0.0085);
        clear();
        final List<Plot> next = new ArrayList<>(all.subList(before, all.size()));
        order(next, WHOLE, WHOLE + next.stream().mapToInt(TownPlanner::getBeds).sum());
    }

    /**
     * Share the beds of the town between buildings.
     * 
     * @param some The buildings.
     * @param least The beds of the town before the first one.
     * @param most The beds of the town with all of them.
     */
    private void order(List<Plot> some, int least, int most)
    {
        some.removeIf(plot -> getBeds(plot) == 0);
        some.sort(Comparator.comparingDouble(this::getReach));
        final double total = Math.max(1, some.stream().mapToInt(TownPlanner::getBeds).sum());
        final List<Plot> all = settlement.getPlots();
        int count = 0;
        for (final Plot plot : some)
        {
            count += getBeds(plot);
            all.set(all.indexOf(plot), plot.from(least + (int) Math.ceil((most - least) * count / total)));
        }
    }

    /**
     * Get how far from the middle of the town a building is, with some luck: the town does not grow in a circle.
     * 
     * @param plot The building.
     * @return The distance, in sides of the area.
     */
    private double getReach(Plot plot)
    {
        final Place place = plot.place();
        return Maths.length(place.u() - center.u(), 2 * (place.v() - center.v())) * (0.7 + 0.6 * plot.look());
    }

    /**
     * Get the beds a building stands for.
     * 
     * @param plot The building.
     * @return The beds, 0 for one that does not come with them.
     */
    private static int getBeds(Plot plot)
    {
        return switch (plot.kind())
        {
            case RESIDENCE -> 350;
            case CHALET -> 26;
            default -> 0;
        };
    }

    /**
     * Build a street where the ground allows it.
     * 
     * @param street The number of the street.
     */
    private void addStreet(int street)
    {
        List<Place> line = new ArrayList<>();
        for (double u = streets.getLeft(street); u <= streets.getRight(street); u += STEP)
        {
            final Place place = streets.getPlace(street, u);
            if (settlement.isFree(place) && (street > 0 || Math.abs(u - center.u()) >= 0.015))
            {
                line.add(place);
            }
            else
            {
                addStreet(line);
                line = new ArrayList<>();
            }
        }
        addStreet(line);
    }

    /**
     * Add a street.
     * 
     * @param line Its points, nothing done under two of them.
     */
    private void addStreet(List<Place> line)
    {
        if (line.size() > 1)
        {
            settlement.getStreets().add(line);
        }
    }

    /**
     * Build along a street, behind it and turned to it.
     * 
     * @param street The number of the street.
     */
    private void addBuildings(int street)
    {
        double u = streets.getLeft(street) + STEP;
        while (u < streets.getRight(street))
        {
            final double off = Math.abs(u - center.u());
            final boolean middle = off < 0.03 && street >= 1 && street <= 3;
            Kind kind = Kind.CHALET;
            double size = 0.9 + 0.3 * random.nextDouble();
            if (random(middle, 0.62) || !middle && random(off < 0.055, 0.13))
            {
                kind = Kind.RESIDENCE;
                size = 0.95 + 0.35 * random.nextDouble();
            }
            if (isChurch(street, off))
            {
                kind = Kind.CHURCH;
                size = 1.1;
            }
            final double width = getWidth(kind) * size * pixel;
            addBuilding(street, u + width / 2, kind, size);
            u += width + (middle ? 1.5 : 2 + 7 * random.nextDouble()) * pixel;
        }
    }

    /**
     * Draw whether something happens.
     * 
     * @param possible <code>true</code> if it may.
     * @param chance How often it happens then, from 0 to 1.
     * @return <code>true</code> if it does.
     */
    private boolean random(boolean possible, double chance)
    {
        return possible && random.nextDouble() < chance;
    }

    /**
     * Tell whether the next building is the church.
     * 
     * @param street The number of the street.
     * @param off The distance from the middle of the town, in sides of the area.
     * @return <code>true</code> if it is.
     */
    private boolean isChurch(int street, double off)
    {
        return off < 0.022
               && (random(street == 1, 0.35) || random(street == 2, 1))
               && plots.stream().noneMatch(plot -> plot.kind() == Kind.CHURCH);
    }

    /**
     * Get the width of a building on the map.
     * 
     * @param kind What it is.
     * @return The width, in pixels.
     */
    private static double getWidth(Kind kind)
    {
        return switch (kind)
        {
            case RESIDENCE -> 33;
            case CHURCH -> 34;
            default -> 17;
        };
    }

    /**
     * Build beside a street if the ground allows it. The edges of the town have empty plots.
     * 
     * @param street The number of the street.
     * @param u The place from left to right.
     * @param kind What is built.
     * @param size Its size against an average one.
     */
    private void addBuilding(int street, double u, Kind kind, double size)
    {
        final double width = getWidth(kind) * size * pixel;
        final double off = Math.abs(u - width / 2 - center.u());
        final Place place = new Place(u,
                                      streets.getPlace(street, u).v() + 0.0042 + (random.nextDouble() - 0.5) * 0.0016);
        final boolean front = street == 0 && Math.abs(u - center.u()) < 0.017 + width / 2;
        final boolean filled = kind == Kind.CHURCH
                               || random(true, Maths.mix(0.97, 0.6, Maths.smooth(0.02, 0.075, off)));
        final boolean quiet = settlement.getUse(place) < 0.75 || street > 0 && off > 0.012;
        if (!front && filled && quiet && settlement.isFree(place))
        {
            plots.add(new Plot(kind, place, size, random.nextDouble(), random.nextDouble()));
        }
    }

    /**
     * Build a lane from street to street, instead of the buildings on its way.
     * 
     * @param lane The number of the lane, from left to right.
     */
    private void addLane(int lane)
    {
        final double u = center.u() + (lane - 2) * 0.024 + (random.nextDouble() - 0.5) * 0.008;
        final List<Place> line = new ArrayList<>();
        for (int street = Math.abs(lane - 2) == 2 ? 1 : 0; street < StreetPlan.COUNT - 1; street++)
        {
            final double at = u + 0.004 * Maths.sin(street * 1.7 + lane);
            if (at > streets.getLeft(street) && at < streets.getRight(street))
            {
                line.add(streets.getPlace(street, at));
            }
        }
        addStreet(line);
        plots.removeIf(plot -> plot.kind() != Kind.CHURCH
                               && Math.abs(plot.place().u() - u) < (plot.kind() == Kind.RESIDENCE ? 0.0052 : 0.0022));
    }

    /**
     * Build the car park on a side of the town if the ground allows it.
     * 
     * @param side 1 on the right, -1 on the left.
     * @return <code>true</code> if it is built.
     */
    private boolean addCarPark(double side)
    {
        final double u = center.u() + side * 0.062;
        final Place place = new Place(u, streets.getPlace(StreetPlan.COUNT - 2, u).v() - 0.001);
        final boolean free = settlement.isFree(place) && settlement.isFree(new Place(u - 0.012, place.v()))
                             && settlement.isFree(new Place(u + 0.012, place.v()));
        if (free)
        {
            plots.removeIf(plot -> isOnCarPark(plot, place));
            plots.add(new Plot(Kind.CAR_PARK, place, 1, random.nextDouble(), random.nextDouble()));
        }
        return free;
    }

    /**
     * Tell whether a building is on the ground of the car park.
     * 
     * @param plot The building.
     * @param park The place of the car park.
     * @return <code>true</code> if it is.
     */
    private static boolean isOnCarPark(Plot plot, Place park)
    {
        return plot.isNear(new Place(park.u(), park.v() + 0.002), 0.025, 0.013);
    }

    /**
     * Build hamlets along the first two roads.
     */
    private void addValleyHamlets()
    {
        final List<List<Place>> roads = settlement.getRoads();
        for (int i = 0; i < Math.min(2, roads.size()) * 3; i++)
        {
            final List<Place> road = roads.get(i / 3);
            final Place place = road.get((int) (road.size() * (0.4 + 0.5 * random.nextDouble())));
            settlement.addHamlet(new Place(place.u(), place.v() + 0.006), 4 + random.nextInt(7), 0.017);
        }
    }

    /**
     * Remove the chalets on the car park, and those under the town: its name is written there.
     */
    private void clear()
    {
        double bottom = 0;
        for (final Plot plot : plots)
        {
            bottom = Math.max(bottom, getMapY(plot));
        }
        final double edge = bottom + 0.5;
        final List<Plot> all = settlement.getPlots();
        final List<Plot> parks = new ArrayList<>(plots);
        parks.removeIf(plot -> plot.kind() != Kind.CAR_PARK);
        parks.forEach(park -> all.removeIf(plot -> plot.kind() == Kind.CHALET && isOnCarPark(plot, park.place())));
        all.removeIf(plot -> Math.abs(plot.place().u() - center.u()) < 0.075 && getMapY(plot) > edge);
    }

    /**
     * Get the line of a building on the map.
     * 
     * @param plot The building.
     * @return The line, in pixels.
     */
    private double getMapY(Plot plot)
    {
        return settlement.getSurvey().getPanorama().getY(plot.place().u(), plot.place().v());
    }
}
