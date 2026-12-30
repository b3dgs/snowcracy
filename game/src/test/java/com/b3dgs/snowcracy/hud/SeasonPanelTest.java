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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link SeasonPanel}.
 */
final class SeasonPanelTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 800;
    /** The size of the letters. */
    private static final int SIZE = 20;
    /** Longer than any day at the highest speed, in seconds. */
    private static final double DAY = 0.2;

    /** The game resources. */
    private final Resources resources = Game.createResources();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The textures. */
    private final RecordingBackend renderer = new RecordingBackend();

    /**
     * Create the test.
     */
    SeasonPanelTest()
    {
        super();
    }

    /**
     * Create the panel at the bottom left of the display.
     * 
     * @param language The language.
     * @return The panel.
     */
    private SeasonPanel createPanel(String language)
    {
        final SeasonPanel panel = new SeasonPanel(renderer.getTextureStore(),
                                                  Fonts.load(resources),
                                                  Strings.load(resources, language));
        panel.setDisplay(HEIGHT);
        panel.setPlace(new SeasonPanel.Place(0, false, HEIGHT, HEIGHT));
        return panel;
    }

    /**
     * Draw the panel.
     * 
     * @param panel The panel.
     * @return The texts drawn: the clocks and the shapes are of other heights.
     */
    private List<RecordedCommand> draw(SeasonPanel panel)
    {
        panel.show(season, map.getEditor().getResort(), SIZE);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 256);
        panel.draw(commands, new Shapes(renderer.getTextureStore()), new Hover());
        renderer.present(commands);
        final int small = (int) Math.ceil(1.95 * SIZE) - (int) (0.6 * SIZE);
        final int large = (int) Math.ceil(1.95 * 1.6 * SIZE) - (int) (0.6 * 1.6 * SIZE);
        return renderer.getLastFrame()
                       .stream()
                       .filter(command -> command.getSourceHeight() == small || command.getSourceHeight() == large)
                       .toList();
    }

    /**
     * Get the width of the panel.
     * 
     * @param panel The panel.
     * @return The width, in pixels.
     */
    private static int getWidth(SeasonPanel panel)
    {
        int width = 0;
        while (panel.contains(width, HEIGHT - 1.0))
        {
            width++;
        }
        return width;
    }

    /**
     * Test that no text of the report covers another one nor leaves the panel, whose size stays the same all the winter,
     * in each language.
     */
    @Test
    void testTexts()
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(DAY, false);
        }
        for (final String language : Strings.LANGUAGES)
        {
            final SeasonPanel panel = createPanel(language);
            draw(panel);
            final int width = getWidth(panel);
            for (int day = 0; day < 40; day++)
            {
                season.setSpeed(2);
                season.update(DAY, false);
                final List<RecordedCommand> texts = draw(panel);
                assertTrue(texts.size() >= 20, texts.size() + " texts");
                for (int i = 0; i < texts.size(); i++)
                {
                    final RecordedCommand text = texts.get(i);
                    assertTrue(text.getX() + text.getSourceWidth() <= width, language);
                    assertTrue(texts.stream().skip(i + 1L).noneMatch(other -> isOver(text, other)), language);
                }
                assertEquals(width, getWidth(panel), language);
            }
            panel.close();
        }
    }

    /**
     * Tell whether a text covers the letters of another one.
     * 
     * @param a The first text.
     * @param b The second text.
     * @return <code>true</code> if it does.
     */
    private static boolean isOver(RecordedCommand a, RecordedCommand b)
    {
        // The room for the accents over a text and for the tails under it may meet the one of the next line.
        final double tail = 0.35 * SIZE;
        return a.getX() < b.getX() + b.getSourceWidth() && b.getX() < a.getX() + a.getSourceWidth()
               && a.getY() + tail < b.getY() + b.getSourceHeight() - tail
               && b.getY() + tail < a.getY() + a.getSourceHeight() - tail;
    }
}
