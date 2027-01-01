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

import java.util.function.Function;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.Setting;
import com.b3dgs.snowcracy.terrain.Area;

/**
 * Lights and explains what is under the pointer on the screen of a new game: a button, a mountain or the control of a
 * setting.
 */
final class SetupTips
{
    /** Lights the button. */
    private final Hover hover = new Hover();
    /** The texts of the mountains and of the settings. */
    private final SetupText text;
    /** The texts of the buttons. */
    private final TipText tips;
    /** The paper. */
    private final Tooltip paper;
    /** Finds what is explained. */
    private final Tooltip.Finder finder;

    /**
     * Create the explanations.
     * 
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param text The texts of the mountains and of the settings.
     * @param finder Finds a {@link Command}, an {@link Area} or a {@link Setting}.
     */
    SetupTips(TextureStore textures, Fonts fonts, StringTable strings, SetupText text, Tooltip.Finder finder)
    {
        super();
        this.text = text;
        this.finder = finder;
        tips = new TipText(strings);
        paper = new Tooltip(textures, fonts);
    }

    /**
     * Set the keys.
     * 
     * @param names Gives the name of the key of a button, <code>null</code> for none.
     */
    void setKeys(Function<Command, String> names)
    {
        tips.setKeys(names);
    }

    /**
     * Set the size of the frame.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param size The size of the letters, in pixels.
     */
    void setFrame(int width, int height, int size)
    {
        paper.setFrame(width, height, size);
    }

    /**
     * Follow the pointer.
     * 
     * @param lit What tells the button under it from the others, <code>null</code> for none.
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @param seconds The time that passed, in seconds.
     */
    void update(Object lit, double x, double y, double seconds)
    {
        hover.update(lit, x, y, seconds);
        final Object pointed = finder.find(x, y);
        if (paper.update(pointed, seconds))
        {
            final String key = pointed instanceof final Command command ? tips.getKeyLine(command) : null;
            paper.show(getHelp(pointed), key, null, x, y, finder);
        }
    }

    /**
     * Get what the paper tells.
     * 
     * @param pointed What is under the pointer.
     * @return The text.
     */
    private String getHelp(Object pointed)
    {
        if (pointed instanceof final Area area)
        {
            return text.getHelp(area);
        }
        return pointed instanceof final Setting setting ? text.getHelp(setting) : tips.get((Command) pointed, false);
    }

    /**
     * Light and explain nothing, as the pointer is away.
     */
    void clear()
    {
        hover.clear();
        paper.clear();
    }

    /**
     * Get the light, to draw over the buttons.
     * 
     * @return The light.
     */
    Hover getHover()
    {
        return hover;
    }

    /**
     * Draw the explanation.
     * 
     * @param commands The commands of the frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        paper.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        paper.close();
    }
}
