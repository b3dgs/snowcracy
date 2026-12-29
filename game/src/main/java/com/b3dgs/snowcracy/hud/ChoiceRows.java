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
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.Season;

/**
 * The buttons under the panel, for what is drawn or selected: the levels of a run, the types of a lift, the models and
 * the modes of snow cannons.
 */
final class ChoiceRows
{
    /** The texts. */
    private final StringTable strings;
    /** The buttons of the levels. */
    private final ButtonRow levels;
    /** The buttons of the types of lifts. */
    private final ButtonRow types;
    /** The buttons of the snow cannons. */
    private final ButtonRow cannons;
    /** All of them. */
    private final List<ButtonRow> rows;
    /** Their place. */
    private Place place;
    /** The size of the letters, in pixels. */
    private int size;
    /** The line under the buttons shown, in pixels. */
    private double bottom;

    /**
     * Create the buttons.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    ChoiceRows(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.strings = strings;
        levels = new ButtonRow(textures, fonts, Command.LEVELS);
        types = new ButtonRow(textures, fonts, Command.TYPES);
        cannons = new ButtonRow(textures, fonts, Command.SNOW);
        rows = List.of(levels, types, cannons);
    }

    /**
     * Give the place of the buttons, before {@link #show(Planning, Season, int)}.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    void setPlace(double left, double top, double right, double space)
    {
        place = new Place(left, top, right, space);
        bottom = top;
    }

    /**
     * Show the buttons of what is drawn or selected.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param letters The size of the letters, in pixels.
     */
    void show(Planning planning, Season season, int letters)
    {
        size = letters;
        showLevels(planning);
        showTypes(planning, season);
        showCannons(planning, season);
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
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        Command found = null;
        for (final ButtonRow row : rows)
        {
            found = found == null ? row.find(x, y) : found;
        }
        return found;
    }

    /**
     * Draw the buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        levels.draw(commands, shapes);
        types.draw(commands, shapes);
        cannons.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        rows.forEach(ButtonRow::close);
    }

    /**
     * Show the models and the modes of snow cannons when they can be given.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showCannons(Planning planning, Season season)
    {
        final CannonLine selected = planning.getSelectedCannons();
        final boolean drawn = planning.getTool() == Tool.CANNONS;
        cannons.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final boolean replaceable = drawn || SeasonText.isRemovable(season, planning.getSelection());
            if (drawn)
            {
                showCannons(planning.getWishedCannon(), planning.getWishedMode(), replaceable);
            }
            else
            {
                showCannons(selected.type(), selected.mode(), replaceable);
            }
            placeRow(cannons);
        }
    }

    /**
     * Show the models and the modes of snow cannons.
     * 
     * @param type The model used.
     * @param mode The mode used.
     * @param replaceable Whether another model can be given.
     */
    private void showCannons(CannonType type, CannonMode mode, boolean replaceable)
    {
        for (final Button button : cannons.getButtons())
        {
            final Command command = button.getCommand();
            final boolean model = command.getCannonType() != null;
            final int color = model && !replaceable ? Hud.OFF : Hud.TEXT;
            button.getLabel().show(List.of(strings.get(command.getKey())), size, Hud.PLATE, color);
            button.setLook(Hud.PLATE, model ? command.getCannonType() == type : command.getCannonMode() == mode);
        }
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
                final int ground = command.getGrade() == null ? Hud.PLATE : command.getGrade().getColor();
                button.getLabel().show(List.of(strings.get(command.getKey())), size, ground, Hud.TEXT);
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
            final int color = drawn || SeasonText.isRemovable(season, planning.getSelection()) ? Hud.TEXT : Hud.OFF;
            for (final Button button : types.getButtons())
            {
                if (button.getCommand() == Command.MIDDLE)
                {
                    showMiddle(button, planning, type, color);
                }
                else
                {
                    button.getLabel().show(List.of(strings.get(button.getCommand().getKey())), size, Hud.PLATE, color);
                    button.setLook(Hud.PLATE, button.getCommand().getLiftType() == type);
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
        final String text = strings.get(PlanningText.getMiddleKey(planning));
        button.getLabel().show(List.of(text), size, Hud.PLATE, usable ? color : Hud.OFF);
        button.setLook(Hud.PLATE, planning.isBent() || planning.getTool() == Tool.MIDDLE);
    }

    /**
     * Place buttons under the panel.
     * 
     * @param row The buttons.
     */
    private void placeRow(ButtonRow row)
    {
        row.place(place.left, place.top, place.right, place.space);
        bottom = row.getBottom();
    }

    /**
     * Where the buttons go.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    private record Place(double left, double top, double right, double space)
    {
        // Values only.
    }
}
