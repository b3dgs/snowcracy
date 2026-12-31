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
package com.b3dgs.snowcracy.audio;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * How loud the player wants the music and the sounds. It is a choice for the device, not for a resort.
 */
public final class Volumes
{
    /** The highest volume. */
    public static final int MOST = 10;
    /** The end of the name in a file of whether something is heard. */
    private static final String ON = "_on";

    /** The volumes, by channel. */
    private final int[] levels = new int[Channel.values().length];
    /** Whether each channel is heard. */
    private final boolean[] heard = new boolean[levels.length];

    /**
     * Create the usual volumes.
     */
    public Volumes()
    {
        super();
        Arrays.fill(heard, true);
        for (final Channel channel : Channel.values())
        {
            levels[channel.ordinal()] = channel.getUsual();
        }
    }

    /**
     * Get the volume of a channel, heard or not.
     * 
     * @param channel The channel.
     * @return The volume, from 1 to {@link #MOST}.
     */
    public int getLevel(Channel channel)
    {
        return levels[channel.ordinal()];
    }

    /**
     * Tell whether a channel is heard.
     * 
     * @param channel The channel.
     * @return <code>true</code> if it is.
     */
    public boolean isOn(Channel channel)
    {
        return heard[channel.ordinal()];
    }

    /**
     * Tell whether a volume can change.
     * 
     * @param channel The channel.
     * @param steps The steps, under 0 for a lower volume.
     * @return <code>false</code> at the end.
     */
    public boolean canChange(Channel channel, int steps)
    {
        return limit(getLevel(channel) + steps) != getLevel(channel);
    }

    /**
     * Change a volume, and hear it.
     * 
     * @param channel The channel.
     * @param steps The steps, under 0 for a lower volume.
     */
    public void change(Channel channel, int steps)
    {
        levels[channel.ordinal()] = limit(getLevel(channel) + steps);
        heard[channel.ordinal()] = true;
    }

    /**
     * Hear a channel, or no longer.
     * 
     * @param channel The channel.
     */
    public void toggle(Channel channel)
    {
        heard[channel.ordinal()] = !isOn(channel);
    }

    /**
     * Get the gain of a channel. The ear hears the steps as equal.
     * 
     * @param channel The channel.
     * @return The gain, from 0 to 1.
     */
    double getGain(Channel channel)
    {
        final double share = (double) getLevel(channel) / MOST;
        return isOn(channel) ? share * share : 0;
    }

    /**
     * Write the volumes.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        for (final Channel channel : Channel.values())
        {
            file.put(channel.getMember(), getLevel(channel));
            file.put(channel.getMember() + ON, isOn(channel));
        }
    }

    /**
     * Read the volumes.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        for (final Channel channel : Channel.values())
        {
            levels[channel.ordinal()] = limit(file.getInt(channel.getMember(), channel.getUsual()));
            heard[channel.ordinal()] = file.getBoolean(channel.getMember() + ON, true);
        }
    }

    /**
     * Keep a volume between the ends.
     * 
     * @param level The volume.
     * @return The volume, from 1 to {@link #MOST}.
     */
    private static int limit(int level)
    {
        return Maths.clamp(level, 1, MOST);
    }
}
