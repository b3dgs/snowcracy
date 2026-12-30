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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.SetupPanel;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.MapSettings;
import org.junit.jupiter.api.Test;

/**
 * Test {@link SetupScreen} and its panel.
 */
final class SetupScreenTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 720;
    /** The size of the letters. */
    private static final int LETTER = 13;
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.02;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The settings. */
    private final NewGame game = new NewGame();
    /** The panel. */
    private final SetupPanel panel = create(Strings.REFERENCE);
    /** The screen. */
    private final SetupScreen screen = new SetupScreen(game, panel);
    /** What the player asks. */
    private final InputState input = new InputState(Controls.createBindings());

    /**
     * Create the test.
     */
    SetupScreenTest()
    {
        super();
        screen.setFrame(LETTER, WIDTH, HEIGHT);
        screen.open(AreaRequest.FIRST, 1);
    }

    /**
     * Create a panel.
     * 
     * @param language The language.
     * @return The panel.
     */
    private SetupPanel create(String language)
    {
        final StringTable strings = Strings.load(Game.createResources(), language);
        return new SetupPanel(Game.createResources(),
                              renderer.getTextureStore(),
                              Fonts.load(Game.createResources()),
                              strings,
                              game);
    }

    /**
     * Do a step.
     * 
     * @return Whether the game starts.
     */
    private boolean step()
    {
        input.advance();
        return screen.update(input, STEP);
    }

    /**
     * Find a place of the slider or of the buttons of a row.
     * 
     * @param row The row.
     * @param part The part: -1, 0 or 1.
     * @return The column and the line of its first pixel.
     */
    private double[] find(int row, int part)
    {
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                if (panel.findRow(x, y) == row && panel.isControl(row, x) && panel.getSteps(row, x) == part)
                {
                    return new double[]
                    {
                        x + 2.0, y + 2.0
                    };
                }
            }
        }
        throw new IllegalArgumentException("Row " + row);
    }

    /**
     * Click a button.
     * 
     * @param command The command.
     * @return Whether the game starts.
     */
    private boolean click(Command command)
    {
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                if (panel.find(x, y) == command)
                {
                    input.setPointer(0, x, y, true);
                    input.press(PointerButton.LEFT);
                    final boolean started = step();
                    input.release(PointerButton.LEFT);
                    step();
                    return started;
                }
            }
        }
        throw new IllegalArgumentException(command.name());
    }

    /**
     * Test that a slider follows the pointer until it is released, even beside its row.
     */
    @Test
    void testDrag()
    {
        final double[] place = find(1, 0);
        input.setPointer(0, place[0], place[1], true);
        input.press(PointerButton.LEFT);
        step();
        assertEquals(panel.getSetting(1).getLeast(), panel.getSetting(1).getValue());
        input.setPointer(0, WIDTH, 0, true);
        step();
        assertEquals(panel.getSetting(1).getMost(), panel.getSetting(1).getValue());
        input.release(PointerButton.LEFT);
        step();
        input.setPointer(0, 0, 0, true);
        step();
        assertEquals(panel.getSetting(1).getMost(), screen.getRequest().settings().maxHeight());
    }

    /**
     * Test that a button does a step at once, and more while it is held.
     */
    @Test
    void testHold()
    {
        final double[] place = find(0, 1);
        final long first = game.getMountain().seed();
        input.setPointer(0, place[0], place[1], true);
        input.press(PointerButton.LEFT);
        step();
        assertEquals(first + 1, game.getMountain().seed());
        step();
        assertEquals(first + 1, game.getMountain().seed());
        for (int i = 0; i < (SetupScreen.DELAY + 10 * SetupScreen.PERIOD) / STEP; i++)
        {
            step();
        }
        final long last = game.getMountain().seed();
        assertTrue(last > first + 5, () -> "Number " + last);
        input.release(PointerButton.LEFT);
        step();
        step();
        assertEquals(last, game.getMountain().seed());
    }

    /**
     * Test that the keys go from row to row, around the ends.
     */
    @Test
    void testKeys()
    {
        input.press(Key.UP);
        step();
        input.release(Key.UP);
        input.press(Key.LEFT);
        step();
        assertTrue(panel.getSetting(panel.getCount() - 1).isChanged());
        input.release(Key.LEFT);
        input.press(Key.ENTER);
        assertTrue(step());
        input.press(Key.ESCAPE);
        assertFalse(step());
        assertFalse(screen.isOpen());
    }

    /**
     * Test the buttons.
     */
    @Test
    void testButtons()
    {
        assertTrue(click(Command.SETUP_START));
        assertFalse(click(Command.SETUP_RANDOM));
        final MapSettings random = game.getMountain();
        assertNotEquals(MapSettings.of(random.seed()), random);
        assertFalse(click(Command.SETUP_RESET));
        assertEquals(MapSettings.of(random.seed()), game.getMountain());
        assertEquals(Start.EMPTY, screen.getRequest().start());
        assertEquals(Difficulty.USUAL, screen.getRequest().difficulty());
        assertTrue(screen.isOpen());
        assertFalse(click(Command.SETUP_CANCEL));
        assertFalse(screen.isOpen());
        screen.release();
    }

    /**
     * Count what is drawn once the pointer has been at a point for a while.
     * 
     * @param place The column and the line.
     * @return The number of commands of the frame.
     */
    private int count(double... place)
    {
        input.setPointer(0, place[0], place[1], true);
        for (int i = 0; i < 1 / STEP; i++)
        {
            step();
        }
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 4096);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            screen.draw(commands, shapes);
        }
        return commands.size();
    }

    /**
     * Test that the buttons at the bottom and those of each row are lit under the pointer, and the sliders are not.
     */
    @Test
    void testLight()
    {
        final int plain = count(0, 0);
        for (int row = 0; row < panel.getCount(); row++)
        {
            assertTrue(count(find(row, -1)) > plain);
            assertEquals(plain, count(find(row, 0)));
            assertTrue(count(find(row, 1)) > plain);
        }
        final Set<Command> lit = EnumSet.noneOf(Command.class);
        for (int y = 5; y < HEIGHT; y += 10)
        {
            for (int x = 5; x < WIDTH; x += 10)
            {
                final Command command = panel.find(x, y);
                if (command != null && !lit.contains(command) && count(x, y) > plain)
                {
                    lit.add(command);
                }
            }
        }
        assertEquals(EnumSet.of(Command.SETUP_START,
                                Command.SETUP_RANDOM,
                                Command.SETUP_RESET,
                                Command.SETUP_CANCEL),
                     lit);

        final double[] slider = find(0, 0);
        input.setPointer(0, slider[0], slider[1], true);
        input.press(PointerButton.LEFT);
        step();
        assertEquals(plain, count(find(0, 1)));
        screen.release();
    }

    /**
     * Test that all the rows and buttons are in the frame in each language, even in a small one.
     */
    @Test
    void testFits()
    {
        for (final String language : Strings.LANGUAGES)
        {
            final SetupPanel other = create(language);
            for (final int height : new int[]
            {
                360, HEIGHT
            })
            {
                final int width = height * WIDTH / HEIGHT;
                other.show(0, null, LETTER, width, height);
                boolean start = false;
                boolean cancel = false;
                boolean last = false;
                for (int y = 0; y < height; y += 2)
                {
                    for (int x = 0; x < width; x += 2)
                    {
                        start |= other.find(x, y) == Command.SETUP_START;
                        cancel |= other.find(x, y) == Command.SETUP_CANCEL;
                        last |= other.findRow(x, y) == other.getCount() - 1;
                    }
                }
                assertTrue(start && cancel && last, language);
                assertEquals(SetupPanel.NONE, other.findRow(0, height / 2.0), language);
                assertEquals(SetupPanel.NONE, other.findRow(width - 1.0, height / 2.0), language);
            }
            other.close();
        }
    }
}
