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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.Setting;

/**
 * A setting of a new game: its name, a button that goes down, a slider, a button that goes up and its value.
 */
final class SetupRow
{
    /** The part pressed: the slider. */
    static final int SLIDER = 0;
    /** The part pressed: the button that goes down. */
    static final int LESS = -1;
    /** The part pressed: the button that goes up. */
    static final int MORE = 1;
    /** The side of a button, in letters. */
    static final double SIDE = 1.5;
    /** The length of the slider, in letters. */
    static final double TRACK = 7;
    /** The space between a button and the slider, in letters. */
    static final double GAP = 0.6;
    /** The width of the buttons and the slider, in letters. */
    static final double CONTROL = 2 * SIDE + 2 * GAP + TRACK;
    /** The color of the slider and of the buttons. */
    static final int TRACK_COLOR = 0xFF2C4A85;
    /** The thickness of the slider, in letters. */
    private static final double THICKNESS = 0.3;
    /** The width of its knob, in letters. */
    private static final double KNOB = 0.5;
    /** The height of its knob, in letters. */
    private static final double KNOB_HEIGHT = 1.3;
    /** The width of the mark of the usual value, in letters. */
    private static final double MARK = 0.16;
    /** The height of the mark, in letters. */
    private static final double MARK_HEIGHT = 0.8;
    /** The length of a sign, in letters. */
    private static final double SIGN = 0.8;
    /** The thickness of a sign, in letters. */
    private static final double SIGN_WIDTH = 0.18;

    /** The setting. */
    private final Setting setting;
    /** Its name. */
    private final Label name;
    /** Its value. */
    private final Label value;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The first column of the button that goes down, in pixels. */
    private double start;
    /** The size of the letters, in pixels. */
    private double letter;

    /**
     * Create the row.
     * 
     * @param setting The setting.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    SetupRow(Setting setting, TextureStore textures, Fonts fonts)
    {
        super();
        this.setting = setting;
        name = new Label(textures, fonts);
        value = new Label(textures, fonts);
    }

    /**
     * Show the value.
     * 
     * @param text The texts.
     * @param size The size of the letters, in pixels.
     */
    void show(SetupText text, int size)
    {
        letter = size;
        name.show(List.of(text.get(setting.getKey())), size, Hud.PLATE, Hud.TEXT);
        value.show(List.of(text.getValue(setting)), size, Hud.PLATE, setting.isChanged() ? Button.FRAME : Hud.TEXT);
    }

    /**
     * Give the place.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param names The width of the widest name of the column, in pixels.
     * @param wide The width, in pixels.
     */
    void setPlace(double left, double top, double names, double wide)
    {
        x = left;
        y = top;
        width = wide;
        start = left + names;
    }

    /**
     * Get the setting.
     * 
     * @return The setting.
     */
    Setting getSetting()
    {
        return setting;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return name.getHeight();
    }

    /**
     * Tell whether a point is on the row.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointX, double pointY)
    {
        return pointX >= x && pointX < x + width && pointY >= y && pointY < y + getHeight();
    }

    /**
     * Tell whether a column is on the buttons or on the slider.
     * 
     * @param pointX The column, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isControl(double pointX)
    {
        return pointX >= start && pointX < start + CONTROL * letter;
    }

    /**
     * Get the part at a column.
     * 
     * @param pointX The column, in pixels, on the buttons or on the slider.
     * @return {@link #LESS}, {@link #SLIDER} or {@link #MORE}.
     */
    int getPart(double pointX)
    {
        final double place = (pointX - start) / letter;
        if (place < SIDE)
        {
            return LESS;
        }
        return place < CONTROL - SIDE ? SLIDER : MORE;
    }

    /**
     * Get the place of a column on the slider.
     * 
     * @param pointX The column, in pixels.
     * @return The place, from 0 to 1.
     */
    double getShare(double pointX)
    {
        return Maths.clamp((pointX - getTrack()) / (TRACK * letter), 0, 1);
    }

    /**
     * Draw the row.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param focused Whether the keys change it.
     * @param hover Lights the button under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, boolean focused, Hover hover)
    {
        name.draw(commands, (float) x, (float) y);
        value.draw(commands, (float) (x + width - value.getWidth()), (float) y);
        final double middle = y + getHeight() / 2.0;
        final double half = SIDE * letter / 2;
        final double less = start + half;
        final double more = start + CONTROL * letter - half;
        shapes.color(TRACK_COLOR);
        fill(commands, shapes, less, middle, SIDE, SIDE);
        fill(commands, shapes, more, middle, SIDE, SIDE);
        final double track = getTrack();
        fill(commands, shapes, track + TRACK * letter / 2, middle, TRACK, THICKNESS);
        shapes.color(Hud.OFF);
        fill(commands, shapes, track + setting.getUsualShare() * TRACK * letter, middle, MARK, MARK_HEIGHT);
        shapes.color(Hud.TEXT);
        fill(commands, shapes, less, middle, SIGN, SIGN_WIDTH);
        fill(commands, shapes, more, middle, SIGN, SIGN_WIDTH);
        fill(commands, shapes, more, middle, SIGN_WIDTH, SIGN);
        light(commands, shapes, hover, less - half);
        light(commands, shapes, hover, more - half);
        shapes.color(focused || setting.isChanged() ? Button.FRAME : Hud.TEXT);
        fill(commands, shapes, track + setting.getShare() * TRACK * letter, middle, KNOB, KNOB_HEIGHT);
        if (focused)
        {
            shapes.width(Button.FRAME_WIDTH)
                  .rectangle(commands, (float) x, (float) y, (float) width, (float) getHeight());
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        name.close();
        value.close();
    }

    /**
     * Get the first column of the slider.
     * 
     * @return The column, in pixels.
     */
    private double getTrack()
    {
        return start + (SIDE + GAP) * letter;
    }

    /**
     * Light a button if the pointer is over it: it can be pressed on the whole height of the row.
     * 
     * @param commands The frame.
     * @param shapes Draws the light.
     * @param hover The light.
     * @param left The first column of the button, in pixels.
     */
    private void light(CommandBuffer commands, Shapes shapes, Hover hover, double left)
    {
        final double side = SIDE * letter;
        final double light = hover.getStrength(left, y, side, getHeight());
        Hover.draw(commands, shapes, light, left, y + (getHeight() - side) / 2, side, side);
    }

    /**
     * Fill a rectangle around a point.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param middleX The column of its middle, in pixels.
     * @param middleY The line of its middle, in pixels.
     * @param wide Its width, in letters.
     * @param high Its height, in letters.
     */
    private void fill(CommandBuffer commands, Shapes shapes, double middleX, double middleY, double wide, double high)
    {
        final double fullWidth = Math.max(1, wide * letter);
        final double fullHeight = Math.max(1, high * letter);
        shapes.fillRectangle(commands,
                             (float) (middleX - fullWidth / 2),
                             (float) (middleY - fullHeight / 2),
                             (float) fullWidth,
                             (float) fullHeight);
    }
}
