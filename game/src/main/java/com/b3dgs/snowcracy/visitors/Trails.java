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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunEnd;
import com.b3dgs.snowcracy.school.Ground;

/**
 * What skiers can follow on a day: the open lifts, and the open runs cut where others start or end. The first nodes are
 * the stations, the one of the town first.
 */
public final class Trails
{
    /** The most runs that start or end on one another at the same place. */
    private static final int DEEPEST = 8;
    /** The node of the town. */
    private static final int TOWN = 0;

    /** The resort. */
    private final Resort resort;
    /** The station near the car park on the heights, negative if there is none. */
    private final int entrance;
    /** The legs. */
    private final List<Leg> legs = new ArrayList<>();
    /** The node of each place on a run where another one starts or ends. */
    private final Map<Place, Integer> junctions = new HashMap<>();
    /** The legs that start at each node. */
    private final List<List<Integer>> exits = new ArrayList<>();

    /**
     * Find what skiers can follow.
     * 
     * @param resort The resort.
     * @param operation What is open.
     */
    Trails(Resort resort, Operation operation)
    {
        super();
        this.resort = resort;
        entrance = operation.getEntrance();
        for (int i = 0; i < resort.stations().size(); i++)
        {
            exits.add(new ArrayList<>());
        }
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            if (operation.getLift(i) == Status.OPEN)
            {
                addLift(i, resort.lifts().get(i));
            }
        }
        final List<SortedSet<Integer>> cuts = findCuts(operation);
        for (int i = 0; i < cuts.size(); i++)
        {
            if (operation.getRun(i) == Status.OPEN)
            {
                addRun(i, cuts.get(i));
            }
        }
    }

    /**
     * Get the legs.
     * 
     * @return The legs.
     */
    public List<Leg> getLegs()
    {
        return List.copyOf(legs);
    }

    /**
     * Find where the classes of the ski school can go.
     * 
     * @return The grades the player gave to the open runs, and whether a moving carpet is open.
     */
    Ground getGround()
    {
        final Set<Grade> grades = EnumSet.noneOf(Grade.class);
        boolean carpet = false;
        for (final Leg leg : legs)
        {
            if (leg.isRun())
            {
                grades.add(leg.grade());
            }
            else
            {
                carpet |= resort.lifts().get(leg.index()).type() == LiftType.CARPET;
            }
        }
        return new Ground(grades, carpet);
    }

    /**
     * Get the legs that start at a node.
     * 
     * @param node The node.
     * @return Their indexes.
     */
    public List<Integer> getExits(int node)
    {
        return exits.get(node);
    }

    /**
     * Count the nodes.
     * 
     * @return The count.
     */
    int countNodes()
    {
        return exits.size();
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    public Resort getResort()
    {
        return resort;
    }

    /**
     * Tell whether skiers follow the same legs on other trails.
     * 
     * @param other The other trails.
     * @return <code>true</code> if they do.
     */
    boolean isSame(Trails other)
    {
        return entrance == other.entrance && legs.equals(other.legs)
               && resort.stations().equals(other.resort.stations())
               && resort.lifts().equals(other.resort.lifts());
    }

    /**
     * Tell whether skiers can go from the town to a station and back.
     * 
     * @param place The place of the station.
     * @return <code>true</code> if they can, <code>false</code> also if there is no station there.
     */
    boolean isReturn(GroundPoint place)
    {
        for (int i = 0; i < resort.stations().size(); i++)
        {
            if (resort.stations().get(i).getPoint().isSame(place))
            {
                return isReturn(TOWN, i) || entrance > TOWN && isReturn(entrance, i);
            }
        }
        return false;
    }

    /**
     * Share the skiers between the places where they start.
     * 
     * @param heights The share of those who start from the heights if they can.
     * @return The share at each node.
     */
    double[] getStarts(double heights)
    {
        final double[] starts = new double[exits.size()];
        final double share;
        if (entrance <= TOWN || exits.get(entrance).isEmpty())
        {
            share = 0;
        }
        else
        {
            share = exits.get(TOWN).isEmpty() ? 1 : heights;
        }
        starts[TOWN] = 1 - share;
        if (share > 0)
        {
            starts[entrance] = share;
        }
        return starts;
    }

    /**
     * Tell whether there is a way between two nodes and back. The shuttles link the car parks: whoever comes back to
     * another one than theirs is not lost.
     * 
     * @param start The first one.
     * @param node The second one.
     * @return <code>true</code> if there is.
     */
    private boolean isReturn(int start, int node)
    {
        return isWay(start, node) && (isWay(node, TOWN) || entrance > TOWN && isWay(node, entrance));
    }

    /**
     * Tell whether there is a way between two nodes.
     * 
     * @param from The first one.
     * @param to The second one.
     * @return <code>true</code> if there is.
     */
    private boolean isWay(int from, int to)
    {
        final boolean[] reached = new boolean[exits.size()];
        final Deque<Integer> next = new ArrayDeque<>();
        reached[from] = true;
        next.add(Integer.valueOf(from));
        while (!next.isEmpty() && !reached[to])
        {
            for (final Integer exit : exits.get(next.remove().intValue()))
            {
                final int node = legs.get(exit.intValue()).to();
                if (!reached[node])
                {
                    reached[node] = true;
                    next.add(Integer.valueOf(node));
                }
            }
        }
        return reached[to];
    }

    /**
     * Get the length of the runs a level likes: a run it likes half counts for half.
     * 
     * @param level The level.
     * @return The length, in kilometers.
     */
    double getKilometers(SkiLevel level)
    {
        double length = 0;
        for (final Leg leg : legs)
        {
            if (leg.isRun())
            {
                length += leg.length() * level.getTaste(leg.grade());
            }
        }
        return length / Traffic.KILOMETER;
    }

    /**
     * Add the rides of a lift.
     * 
     * @param index The index of the lift.
     * @param lift The lift.
     */
    private void addLift(int index, Lift lift)
    {
        final boolean down = lift.type().getFamily() == LiftFamily.CABIN;
        add(new Leg(Leg.Kind.RIDE, index, lift.from(), lift.to(), lift.length()));
        if (lift.hasMidStation())
        {
            final double lower = resort.stations().get(lift.from()).getPoint().getDistance(lift.middle().getPoint());
            final double upper = resort.stations().get(lift.to()).getPoint().getDistance(lift.middle().getPoint());
            final double share = lower / Math.max(1, lower + upper);
            add(new Leg(Leg.Kind.LOWER, index, lift.from(), lift.mid(), lift.length() * share));
            add(new Leg(Leg.Kind.UPPER, index, lift.mid(), lift.to(), lift.length() * (1 - share)));
            if (down)
            {
                add(new Leg(Leg.Kind.DOWN_LOWER, index, lift.mid(), lift.from(), lift.length() * share));
                add(new Leg(Leg.Kind.DOWN_UPPER, index, lift.to(), lift.mid(), lift.length() * (1 - share)));
            }
        }
        if (down)
        {
            add(new Leg(Leg.Kind.DOWN, index, lift.to(), lift.from(), lift.length()));
        }
    }

    /**
     * Find where the runs are cut.
     * 
     * @param operation What is open.
     * @return The points of each run, its ends included.
     */
    private List<SortedSet<Integer>> findCuts(Operation operation)
    {
        final List<SortedSet<Integer>> cuts = new ArrayList<>();
        for (final Run run : resort.runs())
        {
            final SortedSet<Integer> points = new TreeSet<>();
            points.add(Integer.valueOf(0));
            points.add(Integer.valueOf(run.path().size() - 1));
            cuts.add(points);
        }
        for (int i = 0; i < resort.runs().size(); i++)
        {
            final Run run = resort.runs().get(i);
            if (operation.getRun(i) == Status.OPEN)
            {
                cut(cuts, run.start(), run, 0);
                cut(cuts, run.end(), run, run.path().size() - 1);
            }
        }
        return cuts;
    }

    /**
     * Cut a run where another one starts or ends.
     * 
     * @param cuts The points of each run, changed.
     * @param end The end of the other run.
     * @param other The other run.
     * @param point The point of this end.
     */
    private void cut(List<SortedSet<Integer>> cuts, RunEnd end, Run other, int point)
    {
        if (end.isRun())
        {
            cuts.get(end.run()).add(Integer.valueOf(getMeeting(end, other, point)));
        }
    }

    /**
     * Get the point of a run where another one starts or ends.
     * 
     * @param end The end of the other run.
     * @param other The other run.
     * @param point The point of this end.
     * @return The point.
     */
    private int getMeeting(RunEnd end, Run other, int point)
    {
        return resort.runs().get(end.run()).path().getNearest(other.path().getPoint(point));
    }

    /**
     * Add the parts of a run.
     * 
     * @param index The index of the run.
     * @param points Where it is cut.
     */
    private void addRun(int index, SortedSet<Integer> points)
    {
        final Run run = resort.runs().get(index);
        int first = -1;
        for (final Integer cut : points)
        {
            final int last = cut.intValue();
            if (first >= 0)
            {
                add(new Leg(Leg.Kind.RUN,
                            index,
                            getNode(index, first, 0),
                            getNode(index, last, 0),
                            run.path(),
                            first,
                            last,
                            run.path().getDistance(last) - run.path().getDistance(first),
                            run.grade(),
                            run.grade().isRoute() ? run.grade() : run.profile().getSuggestedGrade()));
            }
            first = last;
        }
    }

    /**
     * Get the node of a place on a run.
     * 
     * @param index The index of the run.
     * @param point The point of the run.
     * @param depth How many runs were followed to come here.
     * @return The node.
     */
    private int getNode(int index, int point, int depth)
    {
        final Run run = resort.runs().get(index);
        RunEnd end = null;
        if (point == 0)
        {
            end = run.start();
        }
        else if (point == run.path().size() - 1)
        {
            end = run.end();
        }
        final int node;
        if (end != null && end.isStation())
        {
            node = end.station();
        }
        else if (end != null && end.isRun() && depth < DEEPEST)
        {
            node = getNode(end.run(), getMeeting(end, run, point), depth + 1);
        }
        else
        {
            node = junctions.computeIfAbsent(new Place(index, point), place -> addNode()).intValue();
        }
        return node;
    }

    /**
     * Add a node.
     * 
     * @return Its number.
     */
    private Integer addNode()
    {
        exits.add(new ArrayList<>());
        return Integer.valueOf(exits.size() - 1);
    }

    /**
     * Add a leg.
     * 
     * @param leg The leg.
     */
    private void add(Leg leg)
    {
        exits.get(leg.from()).add(Integer.valueOf(legs.size()));
        legs.add(leg);
    }

    /**
     * A place on a run.
     * 
     * @param run The index of the run.
     * @param point The point of its line.
     */
    private record Place(int run, int point)
    {
        // Values only.
    }
}
