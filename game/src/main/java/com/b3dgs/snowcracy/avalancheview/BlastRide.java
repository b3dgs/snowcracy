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
package com.b3dgs.snowcracy.avalancheview;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * A carrier that goes along a blasting line and drops its charges one after the other.
 */
final class BlastRide
{
    /** How fast the carrier goes, in meters per second: faster than a real one, so that it can be watched. */
    private static final double PACE = 320;
    /** The shortest and the longest ride, in seconds. */
    private static final double SHORTEST = 3;
    /** The longest ride, in seconds. */
    private static final double LONGEST = 7;
    /** The time a charge takes to fall, in seconds. */
    private static final double FALL = 0.35;
    /** The time a blast is seen, in seconds. */
    private static final double BLAST = 1.3;
    /** The pictures of a blast that shine by themselves. */
    private static final int FLASHES = 3;
    /** The time the carrier takes to appear and to go, in seconds. */
    private static final double FADE = 0.4;
    /** The size of the carrier, in units of the marks of the map. */
    private static final double CARRIER = 26;
    /** How far its middle hangs under the cable, in shares of its size. */
    private static final double HANG = 0.375;
    /** The size of a blast, in units of the marks of the map. */
    private static final double PUFF = 62;
    /** How far its middle is over the ground, in shares of its size. */
    private static final double RAISED = 0.28;

    /** The line. */
    private final BlastLine line;
    /** The column of each end and turn, in pixels of the picture. */
    private final double[] xs;
    /** The line of each end and turn, in pixels of the picture. */
    private final double[] ys;
    /** How far along the cable each of them is, in meters. */
    private final double[] places;
    /** The column of each blast, in pixels of the picture. */
    private final double[] blastXs;
    /** The line of each blast, in pixels of the picture. */
    private final double[] blastYs;
    /** When each charge goes off, in seconds. */
    private final double[] times;
    /** The time of the ride, in seconds. */
    private final double duration;
    /** The time since it left, in seconds. */
    private double time;
    /** The charges that went off. */
    private int count;

    /**
     * Create a ride.
     * 
     * @param line The line.
     * @param view The view of the area.
     */
    BlastRide(BlastLine line, MapView view)
    {
        super();
        this.line = line;
        final List<GroundPoint> cable = line.getPylons();
        xs = new double[cable.size()];
        ys = new double[xs.length];
        places = new double[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = view.getX(cable.get(i));
            ys[i] = view.getY(cable.get(i));
            places[i] = i == 0 ? 0 : places[i - 1] + cable.get(i - 1).getDistance(cable.get(i));
        }
        final double length = places[places.length - 1];
        duration = Maths.clamp(length / PACE, SHORTEST, LONGEST);
        blastXs = new double[line.drops().size()];
        blastYs = new double[blastXs.length];
        times = new double[blastXs.length];
        for (int i = 0; i < times.length; i++)
        {
            final Station drop = line.drops().get(i);
            blastXs[i] = view.getX(drop.getPoint());
            blastYs[i] = view.getY(drop.getPoint());
            times[i] = duration * findPlace(cable, drop.getPoint()) / length + FALL;
        }
    }

    /**
     * Find how far along the cable a charge is dropped.
     * 
     * @param cable The places where the cable turns or ends.
     * @param drop Where the charge goes off.
     * @return The distance from the first end, in meters.
     */
    private double findPlace(List<GroundPoint> cable, GroundPoint drop)
    {
        double place = 0;
        double best = Double.MAX_VALUE;
        for (int i = 1; i < places.length; i++)
        {
            final double first = cable.get(i - 1).getDistance(drop);
            // The charge is right under the cable: both parts make the whole one there.
            final double away = first + drop.getDistance(cable.get(i)) - places[i] + places[i - 1];
            if (away < best)
            {
                best = away;
                place = places[i - 1] + first;
            }
        }
        return place;
    }

    /**
     * Let the carrier go on.
     * 
     * @param seconds The duration of the step, in seconds.
     * @return The charges that go off in this step.
     */
    int update(double seconds)
    {
        time += seconds;
        final int before = count;
        while (count < times.length && times[count] <= time)
        {
            count++;
        }
        return count - before;
    }

    /**
     * Get where the last charge went off.
     * 
     * @param back How many charges before the last one.
     * @return The place.
     */
    GroundPoint getBlast(int back)
    {
        return line.drops().get(count - 1 - back).getPoint();
    }

    /**
     * Tell whether there is nothing left to see.
     * 
     * @return <code>true</code> if it is over.
     */
    boolean isOver()
    {
        return time > duration + FALL + BLAST;
    }

    /**
     * Draw the carrier and the blasts.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param camera How the map is seen.
     * @param unit The size of a unit of the marks of the map, in pixels of the display.
     * @param light The light of the hour.
     */
    void draw(CommandBuffer commands, SlidePictures pictures, MapCamera camera, double unit, int light)
    {
        for (int i = 0; i < count; i++)
        {
            final double share = (time - times[i]) / BLAST;
            if (share < 1)
            {
                final int look = (int) (share * SlidePictures.BLASTS);
                // A flash lights itself.
                pictures.setLight(look < FLASHES ? SlidePictures.BRIGHT : light);
                final double size = PUFF * unit;
                pictures.draw(commands,
                              SlidePictures.Kind.BLAST,
                              look,
                              camera.getLeft() + blastXs[i] * camera.getScale(),
                              camera.getTop() + blastYs[i] * camera.getScale() - RAISED * size,
                              size,
                              size,
                              0,
                              1);
            }
        }
        pictures.setLight(light);
        if (time < duration)
        {
            final double place = time / duration * places[places.length - 1];
            int leg = 1;
            while (leg < places.length - 1 && places[leg] < place)
            {
                leg++;
            }
            final double share = (place - places[leg - 1]) / (places[leg] - places[leg - 1]);
            final double size = CARRIER * unit;
            pictures.draw(commands,
                          SlidePictures.Kind.CARRIER,
                          0,
                          camera.getLeft() + Maths.mix(xs[leg - 1], xs[leg], share) * camera.getScale(),
                          camera.getTop() + Maths.mix(ys[leg - 1], ys[leg], share) * camera.getScale() + HANG * size,
                          size,
                          size,
                          0,
                          Math.min(1, Math.min(time, duration - time) / FADE));
        }
    }
}
