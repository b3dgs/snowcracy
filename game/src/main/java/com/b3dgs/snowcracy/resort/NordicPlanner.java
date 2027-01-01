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

import com.b3dgs.lionengine.Angles;

/**
 * Lays cross-country ski trails in a resort made by the game: loops on the gentlest ground beside its roads. A mountain
 * without flat ground there has none.
 */
final class NordicPlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of a trail, each read once beside what it limits)

    /** The most loops tried for one trail. */
    private static final int TRIES = 6;
    /** The distance between two starts along a road, in meters. */
    private static final double STEP = 300;
    /** The angle between two loops tried from a start, in degrees. */
    private static final int TURN = 30;
    /** The places looked at along each side of a loop. */
    private static final int SAMPLES = 8;
    /** How far a loop goes on each side, in meters. */
    private static final double[] SIZES =
    {
        1200, 850
    };

    /** The ground. */
    private final Survey survey;
    /** Finds the trails. */
    private final NordicSurveyor surveyor;
    /** Gives the names. */
    private final Names names;
    /** The most a meter of trail climbs, in meters. */
    private final double climb;

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param names Gives the names.
     * @param climb The most a meter of trail climbs, in meters.
     */
    NordicPlanner(Survey survey, Names names, double climb)
    {
        super();
        this.survey = survey;
        surveyor = new NordicSurveyor(survey, survey.getTerrain().getPause());
        this.names = names;
        this.climb = climb;
    }

    /**
     * Lay the trails.
     * 
     * @param resort The resort, with its roads.
     * @param most The most trails.
     * @return The resort with its trails, the same one without a place for any.
     */
    Resort plan(Resort resort, int most)
    {
        Resort laid = resort;
        for (int i = 0; i < most; i++)
        {
            final NordicDraft draft = find(laid);
            if (draft == null)
            {
                break;
            }
            laid = laid.with(draft.create(names.drawRun()));
        }
        return laid;
    }

    /**
     * Find the best place for one more trail.
     * 
     * @param resort The resort.
     * @return The trail, <code>null</code> without a place.
     */
    private NordicDraft find(Resort resort)
    {
        final Network use = Network.createUse(resort);
        resort.town().buildings().forEach(building -> use.use(new GroundPoint(building.x(), building.y()).toCell()));
        final Network taken = new Network(resort.stations().get(0).getPoint().toCell());
        resort.trails().forEach(trail -> taken.use(trail.path()));
        final List<Loop> loops = new ArrayList<>();
        getStarts(resort).forEach(start -> addLoops(loops, start, use, taken));
        loops.sort(Comparator.comparingDouble(Loop::cost));
        for (final Loop loop : loops.subList(0, Math.min(TRIES, loops.size())))
        {
            final NordicDraft draft = surveyor.find(loop.points, true, resort);
            if (draft.problem() == Problem.NONE && draft.climb() < climb * draft.length())
            {
                return draft;
            }
        }
        return null;
    }

    /**
     * Add the loops that may go from a place.
     * 
     * @param loops The loops, changed.
     * @param start The place.
     * @param use The ground already used by runs and buildings.
     * @param taken The ground of the other trails, which it does not cross.
     */
    private void addLoops(List<Loop> loops, GroundPoint start, Network use, Network taken)
    {
        for (int i = 0; i < SIZES.length * 360; i += TURN)
        {
            final double size = SIZES[i / 360];
            final double angle = i % 360;
            final List<GroundPoint> points = List.of(start,
                                                     move(start, size * 0.6, angle - 55),
                                                     move(start, size * 1.2, angle - 28),
                                                     move(start, size * 1.5, angle),
                                                     move(start, size * 1.2, angle + 28),
                                                     move(start, size * 0.6, angle + 55));
            // A longer loop is worth a little more slope.
            final double cost = getCost(points, use, taken) - size / 20_000;
            if (cost < 0.2)
            {
                loops.add(new Loop(points, cost));
            }
        }
    }

    /**
     * Get the places where a loop may start.
     * 
     * @param resort The resort.
     * @return The places: the town and points of the roads.
     */
    private static List<GroundPoint> getStarts(Resort resort)
    {
        final List<GroundPoint> starts = new ArrayList<>();
        starts.add(resort.stations().get(0).getPoint());
        for (final Path road : resort.town().roads())
        {
            GroundPoint last = null;
            for (int i = 0; i < road.size(); i++)
            {
                final GroundPoint point = road.getPoint(i);
                if (last == null || point.getDistance(last) >= STEP)
                {
                    starts.add(point);
                    last = point;
                }
            }
        }
        return starts;
    }

    /**
     * Get a place around another one.
     * 
     * @param from The place.
     * @param distance The distance, in meters.
     * @param angle The direction, in degrees.
     * @return The place.
     */
    private static GroundPoint move(GroundPoint from, double distance, double angle)
    {
        return new GroundPoint(from.x() + distance * Angles.cos(angle), from.y() + distance * Angles.sin(angle));
    }

    /**
     * Get how bad the ground is for a loop, before looking for its way.
     * 
     * @param points Its points.
     * @param use The ground already used by runs and buildings.
     * @param taken The ground of the other trails, which it does not cross.
     * @return The cost: the slope of the ground, and more where it is used or hidden.
     */
    private double getCost(List<GroundPoint> points, Network use, Network taken)
    {
        double cost = 0;
        for (int i = 0; i < points.size() * SAMPLES; i++)
        {
            final GroundPoint from = points.get(i / SAMPLES);
            final GroundPoint to = points.get((i / SAMPLES + 1) % points.size());
            final GroundPoint point = from.mix(to, (i % SAMPLES + 1) / (double) SAMPLES);
            final int cell = point.toCell();
            // Out of the area, the cell is the nearest one of its edge, which is not on the map.
            if (survey.isLake(cell) || !survey.isFramed(cell) || taken.getUse(cell) > 0)
            {
                return Double.MAX_VALUE;
            }
            cost += survey.getSlope(cell) + use.getUse(cell) + (survey.isVisible(cell) ? 0 : 0.3);
        }
        return cost / (points.size() * SAMPLES);
    }

    /**
     * A loop to try.
     * 
     * @param points Its points, the start first.
     * @param cost How bad the ground is for it.
     */
    private record Loop(List<GroundPoint> points, double cost)
    {
        // Values only.
    }
}
