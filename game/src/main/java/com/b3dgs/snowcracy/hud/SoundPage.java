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
import com.b3dgs.snowcracy.audio.Channel;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * The volumes of the music and of the sounds: the lines of the panel and the buttons under it, on the map and in the
 * town.
 */
final class SoundPage
{
    /** The percents of a step of a volume. */
    private static final int STEP = 100 / Volumes.MOST;

    /** The texts. */
    private final StringTable strings;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The volumes. */
    private final Volumes volumes;
    /** The buttons. */
    private final ButtonRow row;
    /** Whether the page is asked. */
    private boolean asked;
    /** Whether the buttons are shown. */
    private boolean present;
    /** The line under the buttons and their space, in pixels. */
    private double bottom;

    /**
     * Create the page, which is not asked.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param icons The icons of the buttons.
     * @param volumes The volumes.
     */
    SoundPage(TextureStore textures, Fonts fonts, StringTable strings, Icons icons, Volumes volumes)
    {
        super();
        this.strings = strings;
        this.icons = icons;
        this.volumes = volumes;
        row = new ButtonRow(textures, fonts, Command.VOLUMES);
    }

    /**
     * Ask for the page, or no longer.
     * 
     * @param wanted Whether it is asked.
     */
    void ask(boolean wanted)
    {
        asked = wanted;
    }

    /**
     * Tell whether the page is asked.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Get the lines of the panel.
     * 
     * @return The lines.
     */
    List<String> getLines()
    {
        return List.of(getLine("sound.music_level", Channel.MUSIC), getLine("sound.sounds_level", Channel.SOUNDS));
    }

    /**
     * Get the line of a volume.
     * 
     * @param key The key of its text.
     * @param channel The channel.
     * @return The line.
     */
    private String getLine(String key, Channel channel)
    {
        final int percent = volumes.isOn(channel) ? volumes.getLevel(channel) * STEP : 0;
        return strings.append(new StringBuilder(), key, Integer.toString(percent)).toString();
    }

    /**
     * Show the buttons, or hide them.
     * 
     * @param shown Whether they are shown.
     * @param size The size of the letters, in pixels.
     */
    void show(boolean shown, int size)
    {
        present = shown;
        row.setShown(shown);
        if (shown)
        {
            row.getButtons().forEach(button -> show(button, size));
        }
    }

    /**
     * Show a button.
     * 
     * @param button The button.
     * @param size The size of the letters, in pixels.
     */
    private void show(Button button, int size)
    {
        final Command command = button.getCommand();
        final boolean on = switch (command)
        {
            case MUSIC_LOWER -> volumes.canChange(Channel.MUSIC, -1);
            case MUSIC_HIGHER -> volumes.canChange(Channel.MUSIC, 1);
            case SOUNDS_LOWER -> volumes.canChange(Channel.SOUNDS, -1);
            case SOUNDS_HIGHER -> volumes.canChange(Channel.SOUNDS, 1);
            default -> true;
        };
        final String icon = switch (command)
        {
            case MUSIC -> Icons.getBox(volumes.isOn(Channel.MUSIC));
            case SOUNDS -> Icons.getBox(volumes.isOn(Channel.SOUNDS));
            default -> command.getKey();
        };
        button.setOn(on);
        button.getLabel()
              .show(icons.get(icon, on),
                    List.of(strings.get(command.getKey())),
                    size,
                    Hud.PLATE,
                    on ? Hud.TEXT : Hud.OFF);
        button.setLook(Hud.PLATE, false);
    }

    /**
     * Place the buttons.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    void place(double left, double top, double right, double space)
    {
        bottom = top;
        if (present)
        {
            row.place(left, top, right, space);
            bottom = row.getBottom();
        }
    }

    /**
     * Get the line under the buttons and their space, where they would start when they are hidden.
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
        return row.find(x, y);
    }

    /**
     * Tell whether a point is on a button or in the space beside it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isNear(double x, double y)
    {
        return row.isNear(x, y);
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return row.isOff(command);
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
        row.draw(commands, shapes, hover);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        row.close();
    }
}
