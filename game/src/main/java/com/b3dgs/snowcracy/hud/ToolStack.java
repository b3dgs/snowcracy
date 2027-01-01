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

import java.util.List;
import java.util.function.Predicate;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.season.Season;

/**
 * The buttons of the tools, one under the other at the right of the frame, with the button that hides them beside the
 * first one. This button is alone in their place once they are hidden.
 */
final class ToolStack
{
    /** The key of the button that goes back to the map. */
    private static final String BACK = "tool.mountain";

    /** The buttons. */
    private final List<Button> buttons;
    /** The button that goes back to the map, <code>null</code> for none. */
    private final Command home;
    /** Hides the buttons. */
    private final Fold fold = new Fold(Command.FOLD_MENU);
    /** The first column, in pixels. */
    private double left;
    /** The line under them, in pixels. */
    private double bottom;

    /**
     * Create the buttons.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param commands What they ask.
     * @param home The button that goes back to the map, <code>null</code> for none.
     */
    ToolStack(TextureStore textures, Fonts fonts, List<Command> commands, Command home)
    {
        super();
        buttons = ButtonRow.createButtons(textures, fonts, commands);
        this.home = home;
    }

    /**
     * Show the buttons.
     * 
     * @param icons The icons.
     * @param strings The texts.
     * @param size The size of the letters, in pixels.
     * @param look What they are.
     */
    void show(Icons icons, StringTable strings, int size, Look look)
    {
        for (final Button button : buttons)
        {
            final Command command = button.getCommand();
            final boolean asked = command == look.confirmed;
            final int ground = asked ? Hud.WARNING : Hud.PLATE;
            final boolean on = look.active.test(command);
            final String key = command == home ? BACK : command.getKey();
            button.getLabel()
                  .show(icons.get(key, on),
                        List.of(strings.get(asked ? getQuestion(command) : key)),
                        size,
                        ground,
                        on ? Hud.TEXT : Hud.OFF);
            button.setOn(on);
            button.setLook(ground, look.held.test(command));
        }
    }

    /**
     * Place the buttons, all as wide as the widest one.
     * 
     * @param width The width of the frame, in pixels.
     * @param height The height of the frame, in pixels.
     * @param size The size of the letters, in pixels.
     * @param folded Whether the player hides them.
     */
    void place(int width, int height, int size, boolean folded)
    {
        final double space = Hud.getSpace(size);
        final double side = Fold.getSide(size);
        final double top = Button.getTop(buttons, size, height);
        final double gap = Button.getGap(buttons, top, space, height);
        left = Button.stack(buttons, width, size, top, gap);
        bottom = Button.getBottom(buttons, top, gap);
        buttons.forEach(button -> button.setPresent(!folded));
        fold.setFolded(folded);
        if (folded)
        {
            left = (double) width - size - side;
            bottom = size + side + space;
            fold.setPlace(left, size, side);
        }
        else
        {
            fold.setPlace(left - space - side, top, side);
        }
    }

    /**
     * Get the first column of the buttons, or of the one that shows them.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return left;
    }

    /**
     * Get the first column of all, with the button that hides the others.
     * 
     * @return The column, in pixels.
     */
    double getEdge()
    {
        return fold.getSpot().x();
    }

    /**
     * Get the line under the button that hides the others.
     * 
     * @return The line, in pixels.
     */
    double getFoldBottom()
    {
        final Spot spot = fold.getSpot();
        return spot.y() + spot.height();
    }

    /**
     * Get the line under the buttons and their space.
     * 
     * @return The line, in pixels.
     */
    double getBottom()
    {
        return bottom;
    }

    /**
     * Get the place of a button, or of the one that shows them once they are hidden.
     * 
     * @param command What the button asks.
     * @return The place, <code>null</code> if there is no such button.
     */
    Spot getSpot(Command command)
    {
        for (final Button button : buttons)
        {
            if (button.getCommand() == command)
            {
                return fold.isFolded() ? fold.getSpot() : button.getSpot();
            }
        }
        return null;
    }

    /**
     * Find the button of a tool at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        return Button.find(buttons, x, y);
    }

    /**
     * Find the button that hides the others at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if it is elsewhere.
     */
    Command findFold(double x, double y)
    {
        return fold.find(x, y);
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return Button.isOff(buttons, command);
    }

    /**
     * Draw the buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        fold.draw(commands, shapes, hover);
        for (int i = 0; i < buttons.size(); i++)
        {
            if (buttons.get(i).isPresent())
            {
                buttons.get(i).draw(commands, shapes, hover);
            }
        }
    }

    /**
     * Get the key of the text of a button to press again.
     * 
     * @param command What it asks.
     * @return The key.
     */
    private static String getQuestion(Command command)
    {
        return command == Command.EXIT ? "tool.exit_confirm" : "tool.confirm";
    }

    /**
     * Tell whether a button does something now.
     * 
     * @param command What it asks.
     * @param planning What the player is doing.
     * @param season The days.
     * @return <code>true</code> if it does.
     */
    static boolean isOn(Command command, Planning planning, Season season)
    {
        return switch (command)
        {
            case REMOVE -> SeasonText.isRemovable(season, planning.getSelection());
            case UNDO -> planning.getEditor().isUndoable();
            default -> true;
        };
    }

    /**
     * Release the textures.
     */
    void close()
    {
        buttons.forEach(button -> button.getLabel().close());
    }

    /**
     * What the buttons are.
     * 
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param active Tells whether a button does something now.
     * @param held Tells whether a button is the one in use.
     */
    record Look(Command confirmed, Predicate<Command> active, Predicate<Command> held)
    {
        // Values only.
    }
}
