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

import java.util.Locale;

/**
 * What has its own volume.
 */
public enum Channel
{
    /** The music. */
    MUSIC(7),
    /** The mountain, the town and the buttons. */
    SOUNDS(8);

    /** The volume before the player changes it. */
    private final int usual;

    /**
     * Create the channel.
     * 
     * @param usual The volume before the player changes it, from 0 to {@link Volumes#MOST}.
     */
    Channel(int usual)
    {
        this.usual = usual;
    }

    /**
     * Get the volume before the player changes it.
     * 
     * @return The volume, from 0 to {@link Volumes#MOST}.
     */
    int getUsual()
    {
        return usual;
    }

    /**
     * Get its name in a file.
     * 
     * @return The name.
     */
    String getMember()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }
}
