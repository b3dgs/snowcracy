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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.Season;

/**
 * The buttons of the tools and of the zoom at the right of the frame, the panel under the title of the map, with the
 * levels when a run is placed or selected, and the day at the bottom. The pictures are made when something changes, and
 * only drawn at each frame.
 */
public final class Hud
{
    /** The color of the plates. */
    static final int PLATE = 0xFF122C5C;
    /** The color of the text of a button that does nothing now. */
    private static final int OFF = 0xFF7288B0;
    /** The color of the text. */
    private static final int TEXT = 0xFFFFFFFF;
    /** The color of the plate of a button to press again. */
    private static final int WARNING = 0xFFB4281E;
    /** The height of the frame for a letter. */
    private static final int LETTERS = 64;
    /** The smallest size of the letters, in pixels. */
    private static final int MIN_LETTER = 13;
    /** The side of a button of the zoom, in letters. */
    private static final double ZOOM = 2.2;
    /** The height of a small frame for a letter: it is then under the smallest one, so that the buttons leave room. */
    private static final int SMALL_LETTERS = 32;
    /** The space between two buttons, in letters. */
    private static final double SPACE = 0.35;

    /** The texts. */
    private final StringTable strings;
    /** The text of the panel. */
    private final PlanningText lines;
    /** The panel. */
    private final Label panel;
    /** The day. */
    private final SeasonPanel day;
    /** The lift drawn or selected. */
    private final LiftCard card;
    /** The buttons of the zoom. */
    private final ZoomBar zoomBar = new ZoomBar();
    /** The buttons of the tools. */
    private final List<Button> tools;
    /** The buttons of the levels. */
    private final ButtonRow levels;
    /** The buttons of the types of lifts. */
    private final ButtonRow types;
    /** The width of the frame, in pixels. */
    private int width;
    /** The size of the letters, in pixels. */
    private int size = MIN_LETTER;
    /** The first column of the buttons of the tools, in pixels. */
    private double toolsX;
    /** The line under the buttons of the tools, in pixels. */
    private double toolsY;
    /** The first column of the panel, in pixels. */
    private double panelX;
    /** The first line of the panel, in pixels. */
    private double panelY;
    /** Whether the map can be looked at closer. */
    private boolean closer = true;
    /** Whether the map can be looked at from farther. */
    private boolean farther;

    /**
     * Create the buttons and the panel.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    public Hud(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.strings = strings;
        lines = new PlanningText(strings);
        panel = new Label(textures, fonts);
        day = new SeasonPanel(textures, fonts, strings);
        card = new LiftCard(resources, textures, fonts, strings);
        tools = new ButtonRow(textures, fonts, Command.TOOLS).getButtons();
        levels = new ButtonRow(textures, fonts, Command.LEVELS);
        types = new ButtonRow(textures, fonts, Command.TYPES);
    }

    /**
     * Take the size of the frame, before {@link #show(Planning, Season, Start, Command)}.
     * 
     * @param frameWidth The width of the frame, in pixels.
     * @param frameHeight The height of the frame, in pixels.
     * @param x The first column of the panel, in pixels.
     * @param y The first line of the panel, in pixels.
     */
    public void setPlace(int frameWidth, int frameHeight, double x, double y)
    {
        width = frameWidth;
        size = Maths.clamp(MIN_LETTER, frameHeight / LETTERS, frameHeight / SMALL_LETTERS);
        panelX = x;
        panelY = y;
        day.setDisplay(frameHeight);
    }

    /**
     * Give the place of the day, before {@link #show(Planning, Season, Start, Command)}.
     * 
     * @param edge The column of its edge, in pixels.
     * @param right Whether this column is its right edge.
     * @param legend The first line of the legend of the map, in pixels.
     * @param map The line under the map, in pixels.
     */
    public void setDayPlace(double edge, boolean right, double legend, double map)
    {
        day.setPlace(new SeasonPanel.Place(edge, right, legend, map));
    }

    /**
     * Tell how the map can be looked at.
     * 
     * @param nearer Whether it can be looked at closer.
     * @param away Whether it can be looked at from farther.
     */
    public void setZoom(boolean nearer, boolean away)
    {
        closer = nearer;
        farther = away;
    }

    /**
     * Show what the player is doing, and the day.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param start How the area was started.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     */
    public void show(Planning planning, Season season, Start start, Command confirmed)
    {
        for (final Button button : tools)
        {
            final Command command = button.getCommand();
            final boolean asked = command == confirmed;
            final int ground = asked ? WARNING : PLATE;
            button.getLabel()
                  .show(List.of(strings.get(asked ? "tool.confirm" : getKey(command, start))),
                        size,
                        ground,
                        isOn(command, planning, season) ? TEXT : OFF);
            button.setLook(ground, command == getUsed(planning.getTool()));
        }
        place(tools);
        panel.show(lines.getLines(planning, season), size, PLATE, TEXT);
        showLevels(planning);
        showTypes(planning, season);
        card.show(planning, size);
        // The buttons of the zoom stay at its right.
        card.setPlace(panelX, types.getBottom(), width - (1 + ZOOM) * size - 2 * getSpace(), toolsY + getSpace());
        day.show(season, planning.getEditor().getResort(), size);
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    public Command find(double x, double y)
    {
        Command found = Button.find(tools, x, y);
        if (found == null)
        {
            found = day.find(x, y);
        }
        if (found == null)
        {
            found = levels.find(x, y);
        }
        if (found == null)
        {
            found = zoomBar.find(x, y);
        }
        return found == null ? types.find(x, y) : found;
    }

    /**
     * Follow the pointer: the card of the lift goes away from it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    public void move(double x, double y)
    {
        card.avoid(x, y);
    }

    /**
     * Tell whether a point is on the panel or on a button.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    public boolean contains(double x, double y)
    {
        final boolean inPanel = x >= panelX && x < panelX + panel.getWidth()
                                && y >= panelY && y < panelY + panel.getHeight();
        return inPanel || day.contains(x, y) || find(x, y) != null;
    }

    /**
     * Draw the buttons and the panel.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        draw(tools, commands, shapes);
        day.draw(commands, shapes);
        zoomBar.draw(commands, shapes, closer, farther);
        panel.draw(commands, (float) panelX, (float) panelY);
        levels.draw(commands, shapes);
        types.draw(commands, shapes);
        card.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    public void close()
    {
        panel.close();
        day.close();
        tools.forEach(button -> button.getLabel().close());
        levels.close();
        types.close();
        card.close();
    }

    /**
     * Show the levels when they can be given.
     * 
     * @param planning What the player is doing.
     */
    private void showLevels(Planning planning)
    {
        final Run selected = planning.getSelectedRun();
        final boolean drawn = planning.getTool() == Tool.RUN;
        levels.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final Grade grade = drawn ? planning.getWished() : selected.grade();
            for (final Button button : levels.getButtons())
            {
                final Command command = button.getCommand();
                final int ground = command.getGrade() == null ? PLATE : command.getGrade().getColor();
                button.getLabel().show(List.of(strings.get(command.getKey())), size, ground, TEXT);
                button.setLook(ground, command.getGrade() == grade);
            }
            placeRow(levels);
        }
    }

    /**
     * Show the types of lifts when they can be given.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showTypes(Planning planning, Season season)
    {
        final Lift selected = planning.getSelectedLift();
        final boolean drawn = planning.getTool() == Tool.LIFT;
        types.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final LiftType type = drawn ? planning.getWishedType() : selected.type();
            final int color = drawn || SeasonText.isRemovable(season, planning.getSelection()) ? TEXT : OFF;
            for (final Button button : types.getButtons())
            {
                if (button.getCommand() == Command.MIDDLE)
                {
                    showMiddle(button, planning, type, color);
                }
                else
                {
                    button.getLabel().show(List.of(strings.get(button.getCommand().getKey())), size, PLATE, color);
                    button.setLook(PLATE, button.getCommand().getLiftType() == type);
                }
            }
            placeRow(types);
        }
    }

    /**
     * Show the button that gives a lift a turn or a mid station.
     * 
     * @param button The button.
     * @param planning What the player is doing.
     * @param type The type of the lift, <code>null</code> for any.
     * @param color The color of its text when the type allows it.
     */
    private void showMiddle(Button button, Planning planning, LiftType type, int color)
    {
        final boolean usable = type == null || type.getFamily().hasMiddle();
        button.getLabel()
              .show(List.of(strings.get(PlanningText.getMiddleKey(planning))), size, PLATE, usable ? color : OFF);
        button.setLook(PLATE, planning.isBent() || planning.getTool() == Tool.MIDDLE);
    }

    /**
     * Place buttons under the panel, without going under those of the tools.
     * 
     * @param row The buttons.
     */
    private void placeRow(ButtonRow row)
    {
        row.place(panelX, panelY + panel.getHeight() + getSpace(), toolsX - size, getSpace());
    }

    /**
     * Place the buttons of the tools, all as wide as the widest one.
     * 
     * @param buttons The buttons.
     */
    private void place(List<Button> buttons)
    {
        final int widest = buttons.stream().mapToInt(button -> button.getLabel().getWidth()).max().orElse(0);
        double y = size;
        toolsX = (double) width - widest - size;
        for (final Button button : buttons)
        {
            button.setPlace(toolsX, y, widest);
            y += button.getLabel().getHeight() + getSpace();
        }
        toolsY = y;
        zoomBar.setPlace((double) width - size, y + getSpace(), ZOOM * size, getSpace());
    }

    /**
     * Get the space between two buttons.
     * 
     * @return The space, in pixels.
     */
    private double getSpace()
    {
        return Math.ceil(SPACE * size);
    }

    /**
     * Get the key of the text of a button.
     * 
     * @param command What it asks.
     * @param start How the area was started.
     * @return The key.
     */
    private static String getKey(Command command, Start start)
    {
        return command == Command.START && start == Start.DEVELOPED ? "tool.empty" : command.getKey();
    }

    /**
     * Get the button of a tool.
     * 
     * @param tool The tool.
     * @return Its command, <code>null</code> if it has none.
     */
    private static Command getUsed(Tool tool)
    {
        return switch (tool)
        {
            case LIFT -> Command.LIFT;
            case RUN -> Command.RUN;
            case SELECT, MIDDLE -> null;
        };
    }

    /**
     * Tell whether a button does something now.
     * 
     * @param command What it asks.
     * @param planning What the player is doing.
     * @param season The days.
     * @return <code>true</code> if it does.
     */
    private static boolean isOn(Command command, Planning planning, Season season)
    {
        return switch (command)
        {
            case REMOVE -> SeasonText.isRemovable(season, planning.getSelection());
            case UNDO -> planning.getEditor().isUndoable();
            default -> true;
        };
    }

    /**
     * Draw buttons.
     * 
     * @param buttons The buttons.
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    private static void draw(List<Button> buttons, CommandBuffer commands, Shapes shapes)
    {
        for (int i = 0; i < buttons.size(); i++)
        {
            buttons.get(i).draw(commands, shapes);
        }
    }
}
