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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * What tells the player about the map that is painted.
 * 
 * @param drawing Shown while a map is painted.
 * @param failed Shown when a map could not be painted.
 */
record Notices(Notice drawing, Notice failed)
{
    /** The smallest letter, in pixels. */
    private static final int MIN_LETTER = 14;
    /** The letters in the height of the display. */
    private static final int LETTERS = 40;

    /**
     * Create the notices for a display.
     * 
     * @param textures The textures.
     * @param fonts The letters.
     * @param strings The text in the language of the player.
     * @param height The height of the display.
     * @return The notices.
     */
    static Notices create(TextureStore textures, Fonts fonts, StringTable strings, int height)
    {
        final int size = Math.max(MIN_LETTER, height / LETTERS);
        return new Notices(create(textures, fonts, strings.get("map.drawing"), size),
                           create(textures, fonts, strings.get("map.failed"), size));
    }

    /**
     * Create a notice.
     * 
     * @param textures The textures.
     * @param fonts The letters.
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @return The notice.
     */
    private static Notice create(TextureStore textures, Fonts fonts, String text, int size)
    {
        return new Notice(textures, new Caption(fonts.bold(), text, size, MapScene.GROUND));
    }

    /**
     * Release the textures.
     */
    void close()
    {
        failed.close();
        drawing.close();
    }
}
