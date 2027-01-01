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

/**
 * What a card with figures tells: a title, the figures with their names, and a sentence.
 */
abstract class FigureText
{
    /** The texts. */
    private final StringTable strings;
    /** The least number of lines: the card keeps its height. */
    private final int lines;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The figures. */
    private final List<String> figures = new ArrayList<>();
    /** The title. */
    private String title = "";
    /** The sentence under the figures. */
    private String note = "";

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     * @param lines The least number of lines of figures.
     */
    FigureText(StringTable strings, int lines)
    {
        super();
        this.strings = strings;
        this.lines = lines;
    }

    /**
     * Get the names of all the figures there can be.
     * 
     * @return The names.
     */
    abstract List<String> getAllNames();

    /**
     * Get the widest figures there can be.
     * 
     * @return The figures.
     */
    abstract List<String> getWidestFigures();

    /**
     * Get the titles and the sentences there can be.
     * 
     * @return The texts.
     */
    abstract List<String> getSentences();

    /**
     * Forget the figures.
     * 
     * @param key The key of the next title.
     */
    final void start(String key)
    {
        names.clear();
        figures.clear();
        title = get(key);
    }

    /**
     * Add a figure.
     * 
     * @param key The key of its name.
     * @param figure The figure.
     */
    final void add(String key, String figure)
    {
        names.add(get(key));
        figures.add(figure);
    }

    /**
     * End with a sentence.
     * 
     * @param sentence The sentence.
     */
    final void end(String sentence)
    {
        note = sentence;
        while (names.size() < lines)
        {
            names.add("");
            figures.add("");
        }
    }

    /**
     * Get a text.
     * 
     * @param key Its key.
     * @return The text.
     */
    final String get(String key)
    {
        return strings.get(key);
    }

    /**
     * Write a text with values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    final String write(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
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
     * @return The names, line by line.
     */
    final List<String> getNames()
    {
        return names;
    }

    /**
     * Get the figures.
     * 
     * @return The figures, line by line.
     */
    final List<String> getFigures()
    {
        return figures;
    }

    /**
     * Get the sentence under the figures.
     * 
     * @return The sentence.
     */
    final String getNote()
    {
        return note;
    }
}
