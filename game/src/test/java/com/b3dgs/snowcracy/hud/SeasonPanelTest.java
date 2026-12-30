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

import static org.junit.jupiter.api.Assertions.assertTrue;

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
    /** The height of a text of one line, in letters. */
    private static final double PLATE = 2.5;
    /** The first line of its tallest letters, those with an accent, in letters. */
    private static final double TOP = 0.6;

    /**
     * Create the test.
     */
    SeasonPanelTest()
    {
        super();
    }

    /**
     * Test that the texts of the day, drawn after the money, do not cover its letters.
     */
    @Test
    void testMoney()
    {
        final Resources resources = Game.createResources();
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Season season = TestArea.createSeason(map, false);
        final RecordingBackend renderer = new RecordingBackend();
        final SeasonPanel panel = new SeasonPanel(renderer.getTextureStore(),
                                                  Fonts.load(resources),
                                                  Strings.load(resources, Strings.REFERENCE));
        panel.setDisplay(HEIGHT);
        panel.setPlace(new SeasonPanel.Place(0, false, HEIGHT, HEIGHT));
        panel.show(season, map.getEditor().getResort(), SIZE);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        panel.draw(commands, new Shapes(renderer.getTextureStore()), new Hover());
        renderer.present(commands);

        double top = Double.NaN;
        double bottom = Double.NaN;
        for (final RecordedCommand command : renderer.getLastFrame())
        {
            if (command.getSourceHeight() == (int) (PLATE * SIZE))
            {
                top = command.getY() + TOP * SIZE;
            }
            else if (command.getX() == 0 && command.getSourceHeight() > PLATE * SIZE)
            {
                bottom = command.getY() + command.getSourceHeight();
            }
        }
        assertTrue(bottom <= top, bottom + " over " + top);
        panel.close();
    }
}
