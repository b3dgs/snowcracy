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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.lionengine.platform.Platform;

/**
 * Tells when the surface of the display took another size, once it is steady: a turn of the phone or a window being
 * sized gives many sizes.
 */
final class SurfaceWatch
{
    /** How long a size stays before it is taken, in seconds. */
    static final double STEADY = 0.3;

    /** The surface. */
    private final Platform platform;
    /** The width taken, in pixels. */
    private int width;
    /** The height taken, in pixels. */
    private int height;
    /** The last width seen, in pixels. */
    private int lastWidth;
    /** The last height seen, in pixels. */
    private int lastHeight;
    /** How long the last size is there, in seconds. */
    private double time;

    /**
     * Create the watch of the current size.
     * 
     * @param platform The surface.
     */
    SurfaceWatch(Platform platform)
    {
        super();
        this.platform = platform;
        width = platform.getSurfaceWidth();
        height = platform.getSurfaceHeight();
        lastWidth = width;
        lastHeight = height;
    }

    /**
     * Look at the size.
     * 
     * @param stepSeconds The time since the last look, in seconds.
     * @return <code>true</code> once, when there is another size to take.
     */
    boolean update(double stepSeconds)
    {
        if (platform.getSurfaceWidth() == lastWidth && platform.getSurfaceHeight() == lastHeight)
        {
            time += stepSeconds;
        }
        else
        {
            lastWidth = platform.getSurfaceWidth();
            lastHeight = platform.getSurfaceHeight();
            time = 0;
        }
        final boolean changed = lastWidth != width || lastHeight != height;
        final boolean taken = changed && time >= STEADY && Math.min(lastWidth, lastHeight) > 0;
        if (taken)
        {
            width = lastWidth;
            height = lastHeight;
        }
        return taken;
    }
}
