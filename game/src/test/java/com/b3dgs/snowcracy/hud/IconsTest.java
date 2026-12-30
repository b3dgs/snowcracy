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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * Test {@link Icon}, {@link Icons} and how a {@link Label} shows them.
 */
final class IconsTest
{
    /** The game resources. */
    private final Resources resources = Game.createResources();
    /** The icons. */
    private final Icons icons = new Icons(resources);

    /**
     * Create the test.
     */
    IconsTest()
    {
        super();
    }

    /**
     * Create an icon of four pixels: white, white half clear, clear and blue.
     * 
     * @param strength Its opacity.
     * @return The icon.
     */
    private static Icon create(double strength)
    {
        final PixelBuffer picture = new PixelBuffer(2, 2);
        picture.setPixels(new int[]
        {
            0xFFFFFFFF, 0x80FFFFFF, 0x00FFFFFF, 0xFF0000FF
        });
        return new Icon("test", picture, strength);
    }

    /**
     * Test that each button with a text has its own icon, square, not empty and with a clear edge.
     */
    @Test
    void testPictures()
    {
        final Set<String> keys = new TreeSet<>(List.of("tool.empty", Icons.getBox(true), Icons.getBox(false)));
        for (final Command command : Command.values())
        {
            if (!command.getKey().isEmpty() && !command.isBox())
            {
                keys.add(command.getKey());
            }
        }
        final Set<Integer> pictures = new HashSet<>();
        for (final String key : keys)
        {
            final PixelBuffer picture = icons.get(key, true).picture();
            assertEquals(picture.getWidth(), picture.getHeight(), key);
            assertTrue(Arrays.stream(picture.copyPixels()).anyMatch(color -> color >>> 24 == 0xFF), key);
            assertEquals(0, picture.getPixel(0, 0) >>> 24, key);
            pictures.add(Integer.valueOf(Arrays.hashCode(picture.copyPixels())));
        }
        assertEquals(keys.size(), pictures.size());
    }

    /**
     * Test that a picture is read once, and is fainter for a button that does nothing.
     */
    @Test
    void testGet()
    {
        final Icon icon = icons.get("tool.lift", true);
        assertEquals("images/buttons/tool-lift.png", Icons.getFile("tool.lift").path());
        assertEquals(icon, icons.get("tool.lift", true));
        assertSame(icon.picture(), icons.get("tool.lift", false).picture());
        assertNotEquals(icon, icons.get("tool.lift", false));
        assertTrue(icons.get("tool.lift", false).strength() < icon.strength());
    }

    /**
     * Test that an icon covers what is under it with its opacity, and nothing around it.
     */
    @Test
    void testDraw()
    {
        final int[] pixels = new int[9];
        Arrays.fill(pixels, 0xFF000000);
        create(1).draw(pixels, 3, 1, 1, 2);
        assertArrayEquals(new int[]
        {
            0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF808080, 0xFF000000, 0xFF000000, 0xFF0000FF
        }, pixels);
    }

    /**
     * Test that a smaller icon has the mean of its colors, without those of its clear pixels.
     */
    @Test
    void testDrawSmaller()
    {
        final int[] pixels =
        {
            0xFF000000
        };
        create(1).draw(pixels, 1, 0, 0, 1);
        assertEquals(0xFF6060A0, pixels[0]);

        pixels[0] = 0xFF000000;
        create(0.5).draw(pixels, 1, 0, 0, 1);
        assertEquals(0xFF303050, pixels[0]);
    }

    /**
     * Test that an icon makes the label wider and not higher.
     */
    @Test
    void testLabel()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final Label label = new Label(renderer.getTextureStore(), Fonts.load(resources));
        label.show(List.of("Lift"), 20, Hud.PLATE, Hud.TEXT);
        final int width = label.getWidth();
        final int height = label.getHeight();
        label.show(create(1), List.of("Lift"), 20, Hud.PLATE, Hud.TEXT);
        assertEquals(width + 40, label.getWidth());
        assertEquals(height, label.getHeight());
        label.close();
    }
}
