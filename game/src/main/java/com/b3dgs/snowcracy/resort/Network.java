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
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The plan of the lifts and runs. A node is a place where some of them start or end: the cell of a station, or, from
 * {@link Survey#COUNT}, a junction where a run leaves or meets another one on its way.
 */
final class Network
{
    /** The types chosen by hand. */
    private final Map<LiftPlan, LiftType> types = new HashMap<>();
    /** The cells on each side of a run kept for it. */
    private static final int MARGIN = 3;
    /** How fast the ground is free again beside a run. */
    private static final double DECAY = 0.26;

    /** The cell of the town. */
    private final int town;
    /** The cells of the stations, the town first. */
    private final List<Integer> stations = new ArrayList<>();
    /** The lifts. */
    private final List<LiftPlan> lifts = new ArrayList<>();
    /** The runs. */
    private final List<RunPlan> runs = new ArrayList<>();
    /** The junctions. */
    private final List<Junction> junctions = new ArrayList<>();
    /** The next cell of the run on each cell. */
    private final int[] next = new int[Survey.COUNT];
    /** The run on each cell. */
    private final int[] owners = new int[Survey.COUNT];
    /** How much each cell is used, from 0 to 1 on a run. */
    private final float[] used = new float[Survey.COUNT];

    /**
     * Mark the ground the runs of a resort use.
     * 
     * @param resort The resort.
     * @return A plan that knows this ground only.
     */
    static Network createUse(Resort resort)
    {
        final Network network = new Network(resort.stations().get(0).getPoint().toCell());
        resort.runs().forEach(run -> network.use(run.path()));
        return network;
    }

    /**
     * Create the plan.
     * 
     * @param town The cell of the town.
     */
    Network(int town)
    {
        super();
        this.town = town;
        stations.add(Integer.valueOf(town));
        Arrays.fill(next, RouteFinder.NONE);
    }

    /**
     * Get the cell of the town.
     * 
     * @return The cell.
     */
    int getTown()
    {
        return town;
    }

    /**
     * Get the stations.
     * 
     * @return Their cells, the town first.
     */
    List<Integer> getStations()
    {
        return stations;
    }

    /**
     * Get the lifts.
     * 
     * @return The lifts.
     */
    List<LiftPlan> getLifts()
    {
        return lifts;
    }

    /**
     * Get the runs.
     * 
     * @return The runs.
     */
    List<RunPlan> getRuns()
    {
        return runs;
    }

    /**
     * Get how much a cell is used by the runs.
     * 
     * @param cell The cell.
     * @return The use, from 0 to 1 on a run.
     */
    double getUse(int cell)
    {
        return used[cell];
    }

    /**
     * Get the run on a cell.
     * 
     * @param cell The cell, on a run.
     * @return The index of the run.
     */
    int getOwner(int cell)
    {
        return owners[cell];
    }

    /**
     * Get the next cell of the run on a cell, when skiers of a level may use it.
     * 
     * @param cell The cell.
     * @param level The level.
     * @return The next cell, {@link RouteFinder#NONE} without such a run.
     */
    int getNext(int cell, RunLevel level)
    {
        final boolean open = next[cell] != RouteFinder.NONE && runs.get(owners[cell]).level().compareTo(level) <= 0;
        return open ? next[cell] : RouteFinder.NONE;
    }

    /**
     * Tell whether a lift starts from a station.
     * 
     * @param station The station.
     * @return <code>true</code> at the town or at the bottom of a lift.
     */
    boolean isBottom(int station)
    {
        return station == town || lifts.stream().anyMatch(lift -> lift.bottom() == station);
    }

    /**
     * Add a station.
     * 
     * @param cell Its cell, nothing done when it is already one.
     */
    void addStation(int cell)
    {
        if (!isStation(cell))
        {
            stations.add(Integer.valueOf(cell));
        }
    }

    /**
     * Tell whether there is a station on a cell.
     * 
     * @param cell The cell.
     * @return <code>true</code> with a station.
     */
    boolean isStation(int cell)
    {
        return stations.stream().anyMatch(station -> station.intValue() == cell);
    }

    /**
     * Get the node at a point of a run, a new junction when there is none.
     * 
     * @param run The index of the run.
     * @param point The index of the point in its line.
     * @return The node.
     */
    int getNode(int run, int point)
    {
        final RunPlan plan = runs.get(run);
        final int node;
        if (point <= 0)
        {
            node = plan.start().node();
        }
        else if (point >= plan.line().points().size() - 1)
        {
            node = plan.end().node();
        }
        else
        {
            node = getJunction(run, point);
        }
        return node;
    }

    /**
     * Get the node of a junction, a new one when there is none.
     * 
     * @param run The index of the run.
     * @param point The index of the point in its line.
     * @return The node.
     */
    private int getJunction(int run, int point)
    {
        final Junction junction = new Junction(run, point);
        int index = junctions.indexOf(junction);
        if (index < 0)
        {
            index = junctions.size();
            junctions.add(junction);
        }
        return Survey.COUNT + index;
    }

    /**
     * Choose the type of a lift.
     * 
     * @param lift The lift.
     * @param type The type.
     */
    void setType(LiftPlan lift, LiftType type)
    {
        types.put(lift, type);
    }

    /**
     * Get the type chosen for a lift.
     * 
     * @param lift The lift.
     * @return The type, <code>null</code> to take the one that suits it.
     */
    LiftType getType(LiftPlan lift)
    {
        return types.get(lift);
    }

    /**
     * Get the state of the plan, to come back to it.
     * 
     * @return The mark.
     */
    Mark mark()
    {
        return new Mark(runs.size(), junctions.size());
    }

    /**
     * Remove the runs added since a mark.
     * 
     * @param mark The mark.
     */
    void undo(Mark mark)
    {
        junctions.subList(mark.junctions, junctions.size()).clear();
        if (runs.size() > mark.runs)
        {
            runs.subList(mark.runs, runs.size()).clear();
            Arrays.fill(next, RouteFinder.NONE);
            Arrays.fill(used, 0);
            claim(0);
        }
    }

    /**
     * Keep the ground of the runs, so that the next ones stay away from it or join them.
     * 
     * @param first The index of the first run.
     */
    void claim(int first)
    {
        for (int run = first; run < runs.size(); run++)
        {
            final int[] cells = runs.get(run).cells().stream().mapToInt(Integer::intValue).toArray();
            for (int i = 0; i < cells.length; i++)
            {
                if (i < cells.length - 1 && next[cells[i]] == RouteFinder.NONE)
                {
                    next[cells[i]] = cells[i + 1];
                    owners[cells[i]] = run;
                }
                use(cells[i]);
            }
        }
    }

    /**
     * Tell whether the skiers can go everywhere and come back, by lifts and runs.
     * 
     * @return <code>true</code> if every station and every junction is linked both ways with the town.
     */
    boolean isConnected()
    {
        boolean connected = true;
        for (final int station : stations)
        {
            connected &= isLinked(station);
        }
        final boolean[] out = getReached(true);
        final boolean[] back = getReached(false);
        for (final RunPlan run : runs)
        {
            connected &= out[run.start().node()] && back[run.end().node()];
        }
        return connected;
    }

    /**
     * Tell whether nodes are linked both ways with the town.
     * 
     * @param nodes The nodes.
     * @return <code>true</code> if all are linked.
     */
    boolean isLinked(int... nodes)
    {
        final boolean[] out = getReached(true);
        final boolean[] back = getReached(false);
        boolean linked = true;
        for (final int node : nodes)
        {
            linked &= out[node] && back[node];
        }
        return linked;
    }

    /**
     * Get the nodes linked with the town.
     * 
     * @param out <code>true</code> for those the town leads to, <code>false</code> for those that lead to it.
     * @return Whether each node is linked.
     */
    private boolean[] getReached(boolean out)
    {
        final boolean[] reached = new boolean[Survey.COUNT + junctions.size()];
        final List<int[]> ways = getWays();
        reached[town] = true;
        boolean more = true;
        while (more)
        {
            more = false;
            for (final int[] way : ways)
            {
                final int from = way[out ? 0 : 1];
                final int to = way[out ? 1 : 0];
                more |= reached[from] && !reached[to];
                reached[to] |= reached[from];
            }
        }
        return reached;
    }

    /**
     * Get every way from a node to the next one: the lifts, and the runs cut at their junctions.
     * 
     * @return The two nodes of each way.
     */
    private List<int[]> getWays()
    {
        final List<int[]> ways = new ArrayList<>();
        for (int i = 0; i < runs.size(); i++)
        {
            final int run = i;
            int node = runs.get(i).start().node();
            final List<Junction> ordered = new ArrayList<>(junctions);
            ordered.removeIf(other -> other.run != run);
            ordered.sort(Comparator.comparingInt(Junction::point));
            for (final Junction junction : ordered)
            {
                final int to = Survey.COUNT + junctions.indexOf(junction);
                ways.add(new int[]
                {
                    node, to
                });
                node = to;
            }
            ways.add(new int[]
            {
                node, runs.get(i).end().node()
            });
        }
        for (final LiftPlan lift : lifts)
        {
            ways.add(new int[]
            {
                lift.bottom(), lift.top()
            });
        }
        return ways;
    }

    /**
     * Use the ground around a cell.
     * 
     * @param cell The cell.
     */
    void use(int cell)
    {
        for (int y = -MARGIN; y <= MARGIN; y++)
        {
            for (int x = -MARGIN; x <= MARGIN; x++)
            {
                final int other = cell + y * Survey.SIDE + x;
                if (other >= 0 && other < used.length)
                {
                    used[other] = (float) Math.max(used[other], 1 - Maths.length(x, y) * DECAY);
                }
            }
        }
    }

    /**
     * Use the ground along a line.
     * 
     * @param path The line.
     */
    void use(Path path)
    {
        for (int i = 0; i < path.size(); i++)
        {
            use(path.getPoint(i).toCell());
        }
    }

    /**
     * A state of the plan.
     * 
     * @param runs The number of runs.
     * @param junctions The number of junctions.
     */
    record Mark(int runs, int junctions)
    {
        // Values only.
    }

    /**
     * A lift on the plan.
     * 
     * @param bottom The cell of its bottom station.
     * @param top The cell of its top station.
     */
    record LiftPlan(int bottom, int top)
    {
        // Values only.
    }

    /**
     * A place where a run leaves or meets another one on its way.
     * 
     * @param run The index of the other run.
     * @param point The index of the point in its line.
     */
    private record Junction(int run, int point)
    {
        // Values only.
    }
}
