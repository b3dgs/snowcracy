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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The fonts of the map.
 * 
 * @param regular For the legend.
 * @param bold For the lifts and the titles.
 * @param italic For the runs and the summits, bold as well.
 */
public record Fonts(OutlineFont regular, OutlineFont bold, OutlineFont italic)
{
    /** The folder of the fonts. */
    private static final String FOLDER = "fonts/";

    /**
     * Load the fonts.
     * 
     * @param resources The files of the game.
     * @return The fonts.
     */
    public static Fonts load(Resources resources)
    {
        return new Fonts(load(resources, "inter-regular"),
                         load(resources, "inter-bold"),
                         load(resources, "inter-bold-italic"));
    }

    /**
     * Load a font.
     * 
     * @param resources The files of the game.
     * @param name The name of its file.
     * @return The font.
     */
    private static OutlineFont load(Resources resources, String name)
    {
        return new OutlineFont(resources, new ResourceKey(FOLDER + name + ".glyphs"));
    }
}
