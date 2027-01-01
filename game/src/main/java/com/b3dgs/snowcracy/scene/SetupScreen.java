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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Timer;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.difficulty.Preset;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.SetupPanel;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.terrain.Area;

/**
 * Lets the player prepare a new game, over the map and with the time stopped: with the pointer, or with the keys and a
 * gamepad.
 */
final class SetupScreen
{
    /** How long a direction or a button is held before it repeats, in seconds. */
    static final double DELAY = 0.4;
    /** The time between two repeats, in seconds. */
    static final double PERIOD = 0.06;

    /** The settings. */
    private final NewGame game;
    /** Shows them. */
    private final SetupPanel panel;
    /** Paints the pictures of the mountains that miss. */
    private final Runnable pictures;
    /** Waits for the next repeat. */
    private final Timer repeat = new Timer();
    /** Draws the mountains, <code>null</code> before the first opening. */
    private RandomSource random;
    /** Whether it is open. */
    private boolean open;
    /** The row the keys change. */
    private int focus;
    /** The row whose slider follows the pointer, {@link SetupPanel#NONE} for none. */
    private int dragged = SetupPanel.NONE;
    /** What is repeated while it is held, <code>null</code> for nothing. */
    private Action held;
    /** The steps repeated on the setting, 0 to go to another row instead. */
    private int steps;
    /** The rows repeated. */
    private int lines;
    /** The column of the pointer in the last step, in pixels. */
    private double pointerX;
    /** The line of the pointer in the last step, in pixels. */
    private double pointerY;
    /** The command to ask again, <code>null</code> for none. */
    private Command confirmed;
    /** The size of the letters, in pixels. */
    private int letter;
    /** The width of the frame, in pixels. */
    private int width;
    /** The height of the frame, in pixels. */
    private int height;

    /**
     * Create the screen, closed.
     * 
     * @param game The settings.
     * @param panel Shows them.
     * @param pictures Paints the pictures of the mountains that miss, asked in each step.
     */
    SetupScreen(NewGame game, SetupPanel panel, Runnable pictures)
    {
        super();
        this.game = game;
        this.panel = panel;
        this.pictures = pictures;
    }

    /**
     * Give the size of the frame.
     * 
     * @param size The size of the letters, in pixels.
     * @param frameWidth The width of the frame, in pixels.
     * @param frameHeight The height of the frame, in pixels.
     */
    void setFrame(int size, int frameWidth, int frameHeight)
    {
        letter = size;
        width = frameWidth;
        height = frameHeight;
        show();
    }

    /**
     * Open the settings, with those of a game on the next mountain.
     * 
     * @param last The game.
     * @param seed What the random mountains are drawn from.
     */
    void open(AreaRequest last, long seed)
    {
        game.copy(last.settings(), last.start(), last.difficulty());
        random = new RandomSource(seed);
        open = true;
        focus = SetupPanel.PRESETS;
        panel.showFirst();
        panel.setHint(null, null);
        dragged = SetupPanel.NONE;
        held = null;
        confirmed = null;
        show();
    }

    /**
     * Go back to the map.
     */
    void close()
    {
        open = false;
    }

    /**
     * Release the textures.
     */
    void release()
    {
        panel.close();
    }

    /**
     * Tell whether it is open.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isOpen()
    {
        return open;
    }

    /**
     * Show which command has to be asked again.
     * 
     * @param command The command, <code>null</code> for none.
     */
    void confirm(Command command)
    {
        confirmed = command;
        show();
    }

    /**
     * Get the game that is prepared.
     * 
     * @return The area to prepare.
     */
    AreaRequest getRequest()
    {
        return new AreaRequest(game.getMountain(), game.getStart(), game.getDifficulty(), null);
    }

    /**
     * Follow the player.
     * 
     * @param input What the player asks.
     * @param seconds The duration of the step, in seconds.
     * @return <code>true</code> if the player starts the game.
     */
    boolean update(InputState input, double seconds)
    {
        pictures.run();
        if (input.wasPressed(Controls.CANCEL))
        {
            close();
            return false;
        }
        final boolean started = point(input) || input.wasPressed(Controls.CONFIRM);
        if (input.wasPressed(Controls.getAction(Command.NEW)))
        {
            execute(panel.isComplete() ? Command.SETUP_FEWER : Command.SETUP_MORE);
        }
        follow(input, Controls.LEFT, -1, 0);
        follow(input, Controls.RIGHT, 1, 0);
        follow(input, Controls.UP, 0, -1);
        follow(input, Controls.DOWN, 0, 1);
        if (held != null)
        {
            repeat(input, seconds);
        }
        if (input.isPointerInside(0) && dragged == SetupPanel.NONE)
        {
            panel.light(input.getPointerX(0), input.getPointerY(0), seconds);
        }
        else
        {
            panel.unlight();
        }
        return started;
    }

    /**
     * Follow the player, and ask again before a game where something was done is lost.
     * 
     * @param input What the player asks.
     * @param seconds The duration of the step, in seconds.
     * @param confirmation The command to ask again.
     * @param elapsed The time since the start.
     * @param estate The game that would be lost.
     * @return <code>true</code> if the prepared game must be loaded: the screen is closed.
     */
    boolean prepare(InputState input, double seconds, Confirmation confirmation, Elapsed elapsed, Estate estate)
    {
        if (confirmation.isOver(elapsed.getTime()))
        {
            confirmation.clear();
            confirm(null);
        }
        boolean started = update(input, seconds);
        final boolean kept = started && estate.isPlayed() && !estate.getSeason().getBudget().isLost();
        if (kept && confirmation.getCommand() != Command.SETUP_START)
        {
            confirmation.ask(Command.SETUP_START, elapsed.getTime());
            confirm(Command.SETUP_START);
            started = false;
        }
        else if (started)
        {
            close();
        }
        if (!open)
        {
            confirmation.clear();
        }
        return started;
    }

    /**
     * Draw the settings.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        panel.draw(commands, shapes);
    }

    /**
     * Follow the pointer.
     * 
     * @param input What the player asks.
     * @return <code>true</code> if the player starts the game.
     */
    private boolean point(InputState input)
    {
        final double x = input.getPointerX(0);
        final double y = input.getPointerY(0);
        if (input.wasPressed(Controls.CLICK))
        {
            return press(x, y);
        }
        if (dragged != SetupPanel.NONE)
        {
            drag(x);
            if (!input.isDown(Controls.CLICK))
            {
                dragged = SetupPanel.NONE;
            }
        }
        else if (held == null && hasMoved(x, y))
        {
            hint(panel.find(x, y), panel.findArea(x, y));
            focus(panel.findRow(x, y));
        }
        return false;
    }

    /**
     * Press the settings, or beside them to go back to the map: nothing starts then.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return <code>true</code> if the player starts the game.
     */
    private boolean press(double x, double y)
    {
        if (!panel.contains(x, y))
        {
            close();
            return false;
        }
        final Area area = panel.findArea(x, y);
        if (area != null)
        {
            choose(area);
        }
        return press(panel.findRow(x, y), panel.find(x, y), x);
    }

    /**
     * Tell whether the pointer has another place than the last time it was asked.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return <code>true</code> if it moved.
     */
    private boolean hasMoved(double x, double y)
    {
        final boolean moved = Double.compare(x, pointerX) != 0 || Double.compare(y, pointerY) != 0;
        pointerX = x;
        pointerY = y;
        return moved;
    }

    /**
     * Press a row or a button.
     * 
     * @param row The row, {@link SetupPanel#NONE} for none.
     * @param command The command of the button, <code>null</code> for none.
     * @param x The column, in pixels.
     * @return <code>true</code> if the player starts the game.
     */
    private boolean press(int row, Command command, double x)
    {
        focus(row);
        if (row != SetupPanel.NONE && panel.isControl(row, x))
        {
            final int asked = panel.getSteps(row, x);
            if (asked == 0)
            {
                dragged = row;
                drag(x);
            }
            else
            {
                hold(Controls.CLICK, asked, 0);
            }
        }
        else if (command != null && command != Command.SETUP_START)
        {
            execute(command);
        }
        return command == Command.SETUP_START;
    }

    /**
     * Do the command of a button that does not start the game.
     * 
     * @param command The command.
     */
    private void execute(Command command)
    {
        if (command == Command.SETUP_MORE || command == Command.SETUP_FEWER)
        {
            focus = SetupPanel.PRESETS;
        }
        switch (command)
        {
            case SETUP_CANCEL -> close();
            case SETUP_RANDOM -> game.drawMountain(random);
            case SETUP_MORE -> panel.showAll();
            case SETUP_FEWER -> panel.showFirst();
            case SETUP_RESET -> game.reset();
            default -> choose(command.getPreset());
        }
        show();
    }

    /**
     * Take a preset.
     * 
     * @param preset The preset.
     */
    private void choose(Preset preset)
    {
        focus = SetupPanel.PRESETS;
        game.choose(preset);
    }

    /**
     * Take a mountain.
     * 
     * @param area The mountain.
     */
    private void choose(Area area)
    {
        focus = SetupPanel.AREAS;
        game.choose(area);
        show();
    }

    /**
     * Explain the preset or the mountain under the pointer.
     * 
     * @param command The command under the pointer, <code>null</code> for none.
     * @param area The mountain under the pointer, <code>null</code> for none.
     */
    private void hint(Command command, Area area)
    {
        final Preset preset = command == null ? null : command.getPreset();
        panel.setHint(preset, area);
        if (area != null)
        {
            focus = SetupPanel.AREAS;
        }
        else if (preset != null)
        {
            focus = SetupPanel.PRESETS;
        }
        show();
    }

    /**
     * Move the slider that follows the pointer.
     * 
     * @param x The column of the pointer, in pixels.
     */
    private void drag(double x)
    {
        panel.getSetting(dragged).setShare(panel.getShare(dragged, x));
        show();
    }

    /**
     * Start to hold a direction if it was pressed.
     * 
     * @param input What the player asks.
     * @param action The action.
     * @param change The steps on the setting.
     * @param move The rows.
     */
    private void follow(InputState input, Action action, int change, int move)
    {
        if (input.wasPressed(action))
        {
            hold(action, change, move);
        }
    }

    /**
     * Do something, and again while it is held.
     * 
     * @param action What is held.
     * @param change The steps on the setting.
     * @param move The rows.
     */
    private void hold(Action action, int change, int move)
    {
        held = action;
        steps = change;
        lines = move;
        repeat.start(DELAY);
        step();
    }

    /**
     * Repeat what is held.
     * 
     * @param input What the player asks.
     * @param seconds The duration of the step, in seconds.
     */
    private void repeat(InputState input, double seconds)
    {
        if (!input.isDown(held))
        {
            held = null;
        }
        else if (repeat.update(seconds) > 0)
        {
            repeat.start(PERIOD);
            step();
        }
    }

    /**
     * Change the setting, or go to another row.
     */
    private void step()
    {
        panel.setHint(null, null);
        switch (focus)
        {
            case SetupPanel.PRESETS -> game.movePreset(steps);
            case SetupPanel.AREAS -> game.moveArea(steps);
            default -> panel.getSetting(focus).move(steps);
        }
        // The presets, then the mountains, come before the first slider.
        final int heads = panel.getHeads();
        final int line = focus < 0 ? SetupPanel.PRESETS - focus : focus + heads;
        final int next = Math.floorMod(line + lines, panel.getCount() + heads);
        focus = next < heads ? SetupPanel.PRESETS - next : next - heads;
        show();
    }

    /**
     * Go to a row.
     * 
     * @param row The row, {@link SetupPanel#NONE} to stay.
     */
    private void focus(int row)
    {
        if (row != SetupPanel.NONE && row != focus)
        {
            focus = row;
            show();
        }
    }

    /**
     * Make the pictures of what changed.
     */
    private void show()
    {
        if (open && width > 0)
        {
            panel.show(focus, confirmed, letter, width, height);
        }
    }
}
