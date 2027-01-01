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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * Test {@link Tooltip}.
 */
final class TooltipTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 800;
    /** The size of the letters. */
    private static final int SIZE = 13;
    /** The side of the button. */
    private static final int SIDE = 40;

    /** The textures. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The paper. */
    private final Tooltip tip = new Tooltip(renderer.getTextureStore(), Fonts.load(Game.createResources()));

    /**
     * Create the test.
     */
    TooltipTest()
    {
        super();
        tip.setFrame(WIDTH, HEIGHT, SIZE);
    }

    /**
     * Count what is drawn.
     * 
     * @return The count.
     */
    private int draw()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            tip.draw(commands, shapes);
        }
        return commands.size();
    }

    /**
     * Test that a button is explained once the pointer stays on it, the next one at once, and again after a while.
     */
    @Test
    void testDelay()
    {
        assertFalse(tip.update(Command.LIFT, 1));
        assertFalse(tip.update(Command.LIFT, Tooltip.DELAY / 2));
        assertTrue(tip.update(Command.LIFT, Tooltip.DELAY / 2));
        assertFalse(tip.update(Command.LIFT, 1), "Told once");
        tip.refresh();
        assertTrue(tip.update(Command.LIFT, 0), "Told again after a change");

        assertFalse(tip.update(null, Tooltip.KEPT / 2));
        assertTrue(tip.update(Command.RUN, 0));

        assertFalse(tip.update(null, Tooltip.KEPT));
        assertFalse(tip.update(Command.LIFT, 0));
        tip.close();
    }

    /**
     * Test that the paper is there while the pointer is on the button only, with a line more for a reason.
     */
    @Test
    void testShown()
    {
        final Tooltip.Finder finder = (x, y) -> x < SIDE && y < SIDE && x >= 0 && y >= 0 ? Command.UNDO : null;
        tip.update(Command.UNDO, 0);
        tip.update(Command.UNDO, 1);
        assertEquals(0, draw());
        tip.show("It undoes.", null, null, 5, 5, finder);
        assertTrue(tip.isShown());
        final int plain = draw();
        final double height = tip.getSpot().height();

        tip.show("It undoes.", "U", null, 5, 5, finder);
        final double higher = tip.getSpot().height();
        assertTrue(higher > height);
        tip.show("It undoes.", "U", "Nothing to undo.", 5, 5, finder);
        assertTrue(tip.getSpot().height() > higher);
        assertEquals(plain + 1, draw());

        tip.hide();
        assertEquals(0, draw());
        tip.show("It undoes.", null, null, 5, 5, finder);
        tip.update(null, 0);
        assertEquals(0, draw());
        tip.close();
    }

    /**
     * Test that the paper stays in the frame, and hides neither its button nor the others of a column.
     * 
     * @param left The column of the button.
     * @param top The line of the button.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "0, 0", "1240, 0", "0, 760", "1240, 760", "600, 400", "1240, 400"
    })
    void testPlace(int left, int top)
    {
        final Tooltip.Finder finder = (x, y) ->
        {
            final boolean column = x >= left && x < left + SIDE;
            return column ? Integer.valueOf((int) Math.floor((y - top) / SIDE)) : null;
        };
        final Object button = finder.find(left + 5.0, top + 5.0);
        tip.update(button, 0);
        assertTrue(tip.update(button, 1));
        tip.show("A text that is long enough to be cut in several lines under the button.",
                 "K",
                 null,
                 left + 5.0,
                 top + 5.0,
                 finder);
        final Spot spot = tip.getSpot();
        assertTrue(spot.x() >= 0 && spot.x() + spot.width() <= WIDTH);
        assertTrue(spot.y() >= 0 && spot.y() + spot.height() <= HEIGHT);
        assertTrue(spot.x() >= left + SIDE || spot.x() + spot.width() <= left, "Beside the column");
        tip.close();
    }

    /**
     * Test that the paper goes over the button when a panel is under it.
     */
    @Test
    void testPanel()
    {
        final double top = 400;
        final Tooltip.Finder finder = new Tooltip.Finder()
        {
            @Override
            public Object find(double x, double y)
            {
                return x >= 0 && x < SIDE && y >= top && y < top + SIDE ? Command.PAUSE : null;
            }

            @Override
            public boolean contains(double x, double y)
            {
                return y >= top + SIDE;
            }
        };
        tip.update(Command.PAUSE, 0);
        assertTrue(tip.update(Command.PAUSE, 1));
        tip.show("It stops the time.", null, null, 5, top + 5, finder);
        assertTrue(tip.getSpot().y() + tip.getSpot().height() <= top);
        tip.close();
    }
}
