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
package com.b3dgs.snowcracy.crowd;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.visitors.Leg;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.SkiLevel;
import com.b3dgs.snowcracy.visitors.Traffic;
import com.b3dgs.snowcracy.visitors.Trails;
import com.b3dgs.snowcracy.visitors.Visitors;

/**
 * The parties seen on the map. They move much faster than the days: a day is a few seconds, and a ride must be seen. A
 * party that goes home leaves its place to one that comes. In the night they ski down and go away. The visitors do not
 * depend on what is seen.
 */
public final class Crowd
{
    /** The most parties seen: a larger crowd hides the runs. */
    static final int MOST = 160;
    /** How many times faster than the real ones the skiers move, at the normal speed. */
    private static final double PACE = 30;
    /** The time to appear or to go away, in seconds. */
    private static final double FADE = 0.4;
    /** The time over which those who arrive leave the town, in seconds. */
    private static final double ARRIVAL = 6;
    /** The same when the lifts open after a night, and everybody comes. */
    private static final double MORNING = 60;
    /** The shortest time of a leg, so that a short one takes no whole step. */
    private static final double SHORTEST = 0.05;

    /** The longest time of a move, in seconds of the normal speed: a shorter one never jumps over the bend of a run. */
    private static final double LONGEST = 0.25;
    /** From how many times faster than at the normal speed the skiers leave a trail: the eye loses them. */
    private static final double TRAILED = 10;

    /** The random numbers of what is seen only. */
    private final RandomSource random = new RandomSource(1);
    /** The parties seen. */
    private final List<Walker> walkers = new ArrayList<>();
    /** The view of the area, <code>null</code> before the first one. */
    private MapView view;
    /** Where the skiers go. */
    private Traffic traffic;
    /** The legs they follow. */
    private Leg[] legs = {};
    /** The line of each leg. */
    private Track[] tracks = {};
    /** The line of each moving carpet, under its tunnel. */
    private final List<Track> tunnels = new ArrayList<>();
    /** The party followed, <code>null</code> for none. */
    private Party followed;
    /** How much all of them are seen, from 0 to 1. */
    private double alpha = 1;
    /** Whether the lifts are closed until the morning. */
    private boolean night;
    /** Whether everybody is down for the night. */
    private boolean deserted;
    /** Whether nobody came yet since the night. */
    private boolean rested;
    /** The trails they leave when they are too fast to be followed. */
    private final Streaks streaks = new Streaks();

    /**
     * Create an empty crowd.
     */
    public Crowd()
    {
        super();
    }

    /**
     * Take the visitors of the day.
     * 
     * @param seen The view of the area.
     * @param visitors The visitors.
     */
    public void show(MapView seen, Visitors visitors)
    {
        final Trails before = traffic == null ? null : traffic.getTrails();
        final boolean moved = view != seen;
        view = seen;
        traffic = visitors.getTraffic();
        if (moved || before != traffic.getTrails())
        {
            open(traffic.getTrails());
        }
        if (!night)
        {
            replace(visitors.getParties());
        }
        else if (deserted)
        {
            // The night came while the map was not seen.
            walkers.clear();
        }
    }

    /**
     * Close the lifts for the night, or open them again: the next parties shown then come from the town.
     * 
     * @param closed Whether they are closed.
     * @param over Whether the last skiers are down too: those who are left go away.
     */
    public void setNight(boolean closed, boolean over)
    {
        night = closed;
        deserted = closed && over;
        rested |= closed;
    }

    /**
     * Forget everybody, for another area.
     */
    public void clear()
    {
        walkers.clear();
        followed = null;
        traffic = null;
        rested = false;
        legs = new Leg[0];
        tracks = new Track[0];
        tunnels.clear();
    }

    /**
     * Let the skiers move.
     * 
     * @param seconds The time of the player, in seconds.
     * @param haste How many times faster than at the normal speed they move, 0 when it is too fast to see them.
     * @param paused Whether the time is stopped: they stop too.
     */
    public void update(double seconds, double haste, boolean paused)
    {
        final double step = seconds / FADE;
        final boolean blurred = haste <= 0 && !paused;
        if (deserted && alpha <= 0)
        {
            // Nobody was seen: they do not come back to go away.
            walkers.clear();
        }
        alpha = blurred ? Math.max(0, alpha - step) : Math.min(1, alpha + step);
        for (int i = walkers.size() - 1; i >= 0; i--)
        {
            final Walker walker = walkers.get(i);
            if (walker.fade(step))
            {
                walkers.remove(i);
            }
            else if (!paused)
            {
                move(walker, seconds * haste, haste >= TRAILED);
            }
        }
        rested &= night || walkers.isEmpty();
        streaks.update(seconds, haste >= TRAILED && !paused);
    }

    /**
     * Follow a party.
     * 
     * @param party The party, <code>null</code> for none.
     */
    public void follow(Party party)
    {
        followed = party;
    }

    /**
     * Get the party followed.
     * 
     * @return The party, <code>null</code> for none.
     */
    public Party getFollowed()
    {
        return followed;
    }

    /**
     * Get how much the crowd is seen.
     * 
     * @return From 0 to 1.
     */
    double getAlpha()
    {
        return alpha;
    }

    /**
     * Get the parties seen.
     * 
     * @return The parties.
     */
    List<Walker> getWalkers()
    {
        return walkers;
    }

    /**
     * Get the trails they leave when they are too fast to be followed.
     * 
     * @return The trails.
     */
    Streaks getStreaks()
    {
        return streaks;
    }

    /**
     * Get the lines of the legs.
     * 
     * @return The line of each leg.
     */
    Track[] getTracks()
    {
        return tracks;
    }

    /**
     * Get the lines of the moving carpets that are open.
     * 
     * @return The lines.
     */
    List<Track> getTunnels()
    {
        return tunnels;
    }

    /**
     * Find where somebody is.
     * 
     * @param walker The party.
     * @param member The number in the party.
     * @param spot The place, filled.
     */
    void locate(Walker walker, int member, Spot spot)
    {
        spot.sideX = 0;
        spot.sideY = 0;
        spot.waiting = false;
        final double late = walker.getTime() - member * Walker.GAP;
        if (tracks.length == 0 || walker.getLeg() == Walker.NONE)
        {
            stand(spot);
            walker.queue(member, spot);
        }
        else if (walker.getTime() < 0)
        {
            tracks[walker.getLeg()].locate(0, spot);
            spot.family = null;
            walker.queue(member, spot);
        }
        else if (late < 0 && walker.getBefore() != Walker.NONE && !Traffic.isQueued(legs[walker.getLeg()]))
        {
            // The first ones already are on the next leg.
            final double time = getTime(walker, walker.getBefore());
            locate(walker, member, walker.getBefore(), time + late, spot);
        }
        else
        {
            locate(walker, member, walker.getLeg(), Math.max(0, late), spot);
        }
    }

    /**
     * Find where somebody is on a leg.
     * 
     * @param walker The party.
     * @param member The number in the party.
     * @param leg The index of the leg.
     * @param time The time on it, in seconds of the player.
     * @param spot The place, filled.
     */
    private void locate(Walker walker, int member, int leg, double time, Spot spot)
    {
        tracks[leg].locate(time / getTime(walker, leg), spot);
        if (legs[leg].isRun())
        {
            walker.turn(member, time, spot);
        }
    }

    /**
     * Stand in the town.
     * 
     * @param spot The place, filled.
     */
    private void stand(Spot spot)
    {
        final GroundPoint town = traffic.getTrails().getResort().stations().get(0).getPoint();
        spot.x = view.getX(town);
        spot.y = view.getY(town);
        spot.seen = true;
        spot.family = null;
    }

    /**
     * Take the legs of a day.
     * 
     * @param trails What is open.
     */
    private void open(Trails trails)
    {
        final Leg[] next = trails.getLegs().toArray(new Leg[0]);
        final int[] indexes = new int[legs.length];
        for (int i = 0; i < indexes.length; i++)
        {
            indexes[i] = find(legs[i], next);
        }
        legs = next;
        tracks = new Track[legs.length];
        tunnels.clear();
        for (int i = 0; i < tracks.length; i++)
        {
            tracks[i] = new Track(view, trails.getResort(), legs[i]);
            if (tracks[i].getFamily() == LiftFamily.CARPET)
            {
                tunnels.add(tracks[i]);
            }
        }
        walkers.forEach(walker -> walker.change(indexes));
        streaks.open(tracks);
    }

    /**
     * Find a leg among others.
     * 
     * @param leg The leg.
     * @param others The others.
     * @return Its index, {@link Walker#NONE} without any.
     */
    private static int find(Leg leg, Leg[] others)
    {
        for (int i = 0; i < others.length; i++)
        {
            if (leg.isAlong(others[i]))
            {
                return i;
            }
        }
        return Walker.NONE;
    }

    /**
     * Replace the parties that went home.
     * 
     * @param parties The parties in the resort.
     */
    private void replace(List<Party> parties)
    {
        final Set<Party> seen = new HashSet<>();
        walkers.forEach(walker -> seen.add(walker.getParty()));
        final Deque<Party> coming = new ArrayDeque<>();
        for (final Party party : parties)
        {
            if (!seen.contains(party))
            {
                coming.add(party);
            }
        }
        final boolean empty = walkers.isEmpty();
        walkers.forEach(walker -> replace(walker, coming));
        while (walkers.size() < MOST && !coming.isEmpty())
        {
            walkers.add(new Walker(coming.remove(), random, !empty || rested));
        }
    }

    /**
     * Give the place of a party that went home to one that comes.
     * 
     * @param walker The party.
     * @param coming The parties that come, less the one taken.
     */
    private static void replace(Walker walker, Deque<Party> coming)
    {
        if (walker.getParty().isGone())
        {
            if (coming.isEmpty())
            {
                walker.leave();
            }
            else
            {
                walker.setParty(coming.remove());
            }
        }
    }

    /**
     * Put a party anywhere on the trails: all of them would leave the town together when the lifts open again.
     * 
     * @param walker The party.
     */
    private void drop(Walker walker)
    {
        final SkiLevel level = walker.getParty().getLevel();
        double left = random.nextDouble();
        for (int i = 0; i < legs.length; i++)
        {
            left -= traffic.getShare(level, i);
            if (left < 0)
            {
                walker.appear(i, random.nextDouble() * getTime(walker, i));
                return;
            }
        }
    }

    /**
     * Let a party move for a time, in small moves so that it goes as far at any speed.
     * 
     * @param walker The party.
     * @param time The time, in seconds of the normal speed.
     * @param trailed Whether it leaves a trail.
     */
    private void move(Walker walker, double time, boolean trailed)
    {
        final int moves = Math.max(1, (int) Math.ceil(time / LONGEST));
        for (int i = 0; i < moves; i++)
        {
            final int leg = walker.getLeg();
            final double before = walker.getTime();
            walker.pass(time / moves);
            final double after = walker.getTime();
            move(walker);
            if (trailed && leg != Walker.NONE)
            {
                mark(walker, leg, before, after);
                if (walker.getLeg() != leg)
                {
                    mark(walker, walker.getLeg(), 0, walker.getTime());
                }
            }
        }
    }

    /**
     * Leave a trail on a part of a leg, when it is a run.
     * 
     * @param walker The party.
     * @param leg The index of the leg, {@link Walker#NONE} for the town.
     * @param from The time on it before, in seconds of the normal speed, under 0 in the queue.
     * @param to The time on it after.
     */
    private void mark(Walker walker, int leg, double from, double to)
    {
        if (leg != Walker.NONE && to > 0 && legs[leg].isRun())
        {
            final double whole = getTime(walker, leg);
            streaks.pass(leg,
                         walker.getParty().getNumber(),
                         Maths.clamp(from / whole, 0, 1),
                         Maths.clamp(to / whole, 0, 1));
        }
    }

    /**
     * Move a party to its next leg once it did the current one.
     * 
     * @param walker The party.
     */
    private void move(Walker walker)
    {
        if (deserted)
        {
            walker.leave();
        }
        else if (night)
        {
            retire(walker);
        }
        else if (legs.length > 0)
        {
            if (walker.isArriving())
            {
                choose(walker,
                       traffic.getStart(random.nextDouble()),
                       random.nextDouble() * (rested ? MORNING : ARRIVAL));
            }
            else if (walker.getLeg() == Walker.NONE)
            {
                drop(walker);
            }
            else if (walker.getTime() >= getTime(walker, walker.getLeg()))
            {
                // What is left of the time is for the next leg.
                choose(walker, legs[walker.getLeg()].to(), getTime(walker, walker.getLeg()) - walker.getTime());
            }
        }
    }

    /**
     * Let a party go home once the lifts are closed: it ends its ride, skis down as far as it can and goes away.
     * 
     * @param walker The party.
     */
    private void retire(Walker walker)
    {
        final int leg = walker.getLeg();
        if (leg == Walker.NONE || walker.isArriving())
        {
            walker.leave();
        }
        else if (walker.getTime() >= getTime(walker, leg))
        {
            goDown(walker, legs[leg].to());
        }
        else if (walker.getTime() < 0)
        {
            // It was in the queue.
            goDown(walker, legs[leg].from());
        }
    }

    /**
     * Choose the next run of a party that goes home.
     * 
     * @param walker The party.
     * @param node Where it is.
     */
    private void goDown(Walker walker, int node)
    {
        final List<Integer> exits = traffic.getTrails().getExits(node);
        int next = Walker.NONE;
        double best = -1;
        for (int i = 0; i < exits.size(); i++)
        {
            final int exit = exits.get(i).intValue();
            final double chance = traffic.getChance(walker.getParty().getLevel(), exit);
            if (chance > best && (legs[exit].isRun() || legs[exit].isRideDown()))
            {
                next = exit;
                best = chance;
            }
        }
        if (next == Walker.NONE)
        {
            walker.leave();
        }
        else
        {
            walker.go(next, 0);
        }
    }

    /**
     * Choose the next leg of a party.
     * 
     * @param walker The party.
     * @param node Where it is.
     * @param rest The time it stays there first, in seconds of the player, under 0 when it already left.
     */
    private void choose(Walker walker, int node, double rest)
    {
        final List<Integer> exits = traffic.getTrails().getExits(node);
        int next = Walker.NONE;
        double left = random.nextDouble();
        for (int i = 0; i < exits.size() && left >= 0; i++)
        {
            next = exits.get(i).intValue();
            left -= traffic.getChance(walker.getParty().getLevel(), next);
        }
        final boolean queued = next != Walker.NONE && Traffic.isQueued(legs[next]);
        final double wait = queued ? traffic.getWait(legs[next].index()) : 0;
        walker.go(next, -rest - wait / PACE);
    }

    /**
     * Get the time of a leg.
     * 
     * @param walker The party.
     * @param leg The index of the leg.
     * @return The time, in seconds of the player.
     */
    private double getTime(Walker walker, int leg)
    {
        return Math.max(SHORTEST, traffic.getTime(walker.getParty().getLevel(), legs[leg]) / PACE);
    }
}
