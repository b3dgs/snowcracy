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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.nordic.NordicDay;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.NordicDays;

/**
 * The cross-country skiers seen on the map: they glide along the open trails, all the same way, lap after lap.
 */
public final class Gliders
{
    /** The most skiers seen on all the trails. */
    static final int MOST = 60;
    /** The people for each skier seen. */
    private static final double PEOPLE = 5;
    /** How fast they glide, in meters for each second of the player at the first speed: about 30 times the real one. */
    private static final double PACE = 90;
    /** What the slowest lacks of this pace. */
    private static final double SLOWER = 0.35;
    /** The strides of a skier, in turns for each second of the player. */
    private static final double STRIDES = 1.1;
    /** The time to appear or to go away, in seconds. */
    private static final double FADE = 0.4;
    /** Spreads the skiers, as the golden ratio never lines them up. */
    private static final double SPREAD = 0.618_033_988_749_895;
    /** Spreads their paces. */
    private static final double OTHER_SPREAD = 0.414_213_562_373_095;

    /** The skiers. */
    private final List<Glider> skiers = new ArrayList<>();
    /** The time they glide for, in seconds of the player. */
    private double time;
    /** How much all of them are seen, from 0 to 1. */
    private double alpha;
    /** Whether the trails are closed until the morning. */
    private boolean night;

    /**
     * Create the skiers.
     */
    public Gliders()
    {
        super();
    }

    /**
     * Show the skiers of the day.
     * 
     * @param view The view of the area.
     * @param resort The resort.
     * @param days Its trails.
     */
    public void show(MapView view, Resort resort, NordicDays days)
    {
        skiers.clear();
        final NordicDay today = days.getToday();
        final double seen = Math.min(MOST, days.countSkiers() / PEOPLE);
        for (int i = 0; i < resort.trails().size(); i++)
        {
            final NordicTrail trail = resort.trails().get(i);
            if (today.getTrail(i).isOpen() && seen > 0)
            {
                final Track track = new Track(view, trail.path());
                final double share = trail.length() / (today.getKilometers() * 1000);
                final int count = Math.max(1, (int) Math.round(seen * share));
                for (int j = 0; j < count; j++)
                {
                    skiers.add(new Glider(track, j, skiers.size()));
                }
            }
        }
    }

    /**
     * Close the trails for the night, or open them again.
     * 
     * @param closed Whether they are closed.
     */
    public void setNight(boolean closed)
    {
        night = closed;
    }

    /**
     * Let the skiers glide.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param haste How many times faster than at the first speed, 0 when it is too fast to see them.
     * @param paused Whether the time is stopped.
     */
    public void update(double seconds, double haste, boolean paused)
    {
        final double step = seconds / FADE;
        final boolean gone = night || haste <= 0 && !paused;
        alpha = gone ? Math.max(0, alpha - step) : Math.min(1, alpha + step);
        if (!paused)
        {
            time += seconds * haste;
        }
    }

    /**
     * Get how much they are seen.
     * 
     * @return From 0 to 1.
     */
    double getAlpha()
    {
        return alpha;
    }

    /**
     * Get the count of skiers seen.
     * 
     * @return The count.
     */
    int count()
    {
        return skiers.size();
    }

    /**
     * Find where a skier is.
     * 
     * @param index The skier.
     * @param spot Where to write it.
     */
    void locate(int index, Spot spot)
    {
        final Glider skier = skiers.get(index);
        final double pace = PACE * (1 - SLOWER * getPart(skier.number, OTHER_SPREAD));
        final double laps = getPart(skier.rank, SPREAD) + time * pace / skier.track.getLength();
        skier.track.locate(laps - Math.floor(laps), spot);
    }

    /**
     * Tell which foot of a skier is in front.
     * 
     * @param index The skier.
     * @return <code>true</code> for the first half of a stride.
     */
    boolean isFirstHalf(int index)
    {
        final double strides = time * STRIDES + getPart(index, SPREAD);
        return strides - Math.floor(strides) < 1.0 / 2;
    }

    /**
     * Get a part that is never near the ones of the numbers around.
     * 
     * @param number The number.
     * @param spread What spreads them.
     * @return From 0 to 1.
     */
    private static double getPart(int number, double spread)
    {
        final double part = (number + 1) * spread;
        return part - Math.floor(part);
    }

    /**
     * A skier.
     * 
     * @param track The line of the trail.
     * @param rank The rank on this trail.
     * @param number The rank among all.
     */
    private record Glider(Track track, int rank, int number)
    {
        // Values only.
    }
}
