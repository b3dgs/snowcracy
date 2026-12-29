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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.planning.Planning;

/**
 * What a card tells: a title, a picture, the names of the figures and their values. The last figure may be the cost.
 */
abstract class CardText
{
    /** The key of a length. */
    static final String METERS = "unit.meters";
    /** The digits between two spaces in a number. */
    private static final int GROUP = 3;

    /** The texts. */
    private final StringTable strings;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The values of the figures. */
    private final List<String> values = new ArrayList<>();
    /** The title. */
    private String title = "";
    /** The file of the picture, <code>null</code> when there is nothing to tell about. */
    private ResourceKey picture;
    /** Whether the last figure is the cost. */
    private boolean priced;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    CardText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Read what is drawn, else what is selected, else the type asked for the next one.
     * 
     * @param planning What the player is doing.
     */
    abstract void read(Planning planning);

    /**
     * Forget what was read.
     */
    final void clear()
    {
        names.clear();
        values.clear();
        priced = false;
        picture = null;
    }

    /**
     * Give the title and the picture.
     * 
     * @param key The key of the title.
     * @param image The name of the picture and its folder, words separated by underscores.
     */
    final void show(String key, String image)
    {
        title = strings.get(key);
        picture = new ResourceKey("images/" + image.replace('_', '-') + ".png");
    }

    /**
     * Add a figure.
     * 
     * @param key The key of its name.
     * @param value Its value.
     */
    final void add(String key, String value)
    {
        names.add(strings.get(key));
        values.add(value);
    }

    /**
     * Add the cost, the last figure.
     * 
     * @param cost The cost, in Flakes.
     */
    final void addCost(long cost)
    {
        add("card.cost", group(cost));
        priced = true;
    }

    /**
     * Get a text without values.
     * 
     * @param key The key of the text.
     * @return The text.
     */
    final String get(String key)
    {
        return strings.get(key);
    }

    /**
     * Get a measure with its unit.
     * 
     * @param key The key of the unit.
     * @param value The measure.
     * @return The text.
     */
    final String format(String key, double value)
    {
        return strings.append(new StringBuilder(), key, group(Math.round(value))).toString();
    }

    /**
     * Write a number with a space between the thousands, as all the languages of the game can read it.
     * 
     * @param number The number, more than -1000.
     * @return The text.
     */
    static String group(long number)
    {
        final StringBuilder text = new StringBuilder(Long.toString(number));
        for (int i = text.length() - GROUP; i > 0; i -= GROUP)
        {
            text.insert(i, ' ');
        }
        return text.toString();
    }

    /**
     * Get the picture.
     * 
     * @return Its file, <code>null</code> when there is nothing to tell about.
     */
    final ResourceKey getPicture()
    {
        return picture;
    }

    /**
     * Get the title.
     * 
     * @return The title.
     */
    final String getTitle()
    {
        return title;
    }

    /**
     * Get the names of the figures.
     * 
     * @return The names.
     */
    final List<String> getNames()
    {
        return names;
    }

    /**
     * Get the values of the figures.
     * 
     * @return The values, in the order of their names.
     */
    final List<String> getValues()
    {
        return values;
    }

    /**
     * Tell whether the last figure is the cost.
     * 
     * @return <code>true</code> if it is.
     */
    final boolean isPriced()
    {
        return priced;
    }
}
