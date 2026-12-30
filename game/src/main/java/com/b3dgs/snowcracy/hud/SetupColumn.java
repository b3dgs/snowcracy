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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * Sections one over the other.
 */
final class SetupColumn
{
    /** The sections. */
    private final List<Block> blocks = new ArrayList<>();
    /** The first column, in pixels. */
    private double left;
    /** The first line, in pixels. */
    private double top;
    /** The width of the names, in pixels. */
    private double names;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;

    /**
     * Create an empty column.
     */
    SetupColumn()
    {
        super();
    }

    /**
     * Add a section under the others.
     * 
     * @param key The key of its title.
     * @param title Its title.
     * @param rows Its settings.
     */
    void add(String key, Label title, List<SetupRow> rows)
    {
        blocks.add(new Block(key, title, rows));
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Make the titles and measure everything.
     * 
     * @param fonts The fonts.
     * @param text The texts.
     * @param size The size of the letters, in pixels.
     */
    void measure(Fonts fonts, SetupText text, int size)
    {
        final List<String> keys = new ArrayList<>();
        final List<String> values = new ArrayList<>();
        height = 0;
        for (final Block block : blocks)
        {
            block.title.show(List.of(text.get(block.key)), size, Hud.PLATE, SetupPanel.TITLES);
            height += block.title.getHeight();
            for (final SetupRow row : block.rows)
            {
                keys.add(text.get(row.getSetting().getKey()));
                values.addAll(text.getLongest(row.getSetting()));
                height += row.getHeight();
            }
        }
        names = Caption.getWidth(fonts, keys, size);
        width = names + SetupRow.CONTROL * size + Caption.getWidth(fonts, values, size);
    }

    /**
     * Give the settings their place.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void place(double x, double y)
    {
        left = x;
        top = y;
        double line = y;
        for (final Block block : blocks)
        {
            line += block.title.getHeight();
            for (final SetupRow row : block.rows)
            {
                row.setPlace(x, line, names, width);
                line += row.getHeight();
            }
        }
    }

    /**
     * Draw the titles.
     * 
     * @param commands The frame.
     */
    void draw(CommandBuffer commands)
    {
        double line = top;
        for (int i = 0; i < blocks.size(); i++)
        {
            final Block block = blocks.get(i);
            block.title.draw(commands, (float) left, (float) line);
            line += block.title.getHeight();
            for (int j = 0; j < block.rows.size(); j++)
            {
                line += block.rows.get(j).getHeight();
            }
        }
    }

    /**
     * Release the titles.
     */
    void close()
    {
        blocks.forEach(block -> block.title.close());
    }

    /**
     * A section with its title.
     * 
     * @param key The key of its title.
     * @param title Its title.
     * @param rows Its settings.
     */
    private record Block(String key, Label title, List<SetupRow> rows)
    {
        // Values only.
    }
}
