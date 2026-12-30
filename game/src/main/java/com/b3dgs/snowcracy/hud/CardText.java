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
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;

/**
 * What a card tells: a title, a picture, the names of the figures and their values. A card always has the same figures,
 * the cost last, and a dash for those not known yet. It tells the most room they can take, so that its size never
 * changes.
 */
abstract class CardText
{
    /** The key of a length. */
    static final String METERS = "unit.meters";
    /** The longest lift or run that is told about, in meters: more than what can be drawn on the largest area. */
    static final int FAR = 25_000;
    /** The key of a line left empty, for the cards that have less figures than the others. */
    static final String BLANK = "";
    /** The value of a figure not known yet. */
    static final String NONE = "-";
    /** The key of the name of the cost. */
    private static final String COST = "card.cost";
    /** The digits, to find the widest one. */
    private static final String DIGITS = "0123456789";
    /** The digits between two spaces in a number. */
    private static final int GROUP = 3;

    /** The texts. */
    private final StringTable strings;
    /** The keys of the names of the figures, the cost last. */
    private final List<String> keys = new ArrayList<>();
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The values of the figures. */
    private final List<String> values = new ArrayList<>();
    /** The width of the values, the largest ones, in pixels. */
    private int valuesWidth;
    /** The title. */
    private String title = "";
    /** The file of the picture, <code>null</code> when there is nothing to tell about. */
    private ResourceKey picture;
    /** Whether the cost is known. */
    private boolean priced;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     * @param figures The keys of the names of the figures, but the cost.
     */
    CardText(StringTable strings, String... figures)
    {
        super();
        this.strings = strings;
        keys.addAll(List.of(figures));
        keys.add(COST);
        keys.forEach(key -> names.add(BLANK.equals(key) ? BLANK : strings.get(key)));
        clear();
    }

    /**
     * Read what is drawn, else what is selected, else the type asked for the next one.
     * 
     * @param planning What the player is doing.
     */
    abstract void read(Planning planning);

    /**
     * Take what things cost in this game.
     * 
     * @param prices The prices.
     */
    abstract void setPrices(Prices prices);

    /**
     * Get all the titles.
     * 
     * @return The titles.
     */
    abstract List<String> getTitles();

    /**
     * Get the widest values the figures can have. The digits do not matter, only how many they are.
     * 
     * @return The values.
     */
    abstract List<String> getWidest();

    /**
     * Measure the room for any title and any figures.
     * 
     * @param fonts The fonts.
     * @param size The size of the letters, in pixels.
     * @return The width, in pixels.
     */
    final int measure(Fonts fonts, int size)
    {
        final List<String> widest = new ArrayList<>(List.of(NONE));
        widest.addAll(getWidest());
        valuesWidth = getWidth(fonts, widest, size);
        return Math.max(Caption.getWidth(fonts, getTitles(), size),
                        Caption.getWidth(fonts, names, size) + valuesWidth + size);
    }

    /**
     * Get the room for texts whatever their digits are.
     * 
     * @param fonts The fonts.
     * @param texts The texts.
     * @param size The size of the letters, in pixels.
     * @return The width with the space around the text, in pixels.
     */
    static int getWidth(Fonts fonts, List<String> texts, double size)
    {
        final List<String> filled = new ArrayList<>();
        for (final String text : texts)
        {
            for (int i = 0; i < DIGITS.length(); i++)
            {
                filled.add(fill(text, DIGITS.charAt(i)));
            }
        }
        return Caption.getWidth(fonts, filled, size);
    }

    /**
     * Get a text with the same digit everywhere.
     * 
     * @param text The text.
     * @param digit The digit.
     * @return The text.
     */
    private static String fill(String text, char digit)
    {
        final StringBuilder filled = new StringBuilder(text);
        for (int i = 0; i < filled.length(); i++)
        {
            if (DIGITS.indexOf(filled.charAt(i)) >= 0)
            {
                filled.setCharAt(i, digit);
            }
        }
        return filled.toString();
    }

    /**
     * Get the width of the values, whatever they are.
     * 
     * @return The width, in pixels, once measured.
     */
    final int getValuesWidth()
    {
        return valuesWidth;
    }

    /**
     * Forget what was read.
     */
    final void clear()
    {
        values.clear();
        keys.forEach(key -> values.add(BLANK.equals(key) ? BLANK : NONE));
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
     * Give a figure.
     * 
     * @param key The key of its name.
     * @param value Its value.
     */
    final void set(String key, String value)
    {
        values.set(keys.indexOf(key), value);
    }

    /**
     * Give the cost, the last figure.
     * 
     * @param cost The cost, in Flakes.
     */
    final void setCost(long cost)
    {
        set(COST, group(cost));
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
     * @param number The number.
     * @return The text.
     */
    static String group(long number)
    {
        final StringBuilder text = new StringBuilder(Long.toString(number));
        final int first = number < 0 ? 1 : 0;
        for (int i = text.length() - GROUP; i > first; i -= GROUP)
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
     * Tell whether the cost is known.
     * 
     * @return <code>true</code> if it is.
     */
    final boolean isPriced()
    {
        return priced;
    }
}
