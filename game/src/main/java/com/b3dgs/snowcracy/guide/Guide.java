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
package com.b3dgs.snowcracy.guide;

import java.util.List;

import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.RunDraft;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Notice;
import com.b3dgs.snowcracy.season.Season;

/**
 * Finds the one thing a new player should do next, from what stands on the map: nothing has to be done in its order,
 * and something undone is told again. What was only looked at is kept, for all the games of the player.
 */
public final class Guide
{
    /** The time the last advice stays, in seconds. */
    static final double LAST = 20;
    /** The name of whether it helps. */
    private static final String ON_KEY = "on";
    /** The name of whether the visitors are known. */
    private static final String VISITORS_KEY = "visitors";
    /** The name of whether the town is known. */
    private static final String TOWN_KEY = "town";

    /** Whether it helps. */
    private boolean on = true;
    /** Whether the player looked at the visitors. */
    private boolean met;
    /** Whether the player looked at the town. */
    private boolean visited;
    /** How long the last advice is shown, in seconds. */
    private double shown;
    /** What to do next, <code>null</code> for nothing to tell. */
    private Advice advice;
    /** What it was found from, <code>null</code> to find it again. */
    private Known known;
    /** The search of a first lift, <code>null</code> before one is needed. */
    private LiftIdea idea;
    /** What the player does where it is searched. */
    private Planning searched;
    /** The resort the run is for. */
    private Resort linked;
    /** The way of a run down from the first lift, <code>null</code> for none. */
    private Path way;
    /** The top of the lift that needs a run, <code>null</code> for none. */
    private GroundPoint top;

    /**
     * Create the guide of a new player.
     */
    public Guide()
    {
        super();
    }

    /**
     * Find what to do next.
     * 
     * @param seconds The time passed.
     * @param planning What the player does on the map.
     * @param season The days.
     * @return <code>true</code> if something else is to be shown.
     */
    public boolean update(double seconds, Planning planning, Season season)
    {
        final Advice before = advice;
        if (known == null || !known.isSame(planning, season))
        {
            known = new Known(planning, planning.getRevision(), season, season.getRevision());
            advice = on ? find(planning, season) : null;
        }
        if (before == Advice.TIME && !season.isPaused())
        {
            drop(planning);
        }
        rest(seconds);
        final boolean lift = advice != null && advice.isOfLift();
        final boolean found = lift ? search(planning) : findWay(planning);
        planning.setHint(lift ? getLiftTop() : null);
        return found || advice != before;
    }

    /**
     * Put the tool away once the time runs: the quiet days before the winter fly by only when no tool is in the hand.
     * 
     * @param planning What the player does on the map.
     */
    private static void drop(Planning planning)
    {
        if (planning.getTool() != Tool.SELECT)
        {
            planning.choose(Tool.SELECT);
        }
    }

    /**
     * Leave the player alone once the last advice was shown long enough.
     * 
     * @param seconds The time passed.
     */
    private void rest(double seconds)
    {
        shown = advice == Advice.END ? shown + seconds : 0;
        if (shown > LAST)
        {
            on = false;
            known = null;
            advice = null;
        }
    }

    /**
     * Turn it on from the start, or off.
     */
    public void toggle()
    {
        on = !on;
        met = false;
        visited = false;
        shown = 0;
        known = null;
    }

    /**
     * Tell whether it helps.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isOn()
    {
        return on;
    }

    /**
     * Keep that the player looks at the visitors, once there are some.
     * 
     * @return <code>true</code> if this is new.
     */
    public boolean meet()
    {
        final boolean fresh = on && !met && advice == Advice.SKIERS;
        met |= fresh;
        known = fresh ? null : known;
        return fresh;
    }

    /**
     * Keep that the player looks at the town.
     * 
     * @return <code>true</code> if this is new.
     */
    public boolean visit()
    {
        final boolean fresh = on && !visited;
        visited |= fresh;
        known = fresh ? null : known;
        return fresh;
    }

    /**
     * Get what to do next.
     * 
     * @return The advice, <code>null</code> for nothing to tell.
     */
    public Advice getAdvice()
    {
        return advice;
    }

    /**
     * Get the end of the lift it proposes.
     * 
     * @return The place, <code>null</code> for none.
     */
    GroundPoint getLiftTop()
    {
        return idea == null ? null : idea.getTop();
    }

    /**
     * Get the top of the lift that needs a run.
     * 
     * @return The place, <code>null</code> for none.
     */
    GroundPoint getRunTop()
    {
        return top;
    }

    /**
     * Get the run it proposes.
     * 
     * @return Its way, <code>null</code> for none.
     */
    Path getWay()
    {
        return way;
    }

    /**
     * Write what the player knows.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(ON_KEY, on);
        file.put(VISITORS_KEY, met);
        file.put(TOWN_KEY, visited);
    }

    /**
     * Read what the player knows.
     * 
     * @param file What was written.
     */
    public void read(StateReader file)
    {
        on = file.getBoolean(ON_KEY, true);
        met = file.getBoolean(VISITORS_KEY, false);
        visited = file.getBoolean(TOWN_KEY, false);
    }

    /**
     * Find what to do next.
     * 
     * @param planning What the player does on the map.
     * @param season The days.
     * @return The advice, <code>null</code> for nothing to tell.
     */
    private Advice find(Planning planning, Season season)
    {
        final Access access = planning.getEditor().getAccess();
        final List<Lift> lifts = planning.getEditor().getResort().lifts();
        int reached = -1;
        for (int i = 0; i < lifts.size(); i++)
        {
            final Access.Link link = access.getLift(i);
            if (link == Access.Link.LINKED)
            {
                return planning.getPoints().isEmpty() ? findNext(season) : null;
            }
            reached = link == Access.Link.NO_RETURN && reached < 0 ? i : reached;
        }
        final Advice next;
        if (reached < 0)
        {
            next = findLift(planning);
        }
        else
        {
            next = findRun(planning);
        }
        return next;
    }

    /**
     * Find what to do for the first lift.
     * 
     * @param planning What the player does on the map.
     * @return The advice, <code>null</code> if the player goes another way.
     */
    private static Advice findLift(Planning planning)
    {
        final List<GroundPoint> points = planning.getPoints();
        final Advice next;
        if (planning.getTool() != Tool.LIFT)
        {
            next = points.isEmpty() ? Advice.LIFT : null;
        }
        else if (points.isEmpty())
        {
            next = Advice.LIFT_START;
        }
        else if (!points.get(0).isSame(getTown(planning)))
        {
            next = null;
        }
        else
        {
            next = points.size() == 1 ? Advice.LIFT_END : Advice.LIFT_PLAN;
        }
        return next;
    }

    /**
     * Find what to do for the first run.
     * 
     * @param planning What the player does on the map.
     * @return The advice, <code>null</code> if the player does something else.
     */
    private static Advice findRun(Planning planning)
    {
        final boolean started = !planning.getPoints().isEmpty();
        final Advice next;
        if (planning.getTool() == Tool.RUN)
        {
            next = started ? Advice.RUN_END : Advice.RUN_START;
        }
        else
        {
            next = started ? null : Advice.RUN;
        }
        return next;
    }

    /**
     * Find what to do once a lift and its run are planned.
     * 
     * @param season The days.
     * @return The advice, <code>null</code> for nothing to tell.
     */
    private Advice findNext(Season season)
    {
        final Advice next;
        if (met)
        {
            next = visited ? Advice.END : Advice.TOWN;
        }
        else if (!season.isWinter() || !season.getOperation().hasBuiltRun())
        {
            next = season.isPaused() ? Advice.TIME : null;
        }
        else if (season.isPaused() && season.getNotice() == Notice.WINTER_STARTS)
        {
            next = Advice.WINTER;
        }
        else
        {
            next = season.getVisitors().countSkiers() > 0 ? Advice.SKIERS : Advice.SNOW;
        }
        return next;
    }

    /**
     * Get the town.
     * 
     * @param planning What the player does on the map.
     * @return Its place.
     */
    static GroundPoint getTown(Planning planning)
    {
        return planning.getEditor().getResort().stations().get(0).getPoint();
    }

    /**
     * Search a first lift a little more.
     * 
     * @param planning What the player does on the map.
     * @return <code>true</code> if it is found now.
     */
    private boolean search(Planning planning)
    {
        if (searched != planning)
        {
            searched = planning;
            idea = new LiftIdea(planning.getEditor(), planning.getView());
        }
        return idea.search();
    }

    /**
     * Find the lift that needs a run and the way of this run, once for each resort.
     * 
     * @param planning What the player does on the map.
     * @return <code>true</code> if it is found now.
     */
    private boolean findWay(Planning planning)
    {
        final Resort resort = planning.getEditor().getResort();
        final boolean needed = advice != null && advice.isOfRun() && linked != resort;
        if (needed)
        {
            linked = resort;
            final Access access = planning.getEditor().getAccess();
            int index = 0;
            while (access.getLift(index) != Access.Link.NO_RETURN)
            {
                index++;
            }
            top = resort.stations().get(resort.lifts().get(index).to()).getPoint();
            final RunDraft run = planning.getEditor().draftRun(List.of(top, getTown(planning)), null);
            way = run.problem() == Problem.NONE ? run.path() : null;
        }
        return needed;
    }

    /**
     * What an advice was found from: nothing is searched again until it changes.
     * 
     * @param planning What the player does on the map.
     * @param plan The count of its changes.
     * @param season The days.
     * @param days The count of their changes.
     */
    private record Known(Planning planning, int plan, Season season, int days)
    {
        /**
         * Tell whether nothing changed.
         * 
         * @param current What the player does on the map.
         * @param now The days.
         * @return <code>true</code> if the advice is still the same.
         */
        private boolean isSame(Planning current, Season now)
        {
            return current == planning && current.getRevision() == plan && now == season && now.getRevision() == days;
        }
    }
}
