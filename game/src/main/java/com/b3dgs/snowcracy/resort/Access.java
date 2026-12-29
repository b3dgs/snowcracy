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

import java.util.Arrays;

/**
 * Tells which lifts and runs a skier can reach from the town, and which ones lead back to it, on lifts and on skis. A
 * run may be met and left on the way: only the part below is then skied.
 */
public final class Access
{
    /** The point of a run nobody reaches. */
    private static final int NEVER = Integer.MAX_VALUE;
    /** The point of a run that leads nowhere. */
    private static final int NOWHERE = -1;

    /** The resort. */
    private final Resort resort;
    /** The stations reached from the town. */
    private final boolean[] reached;
    /** The stations that lead back to the town. */
    private final boolean[] back;
    /** The first point of each run that is reached from the town. */
    private final int[] entries;
    /** The last point of each run that leads back to the town. */
    private final int[] exits;
    /** Whether the last look changed something. */
    private boolean changed;

    /**
     * Follow the lifts and runs of a resort.
     * 
     * @param resort The resort.
     */
    public Access(Resort resort)
    {
        super();
        this.resort = resort;
        reached = new boolean[resort.stations().size()];
        back = new boolean[reached.length];
        entries = new int[resort.runs().size()];
        exits = new int[entries.length];
        Arrays.fill(entries, NEVER);
        Arrays.fill(exits, NOWHERE);
        reached[0] = true;
        back[0] = true;
        do
        {
            changed = false;
            resort.lifts().forEach(this::follow);
            for (int i = 0; i < entries.length; i++)
            {
                follow(i);
            }
        }
        while (changed);
    }

    /**
     * Get the access of a lift.
     * 
     * @param index The index of the lift.
     * @return The access.
     */
    public Link getLift(int index)
    {
        final Lift lift = resort.lifts().get(index);
        return Link.of(reached[lift.from()], back[lift.to()]);
    }

    /**
     * Get the access of a run.
     * 
     * @param index The index of the run.
     * @return The access.
     */
    public Link getRun(int index)
    {
        return Link.of(entries[index] == 0, exits[index] == getLast(index));
    }

    /**
     * Count the lifts and runs that are not linked with the town both ways.
     * 
     * @return The count.
     */
    public int countUnlinked()
    {
        int count = 0;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            count += getLift(i) == Link.LINKED ? 0 : 1;
        }
        for (int i = 0; i < entries.length; i++)
        {
            count += getRun(i) == Link.LINKED ? 0 : 1;
        }
        return count;
    }

    /**
     * Follow a lift both ways.
     * 
     * @param lift The lift.
     */
    private void follow(Lift lift)
    {
        mark(reached, lift.to(), reached[lift.from()]);
        mark(back, lift.from(), back[lift.to()]);
    }

    /**
     * Follow a run both ways.
     * 
     * @param index The index of the run.
     */
    private void follow(int index)
    {
        final Run run = resort.runs().get(index);
        followStart(index, run.start(), run.path().getPoint(0));
        followEnd(index, run.end(), run.path().getPoint(getLast(index)));
    }

    /**
     * Follow the top of a run both ways.
     * 
     * @param index The index of the run.
     * @param start Its top.
     * @param place The place of its top.
     */
    private void followStart(int index, RunEnd start, GroundPoint place)
    {
        if (start.isStation())
        {
            if (reached[start.station()])
            {
                enter(index, 0);
            }
            mark(back, start.station(), exits[index] != NOWHERE);
        }
        else if (start.isRun())
        {
            final int point = resort.runs().get(start.run()).path().getNearest(place);
            if (entries[start.run()] <= point)
            {
                enter(index, 0);
            }
            if (exits[index] != NOWHERE)
            {
                leave(start.run(), point);
            }
        }
    }

    /**
     * Follow the bottom of a run both ways.
     * 
     * @param index The index of the run.
     * @param end Its bottom.
     * @param place The place of its bottom.
     */
    private void followEnd(int index, RunEnd end, GroundPoint place)
    {
        if (end.isStation())
        {
            if (back[end.station()])
            {
                leave(index, getLast(index));
            }
            mark(reached, end.station(), entries[index] != NEVER);
        }
        else if (end.isRun())
        {
            final int point = resort.runs().get(end.run()).path().getNearest(place);
            if (exits[end.run()] >= point)
            {
                leave(index, getLast(index));
            }
            if (entries[index] != NEVER)
            {
                enter(end.run(), point);
            }
        }
    }

    /**
     * Mark a station.
     * 
     * @param marks The marks.
     * @param station The index of the station.
     * @param marked Whether to mark it.
     */
    private void mark(boolean[] marks, int station, boolean marked)
    {
        if (marked && !marks[station])
        {
            marks[station] = true;
            changed = true;
        }
    }

    /**
     * Enter a run.
     * 
     * @param run The index of the run.
     * @param point The index of the point.
     */
    private void enter(int run, int point)
    {
        if (point < entries[run])
        {
            entries[run] = point;
            changed = true;
        }
    }

    /**
     * Leave a run on the way back to the town.
     * 
     * @param run The index of the run.
     * @param point The index of the point.
     */
    private void leave(int run, int point)
    {
        if (point > exits[run])
        {
            exits[run] = point;
            changed = true;
        }
    }

    /**
     * Get the last point of a run.
     * 
     * @param run The index of the run.
     * @return The index of the point.
     */
    private int getLast(int run)
    {
        return resort.runs().get(run).path().size() - 1;
    }

    /**
     * How a lift or a run is linked with the town.
     */
    public enum Link
    {
        /** Both ways. */
        LINKED(""),
        /** Nobody can go there from the town. */
        UNREACHED("link.unreached"),
        /** It is reached, and does not lead back to the town. */
        NO_RETURN("link.no_return");

        /** The key of its text. */
        private final String key;

        /**
         * Create the link.
         * 
         * @param key The key of its text.
         */
        Link(String key)
        {
            this.key = key;
        }

        /**
         * Get the link of a lift or of a run.
         * 
         * @param reached Whether it is reached from the town.
         * @param back Whether it leads back to the town.
         * @return The link.
         */
        static Link of(boolean reached, boolean back)
        {
            if (!reached)
            {
                return UNREACHED;
            }
            return back ? LINKED : NO_RETURN;
        }

        /**
         * Get the key of its text.
         * 
         * @return The key, empty for {@link #LINKED}.
         */
        public String getKey()
        {
            return key;
        }
    }
}
