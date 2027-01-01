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

import com.b3dgs.lionengine.Angles;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.SkiLevel;

/**
 * A party on the map: the leg it is on, and how far.
 */
final class Walker
{
    /** No leg: it stands in the town. */
    static final int NONE = -1;
    /** The most people of a party that are drawn. */
    static final int MOST = 5;
    /** The time between two of them, in seconds of the player. */
    static final double GAP = 0.3;
    /** The people drawn for a class: an instructor and the pupils behind. */
    private static final int CLASS = 6;
    /** The places in a queue. */
    private static final int PLACES = 40;
    /** The angle between two places of a queue, in degrees: they never line up. */
    private static final double TURN = 137.5;
    /** The space between the places of a queue, in units of the marks of the map. */
    private static final double SPACE = 4;
    /** The waves of a skier on a run, in degrees for each second. */
    private static final double WAVES = 260;
    /** The width of these waves, in units of the marks of the map. */
    private static final double WIDTH = 2.2;
    /** The waves are flat on the picture. */
    private static final double FLAT = 0.45;

    /** Who they are. */
    private Party party;
    /** The place in the queues. */
    private final int place;
    /** The leg, {@link #NONE} in the town. */
    private int leg = NONE;
    /** The leg before, {@link #NONE} without any. */
    private int before = NONE;
    /** The time on the leg, negative while it waits before it, in seconds of the player. */
    private double time;
    /** How much it is seen, from 0 to 1. */
    private double alpha;
    /** Whether it goes away. */
    private boolean leaving;
    /** Whether it just came, and starts in the town. */
    private boolean arriving;
    /** Its last places, while it is too fast to be followed. */
    private final Trail trail = new Trail();

    /**
     * Create a party in the town.
     * 
     * @param party Who they are.
     * @param random The random numbers.
     * @param arriving Whether it just came, and starts in the town.
     */
    Walker(Party party, RandomSource random, boolean arriving)
    {
        super();
        this.party = party;
        this.arriving = arriving;
        place = random.nextInt(0, PLACES - 1);
    }

    /**
     * Get who they are.
     * 
     * @return The party.
     */
    Party getParty()
    {
        return party;
    }

    /**
     * Let another party take the place of the one that went home.
     * 
     * @param next The party.
     */
    void setParty(Party next)
    {
        party = next;
    }

    /**
     * Tell whether it just came, and starts in the town.
     * 
     * @return <code>true</code> if it did.
     */
    boolean isArriving()
    {
        return arriving;
    }

    /**
     * Appear somewhere on the map.
     * 
     * @param next The index of the leg.
     * @param start The time on it, in seconds of the player.
     */
    void appear(int next, double start)
    {
        go(next, start);
        alpha = 0;
        trail.clear();
    }

    /**
     * Get the leg.
     * 
     * @return Its index, {@link #NONE} in the town.
     */
    int getLeg()
    {
        return leg;
    }

    /**
     * Get the leg before.
     * 
     * @return Its index, {@link #NONE} without any.
     */
    int getBefore()
    {
        return before;
    }

    /**
     * Get its last places.
     * 
     * @return The trail, empty while it is slow enough to be followed.
     */
    Trail getTrail()
    {
        return trail;
    }

    /**
     * Go on a leg.
     * 
     * @param next The index of the leg, {@link #NONE} for the town.
     * @param start The time on it, negative to wait before it, in seconds of the player.
     */
    void go(int next, double start)
    {
        before = leg;
        leg = next;
        time = start;
        arriving = false;
    }

    /**
     * Take the new indexes of the legs.
     * 
     * @param indexes The new index of each one, {@link #NONE} for one that is closed.
     */
    void change(int[] indexes)
    {
        leg = leg == NONE ? NONE : indexes[leg];
        before = before == NONE ? NONE : indexes[before];
        if (leg == NONE)
        {
            time = 0;
        }
    }

    /**
     * Let the time pass.
     * 
     * @param seconds The time, in seconds of the player.
     */
    void pass(double seconds)
    {
        time += seconds;
    }

    /**
     * Get the time on the leg.
     * 
     * @return The time, negative while it waits before it, in seconds of the player.
     */
    double getTime()
    {
        return time;
    }

    /**
     * Let the party appear or go away.
     * 
     * @param step How much of it changes.
     * @return <code>true</code> once nothing is left of it.
     */
    boolean fade(double step)
    {
        alpha = leaving ? Math.max(0, alpha - step) : Math.min(1, alpha + step);
        return leaving && alpha <= 0;
    }

    /**
     * Go away.
     */
    void leave()
    {
        leaving = true;
    }

    /**
     * Get how much it is seen.
     * 
     * @return From 0 to 1.
     */
    double getAlpha()
    {
        return alpha;
    }

    /**
     * Count the people drawn.
     * 
     * @return The people.
     */
    int count()
    {
        return isClass() ? CLASS : Math.min(MOST, party.getSize());
    }

    /**
     * Tell whether it is drawn as a class of the ski school, with pupils of other parties.
     * 
     * @return <code>true</code> if it follows an instructor today.
     */
    private boolean isClass()
    {
        return party.getLessons().isTaught();
    }

    /**
     * Tell whether somebody is on a snowboard: a whole class is on the same equipment.
     * 
     * @param member The number in the party.
     * @return <code>true</code> on a snowboard, <code>false</code> on skis.
     */
    boolean isBoarder(int member)
    {
        return isClass() ? party.isBoardClass() : party.isBoarder(member);
    }

    /**
     * Get the outfit of somebody.
     * 
     * @param member The number in the party.
     * @param outfits The outfits of the adults.
     * @param children The outfits of the children, after the ones of the adults.
     * @return The outfit, the one after those of the children for an instructor.
     */
    int getOutfit(int member, int outfits, int children)
    {
        if (isClass() && member == 0)
        {
            return outfits + children;
        }
        final boolean child = isClass() ? party.getLessons().getAge() == Age.CHILD : party.isChild(member);
        return child ? outfits + (party.getNumber() + member) % children
                     : (party.getNumber() + member * (1 + place % 2)) % outfits;
    }

    /**
     * Stand in the queue.
     * 
     * @param member The number in the party.
     * @param spot The place, moved.
     */
    void queue(int member, Spot spot)
    {
        final int rank = place + member;
        final double radius = SPACE * Math.sqrt(rank + 1.0);
        spot.sideX = radius * Angles.cos(rank * TURN);
        spot.sideY = radius * Angles.sin(rank * TURN) * FLAT;
        spot.waiting = true;
    }

    /**
     * Turn on a run.
     * 
     * @param member The number in the party.
     * @param late The time on the leg, in seconds of the player.
     * @param spot The place, moved.
     */
    void turn(int member, double late, Spot spot)
    {
        final double pace = 1 + party.getLevel().getSpeed() / (2 * SkiLevel.EXPERT.getSpeed());
        final double angle = (late + place) * WAVES * pace;
        spot.sideX = WIDTH * Angles.sin(angle + member);
        spot.sideY = 0;
        spot.right = Angles.cos(angle + member) >= 0;
    }
}
