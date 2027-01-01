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
package com.b3dgs.snowcracy.parklife;

import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkPlan;

/**
 * Somebody who rides down the snowpark, on skis or on a snowboard, from a feature to the next one.
 */
public final class Rider
{
    /** The outfits, those on skis first. */
    static final int LOOKS = 8;
    /** How fast they go on the snow, in meters by second. */
    private static final double SPEED = 8;
    /** How fast they slide on a rail. */
    private static final double SLIDING = 6.5;
    /** How much faster they go to a larger jump, for each meter of its table. */
    private static final double FLYING = 0.2;
    /** How fast they go down a halfpipe. */
    private static final double PIPING = 4.6;
    /** How often the best rider leaves a feature for each level under the hardest one. */
    private static final double PASSING = 0.45;
    /** How long the first ones take to come, in seconds: about a way down, for a steady flow. */
    private static final double ARRIVING = 45;
    /** How long they wait at most at the top, in seconds. */
    private static final double WAITING = 12;
    /** How long they are away between two descents, in seconds. */
    private static final double AWAY = 7;
    /** How long they are happy at the bottom, in seconds. */
    private static final double HAPPY = 2;
    /** The chance to be happy at the bottom. */
    private static final double HAPPINESS = 0.35;
    /** The end of the way, past the last feature, in meters. */
    private static final double BOTTOM = ParkPlan.LENGTH + 14;
    /** How far before a feature a rider goes straight, in meters. */
    private static final double RUN_IN = 3;
    /** How far a rider has to go down to go one meter across. */
    private static final double TURNING = 1.1;
    /** The skill under which the hard features are left to the others. */
    private static final double NOVICE = 0.4;
    /** How often a rider turns, in turns by meter. */
    private static final double CARVING = 0.055;
    /** How wide the turns are, in meters. */
    private static final double WIDTH = 1;
    /** The least turn that is seen. */
    private static final double TURN = 0.3;
    /** The tries to find a way to the bottom. */
    private static final int TRIES = 6;

    /** The random numbers. */
    private final RandomSource random;
    /** Its place at the top, in meters along the slope. */
    private final double startX;
    /** Its place at the top, in meters across the slope. */
    private final double startY;
    /** The way to the next feature or to the bottom. */
    private final Way way = new Way();
    /** What it does on a feature. */
    private final Trick trick;
    /** What it does. */
    private State state = State.AWAY;
    /** The feature it goes to or rides, <code>null</code> on the way to the bottom. */
    private Fixture target;
    /** The time left in the state, in seconds. */
    private double clock;
    /** How good it is, from 0 to 1. */
    private double skill;
    /** Its outfit. */
    private int look;
    /** Its place along the slope, in meters. */
    private double x;
    /** Its place across the slope, in meters. */
    private double y;
    /** Its picture. */
    private int pose = Pose.WAITING;

    /**
     * Create a rider who is not there yet.
     * 
     * @param random The random numbers.
     * @param startX Its place at the top, in meters along the slope.
     * @param startY Its place at the top, in meters across the slope.
     */
    Rider(RandomSource random, double startX, double startY)
    {
        super();
        this.random = random;
        this.startX = startX;
        this.startY = startY;
        trick = new Trick(random);
        clock = random.nextDouble() * ARRIVING;
    }

    /**
     * Go on.
     * 
     * @param open What can be ridden.
     * @param standing All that stands in the park.
     * @param welcome Whether it may come again.
     * @param boards The part of the people on a snowboard.
     * @param seconds The time since the last call, in seconds.
     */
    void update(List<Fixture> open, List<Fixture> standing, boolean welcome, double boards, double seconds)
    {
        clock -= seconds;
        if (state == State.RIDE)
        {
            ride(open, standing, seconds);
        }
        else if (state == State.TRICK)
        {
            x += seconds * getSpeed();
            if (trick.update(x - getStart(), seconds))
            {
                y = getY();
                choose(open, standing);
            }
        }
        else if (clock <= 0)
        {
            go(open, standing, welcome, boards);
        }
    }

    /**
     * Do the next thing after a wait.
     * 
     * @param open What can be ridden.
     * @param standing All that stands in the park.
     * @param welcome Whether it may come again.
     * @param boards The part of the people on a snowboard.
     */
    private void go(List<Fixture> open, List<Fixture> standing, boolean welcome, double boards)
    {
        if (state == State.WAIT)
        {
            choose(open, standing);
        }
        else if (state == State.HAPPY)
        {
            leave();
        }
        else if (welcome)
        {
            come(boards);
        }
        else
        {
            clock = random.nextDouble() * ARRIVING;
        }
    }

    /**
     * Come to the top.
     * 
     * @param boards The part of the people on a snowboard.
     */
    private void come(double boards)
    {
        state = State.WAIT;
        clock = random.nextDouble() * WAITING;
        skill = random.nextDouble();
        look = random.nextInt(0, LOOKS / 2 - 1) + (random.nextDouble() < boards ? LOOKS / 2 : 0);
        x = startX;
        y = startY;
        pose = Pose.WAITING;
        target = null;
    }

    /**
     * Go away for a while.
     */
    private void leave()
    {
        state = State.AWAY;
        clock = AWAY * (1 + random.nextDouble());
    }

    /**
     * Forget what it does if its feature is no longer there.
     * 
     * @param open What can be ridden.
     */
    void check(List<Fixture> open)
    {
        if (target != null && !open.contains(target))
        {
            leave();
        }
    }

    /**
     * Get how fast it is on its feature.
     * 
     * @return The speed, in meters by second.
     */
    private double getSpeed()
    {
        final Profile profile = Profile.get(target.feature());
        return switch (target.feature().getKind())
        {
            case SLIDE -> SLIDING;
            case JUMP -> SPEED + FLYING * (profile.end - profile.lip);
            case PIPE -> PIPING;
        };
    }

    /**
     * Get where its feature starts.
     * 
     * @return The place along the slope, in meters.
     */
    private double getStart()
    {
        return target.tx() * ParkPlan.CELL;
    }

    /**
     * Ride on the snow.
     * 
     * @param open What can be ridden.
     * @param standing All that stands in the park.
     * @param seconds The time since the last call, in seconds.
     */
    private void ride(List<Fixture> open, List<Fixture> standing, double seconds)
    {
        x += SPEED * seconds;
        final double share = way.getShare(x);
        // The turns are wide in the middle of the way, and end before a feature.
        final double swing = WIDTH * 4 * share * (1 - share);
        final double angle = 2 * Math.PI * CARVING * x;
        final double before = y;
        y = way.getY(x) + swing * Maths.sin(angle);
        final double side = (y - before) / Math.max(Double.MIN_NORMAL, SPEED * seconds);
        final int turn = side > 0 ? Pose.FAR : Pose.NEAR;
        pose = Math.abs(side) < TURN ? Pose.RIDE : turn;
        if (way.isOver(x))
        {
            if (target != null && open.contains(target))
            {
                state = State.TRICK;
                trick.start(target.feature());
            }
            else if (target != null)
            {
                choose(open, standing);
            }
            else if (random.nextDouble() < HAPPINESS)
            {
                state = State.HAPPY;
                clock = HAPPY;
                pose = Pose.JOY;
            }
            else
            {
                leave();
            }
        }
    }

    /**
     * Choose the next feature among the first ones that can be reached, or go to the bottom.
     * 
     * @param open What can be ridden.
     * @param standing All that stands in the park.
     */
    private void choose(List<Fixture> open, List<Fixture> standing)
    {
        state = State.RIDE;
        target = null;
        int found = 0;
        double first = Double.MAX_VALUE;
        for (int i = 0; i < open.size(); i++)
        {
            final Fixture next = open.get(i);
            if (isWished(next) && reach(next, standing) && next.tx() * ParkPlan.CELL < first)
            {
                // What starts after the end of another one is for later.
                first = Math.min(first, next.getEndX() * ParkPlan.CELL);
                found++;
                if (target == null || target.tx() >= next.getEndX() || random.nextInt(1, found) == 1)
                {
                    target = next;
                }
            }
        }
        if (target == null)
        {
            goDown(standing);
        }
        else
        {
            reach(target, standing);
        }
    }

    /**
     * Tell whether it wants to ride a feature: the better it is, the more easy ones it leaves, for the hard ones.
     * 
     * @param fixture The feature.
     * @return <code>false</code> if it is too hard or left.
     */
    private boolean isWished(Fixture fixture)
    {
        final int easier = Grade.RED.compareTo(fixture.feature().getGrade());
        return skill < NOVICE ? easier > 0 : random.nextDouble() > skill * easier * PASSING;
    }

    /**
     * Look for a way to a feature.
     * 
     * @param next The feature.
     * @param standing All that stands in the park.
     * @return <code>true</code> if it can be reached, <code>false</code> if it is behind, too close or hidden.
     */
    private boolean reach(Fixture next, List<Fixture> standing)
    {
        final double nextX = next.tx() * ParkPlan.CELL;
        final double nextY = getMiddle(next);
        final double room = nextX - RUN_IN - x;
        if (room < Math.abs(nextY - y) * TURNING)
        {
            return false;
        }
        way.set(x, y, nextX, nextY);
        return way.find(standing);
    }

    /**
     * Get the middle of a feature.
     * 
     * @param fixture The feature.
     * @return The place across the slope, in meters.
     */
    private static double getMiddle(Fixture fixture)
    {
        return (fixture.ty() + fixture.getEndY()) * ParkPlan.CELL / 2;
    }

    /**
     * Go to the bottom, beside the features if there is room.
     * 
     * @param standing All that stands in the park.
     */
    private void goDown(List<Fixture> standing)
    {
        way.set(x, y, BOTTOM, y);
        for (int i = 0; i < TRIES && !way.find(standing); i++)
        {
            way.set(x, y, BOTTOM, ParkPlan.CELL * random.nextInt(1, ParkPlan.ROWS - 1));
        }
    }

    /**
     * Tell whether it is seen.
     * 
     * @return <code>false</code> between two descents.
     */
    boolean isThere()
    {
        return state != State.AWAY;
    }

    /**
     * Get its place along the slope.
     * 
     * @return The distance from the top of the park, in meters.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get its place across the slope.
     * 
     * @return The distance from the near side of the park, in meters.
     */
    public double getY()
    {
        return state == State.TRICK ? target.ty() * ParkPlan.CELL + trick.getAcross() : y;
    }

    /**
     * Get its height.
     * 
     * @return The height above the slope, in meters.
     */
    public double getHeight()
    {
        return state == State.TRICK ? trick.getHeight() : 0;
    }

    /**
     * Get the height of what is under it, where its shadow is.
     * 
     * @return The height above the slope, in meters.
     */
    public double getGround()
    {
        return state == State.TRICK ? trick.getGround() : 0;
    }

    /**
     * Get its picture.
     * 
     * @return The column in the file.
     */
    public int getPose()
    {
        return state == State.TRICK ? trick.getPose() : pose;
    }

    /**
     * Get its outfit.
     * 
     * @return The line in the file.
     */
    public int getLook()
    {
        return look;
    }

    /**
     * Get when it is drawn: after what has a smaller depth. On a feature it is over all that holds it.
     * 
     * @return The depth, that of a cell being its column without its row.
     */
    public double getDepth()
    {
        final double column = x / ParkPlan.CELL;
        final double row = getY() / ParkPlan.CELL;
        final double depth;
        if (state != State.TRICK)
        {
            depth = Math.floor(column) - Math.floor(row);
        }
        else if (target.feature().getKind() == Feature.Kind.PIPE)
        {
            depth = Math.ceil(column - row);
        }
        else
        {
            final double across = Math.floor(column - target.tx() + row - target.ty() + 1);
            depth = target.tx() - target.ty() + Math.min(target.feature().getColumns() - 1.0, across);
        }
        return depth;
    }

    /**
     * What a rider does.
     */
    private enum State
    {
        /** It is not in the park. */
        AWAY,
        /** It waits at the top. */
        WAIT,
        /** It rides on the snow. */
        RIDE,
        /** It rides a feature. */
        TRICK,
        /** It is happy at the bottom. */
        HAPPY
    }
}
