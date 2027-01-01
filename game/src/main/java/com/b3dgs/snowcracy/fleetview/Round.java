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
package com.b3dgs.snowcracy.fleetview;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The night of a snow groomer: it leaves the town, grooms its runs one after the other, several times side by side,
 * and comes back.
 */
final class Round
{
    /** How fast a groomer goes on its way to a run, in meters per hour. */
    private static final double SPEED = 15_000;
    /** The largest share of the night spent on the way. */
    private static final double WAY = 0.35;
    /** How much is looked at around a place to know where it goes, in meters. */
    private static final double AROUND = 30;

    /** What is done, one after the other. */
    private final List<Leg> legs;
    /** How long it lasts, in hours. */
    private final double hours;

    /**
     * Create a night.
     * 
     * @param legs What is done, one after the other.
     * @param hours How long it lasts, in hours.
     */
    Round(List<Leg> legs, double hours)
    {
        super();
        this.legs = List.copyOf(legs);
        this.hours = hours;
        double way = 0;
        double work = 0;
        for (final Leg leg : legs)
        {
            if (leg.isWork())
            {
                work += leg.getLength();
            }
            else
            {
                way += leg.getLength();
            }
        }
        final double moving = Math.min(WAY * hours, way / SPEED);
        double time = 0;
        for (final Leg leg : legs)
        {
            final double duration = leg.isWork() ? (hours - moving) * leg.getLength() / work
                                                 : moving * leg.getLength() / Math.max(1, way);
            leg.setTime(time, duration);
            time += duration;
        }
    }

    /**
     * Get what is done.
     * 
     * @return The parts of the night, one after the other.
     */
    List<Leg> getLegs()
    {
        return legs;
    }

    /**
     * Get how long it lasts.
     * 
     * @return The duration, in hours.
     */
    double getHours()
    {
        return hours;
    }

    /**
     * Find where the groomer is.
     * 
     * @param time The time, in hours since it left.
     * @param passes How many times it follows each run, an odd number to go on from its other end.
     * @param spot Takes the place.
     */
    void locate(double time, int passes, Spot spot)
    {
        int index = 0;
        while (index < legs.size() - 1 && legs.get(index).getEnd() <= time)
        {
            index++;
        }
        final Leg leg = legs.get(index);
        final double share = leg.getShare(time) * (leg.isWork() ? passes : 1);
        final int pass = leg.isWork() ? Math.min(passes - 1, (int) share) : 0;
        final boolean back = pass % 2 == 1;
        final double place = back ? 1 - (share - pass) : share - pass;
        spot.work = leg.isWork();
        spot.pass = pass;
        head(leg, place, back ? -1 : 1, spot);
        final int point = leg.getIndex(place);
        final double part = leg.getPart(point, place);
        spot.x = Maths.mix(leg.getX(point), leg.getX(point + 1), part);
        spot.y = Maths.mix(leg.getY(point), leg.getY(point + 1), part);
        spot.visible = leg.isVisible(part < 1.0 / 2 ? point : point + 1);
    }

    /**
     * Find where the groomer goes.
     * 
     * @param leg What it does.
     * @param place Where it is, from 0 to 1.
     * @param way 1 towards the end, -1 towards the start.
     * @param spot Takes the direction.
     */
    private static void head(Leg leg, double place, int way, Spot spot)
    {
        final double around = AROUND / Math.max(AROUND, leg.getLength());
        final double before = Math.max(0, place - around);
        final double after = Math.min(1, place + around);
        final int from = leg.getIndex(before);
        final int to = leg.getIndex(after);
        final double fromPart = leg.getPart(from, before);
        final double toPart = leg.getPart(to, after);
        final double x = Maths.mix(leg.getX(to), leg.getX(to + 1), toPart)
                         - Maths.mix(leg.getX(from), leg.getX(from + 1), fromPart);
        final double y = Maths.mix(leg.getY(to), leg.getY(to + 1), toPart)
                         - Maths.mix(leg.getY(from), leg.getY(from + 1), fromPart);
        final double length = Maths.length(x, y);
        if (length > 0)
        {
            spot.headX = way * x / length;
            spot.headY = way * y / length;
        }
    }
}
