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
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.Section;

/**
 * Settings of a new game shown together: columns of sliders.
 */
final class SetupPage
{
    /** The fonts. */
    private final Fonts fonts;
    /** The columns. */
    private final List<SetupColumn> columns = new ArrayList<>();
    /** The rows, column by column. */
    private final List<SetupRow> rows = new ArrayList<>();
    /** The width of the columns and of the space between them, in pixels. */
    private double width;
    /** The height of the tallest column, in pixels. */
    private double height;

    /**
     * Create the page.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param settings The sections of each column.
     */
    SetupPage(TextureStore textures, Fonts fonts, List<List<Section>> settings)
    {
        super();
        this.fonts = fonts;
        for (final List<Section> sections : settings)
        {
            final SetupColumn column = new SetupColumn();
            for (final Section section : sections)
            {
                final List<SetupRow> lines = new ArrayList<>();
                section.settings().forEach(setting -> lines.add(new SetupRow(setting, textures, fonts)));
                rows.addAll(lines);
                column.add(section.key(), new Label(textures, fonts), lines);
            }
            columns.add(column);
        }
    }

    /**
     * Get the rows.
     * 
     * @return The rows, column by column.
     */
    List<SetupRow> getRows()
    {
        return rows;
    }

    /**
     * Make the texts and measure everything.
     * 
     * @param text The texts.
     * @param size The size of the letters, in pixels.
     * @param space The space between two columns, in pixels.
     */
    void show(SetupText text, int size, double space)
    {
        rows.forEach(row -> row.show(text, size));
        width = (columns.size() - 1) * space;
        height = 0;
        for (final SetupColumn column : columns)
        {
            column.measure(fonts, text, size);
            width += column.getWidth();
            height = Math.max(height, column.getHeight());
        }
    }

    /**
     * Get the least width.
     * 
     * @return The width of the columns and of the space between them, in pixels.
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
     * Give the columns their place, after {@link #show(SetupText, int, double)}.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param space The space between two columns, in pixels.
     */
    void place(double x, double y, double space)
    {
        double left = x;
        for (final SetupColumn column : columns)
        {
            column.place(left, y);
            left += column.getWidth() + space;
        }
    }

    /**
     * Find the row at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The index of the row, {@link SetupPanel#NONE} if there is none.
     */
    int findRow(double x, double y)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            if (rows.get(i).contains(x, y))
            {
                return i;
            }
        }
        return SetupPanel.NONE;
    }

    /**
     * Draw the page.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param focus The row the keys change.
     * @param hover Lights the button under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, int focus, Hover hover)
    {
        for (int i = 0; i < columns.size(); i++)
        {
            columns.get(i).draw(commands);
        }
        for (int i = 0; i < rows.size(); i++)
        {
            rows.get(i).draw(commands, shapes, i == focus, hover);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        columns.forEach(SetupColumn::close);
        rows.forEach(SetupRow::close);
    }
}
