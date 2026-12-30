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
package com.b3dgs.snowcracy.hud;

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The icons of the buttons, each found from the key of the text of its button and read once.
 */
public final class Icons
{
    /** The folder of the pictures. */
    private static final String FOLDER = "images/buttons/";
    /** The end of their names. */
    private static final String EXTENSION = ".png";
    /** The opacity of the icon of a button that does nothing now. */
    private static final double FAINT = 0.45;

    /** The game resources. */
    private final Resources resources;
    /** The pictures read, by key of text. */
    private final Map<String, PixelBuffer> pictures = new HashMap<>();

    /**
     * Create the icons.
     * 
     * @param resources The game resources.
     */
    Icons(Resources resources)
    {
        super();
        this.resources = resources;
    }

    /**
     * Get the file of an icon: the key of the text with hyphens.
     * 
     * @param key The key of the text of the button.
     * @return The file.
     */
    static ResourceKey getFile(String key)
    {
        return new ResourceKey(FOLDER + key.replace('.', '-').replace('_', '-') + EXTENSION);
    }

    /**
     * Get the name of the icon of a box to tick.
     * 
     * @param ticked Whether it is ticked.
     * @return The name.
     */
    static String getBox(boolean ticked)
    {
        return ticked ? "rule.on" : "rule.off";
    }

    /**
     * Take pictures already read: the others are read when they are first shown.
     * 
     * @param read The pictures.
     */
    public void add(ButtonPictures read)
    {
        pictures.putAll(read.pictures());
    }

    /**
     * Get an icon.
     * 
     * @param key The key of the text of the button.
     * @param on Whether the button does something now.
     * @return The icon.
     */
    Icon get(String key, boolean on)
    {
        final PixelBuffer picture = pictures.computeIfAbsent(key, name -> CardPictures.read(resources, getFile(name)));
        return new Icon(key, picture, on ? 1 : FAINT);
    }
}
