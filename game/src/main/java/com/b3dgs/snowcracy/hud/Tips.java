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

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;

/**
 * Lights and explains the button under the pointer on the map, in the town and in the snowpark.
 */
final class Tips
{
    /** Lights the button. */
    private final Hover hover = new Hover();
    /** The texts. */
    private final TipText text;
    /** The paper. */
    private final Tooltip paper;
    /** Finds the buttons and the panels. */
    private final Tooltip.Finder finder;
    /** Tells whether a button does nothing now. */
    private final Predicate<Command> off;
    /** The button that goes back to the map, <code>null</code> for none. */
    private final Command home;
    /** The days, <code>null</code> before the buttons are shown. */
    private Season season;
    /** Whether something is selected. */
    private boolean selected;

    /**
     * Create the explanations.
     * 
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param finder Finds the buttons.
     * @param panels Tells whether a point is on a button or on a panel.
     * @param off Tells whether a button does nothing now.
     * @param home The button that goes back to the map, <code>null</code> for none.
     */
    Tips(TextureStore textures,
         Fonts fonts,
         StringTable strings,
         Tooltip.Finder finder,
         BiPredicate<Double, Double> panels,
         Predicate<Command> off,
         Command home)
    {
        super();
        text = new TipText(strings);
        paper = new Tooltip(textures, fonts);
        this.finder = new Tooltip.Finder()
        {
            @Override
            public Object find(double x, double y)
            {
                return finder.find(x, y);
            }

            @Override
            public boolean contains(double x, double y)
            {
                return panels.test(Double.valueOf(x), Double.valueOf(y));
            }
        };
        this.off = off;
        this.home = home;
    }

    /**
     * Set the keys.
     * 
     * @param names Gives the name of the key of a button, <code>null</code> for none.
     */
    void setKeys(Function<Command, String> names)
    {
        text.setKeys(names);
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
     * Follow what the buttons do, once they are shown again.
     * 
     * @param days The days.
     * @param picked Whether something is selected.
     */
    void show(Season days, boolean picked)
    {
        season = days;
        selected = picked;
        paper.refresh();
    }

    /**
     * Read again what is told, as a button changed.
     */
    void refresh()
    {
        paper.refresh();
    }

    /**
     * Follow the pointer.
     * 
     * @param command The button under it, <code>null</code> for none.
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @param seconds The time that passed, in seconds.
     */
    void update(Command command, double x, double y, double seconds)
    {
        hover.update(command, x, y, seconds);
        if (paper.update(command, seconds))
        {
            final String does = text.get(command, command == home);
            if (does == null)
            {
                paper.hide();
            }
            else
            {
                final String why = off.test(command) ? text.getReason(command, season, selected) : null;
                paper.show(does, text.getKeyLine(command), why, x, y, finder);
            }
        }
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
