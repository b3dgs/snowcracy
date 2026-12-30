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
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.setup.Section;
import com.b3dgs.snowcracy.setup.Setting;

/**
 * The settings of a new game, in the middle of the frame: columns of sliders, what the one in use changes, and the
 * buttons under them. The letters are smaller where the frame has no room for the usual ones.
 */
public final class SetupPanel
{
    /** No row. */
    public static final int NONE = -1;
    /** The veil over the map. */
    private static final int VEIL = 0x90081428;
    /** The color of the titles of the sections. */
    private static final int TITLES = 0xFFB9C8E6;
    /** The color of the plate of a button to press again. */
    private static final int WARNING = 0xFFB4281E;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The space around and between the columns, in letters. */
    private static final double SPACE = 0.6;
    /** The size of the title, in letters. */
    private static final double TITLE = 1.4;
    /** The spaces from top to bottom. */
    private static final int SPACES = 5;
    /** How many times a size is lowered to fit the frame. */
    private static final int TRIES = 3;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final SetupText text;
    /** The icons. */
    private final Icons icons;
    /** The title. */
    private final Label title;
    /** What the setting in use changes. */
    private final Label help;
    /** The columns. */
    private final List<Column> columns = new ArrayList<>();
    /** The rows, column by column. */
    private final List<SetupRow> rows = new ArrayList<>();
    /** The buttons. */
    private final ButtonRow buttons;
    /** The size of the letters asked, in pixels. */
    private int wished;
    /** The size of the letters that fits, in pixels. */
    private int letter;
    /** The width of the frame, in pixels. */
    private int frameWidth;
    /** The height of the frame, in pixels. */
    private int frameHeight;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;
    /** The line of the sentence, in pixels. */
    private double helpY;
    /** The row the keys change. */
    private int focus;

    /**
     * Create the panel.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param game The settings.
     */
    public SetupPanel(Resources resources, TextureStore textures, Fonts fonts, StringTable strings, NewGame game)
    {
        super();
        this.fonts = fonts;
        text = new SetupText(strings);
        icons = new Icons(resources);
        title = new Label(textures, fonts);
        help = new Label(textures, fonts);
        for (final List<Section> sections : game.getColumns())
        {
            final Column column = new Column(new ArrayList<>());
            for (final Section section : sections)
            {
                final List<SetupRow> lines = new ArrayList<>();
                section.settings().forEach(setting -> lines.add(new SetupRow(setting, textures, fonts)));
                rows.addAll(lines);
                column.blocks.add(new Block(section.key(), new Label(textures, fonts), lines));
            }
            columns.add(column);
        }
        buttons = new ButtonRow(textures, fonts, Command.SETUP);
        buttons.setShown(true);
    }

    /**
     * Show the settings.
     * 
     * @param row The row the keys change.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param size The size of the letters, in pixels.
     * @param frameX The width of the frame, in pixels.
     * @param frameY The height of the frame, in pixels.
     */
    public void show(int row, Command confirmed, int size, int frameX, int frameY)
    {
        focus = row;
        final boolean same = size == wished && frameX == frameWidth && frameY == frameHeight;
        frameWidth = frameX;
        frameHeight = frameY;
        wished = size;
        if (!same)
        {
            letter = size;
        }
        layout(confirmed);
        for (int i = 0; i < TRIES && (width > frameWidth || height > frameHeight) && letter > 1; i++)
        {
            letter = Math.max(1, (int) (letter * Math.min(frameWidth / width, frameHeight / height)));
            layout(confirmed);
        }
    }

    /**
     * Find the button at a point.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    public Command find(double pointX, double pointY)
    {
        return buttons.find(pointX, pointY);
    }

    /**
     * Find the row at a point.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return The index of the row, {@link #NONE} if there is none.
     */
    public int findRow(double pointX, double pointY)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            if (rows.get(i).contains(pointX, pointY))
            {
                return i;
            }
        }
        return NONE;
    }

    /**
     * Tell whether a column is on what changes a setting.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels.
     * @return <code>true</code> if it is on a button or on the slider.
     */
    public boolean isControl(int row, double pointX)
    {
        return rows.get(row).isControl(pointX);
    }

    /**
     * Get the steps a press asks.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels, on a button or on the slider.
     * @return -1 or 1 on a button, 0 on the slider.
     */
    public int getSteps(int row, double pointX)
    {
        return rows.get(row).getPart(pointX);
    }

    /**
     * Get the place of a column on a slider.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels.
     * @return The place, from 0 to 1.
     */
    public double getShare(int row, double pointX)
    {
        return rows.get(row).getShare(pointX);
    }

    /**
     * Get the setting of a row.
     * 
     * @param row The index of the row.
     * @return The setting.
     */
    public Setting getSetting(int row)
    {
        return rows.get(row).getSetting();
    }

    /**
     * Get the number of rows.
     * 
     * @return The count.
     */
    public int getCount()
    {
        return rows.size();
    }

    /**
     * Draw the panel.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        shapes.color(VEIL).fillRectangle(commands, 0, 0, frameWidth, frameHeight);
        final double edge = Math.ceil(EDGE * letter);
        shapes.color(Hud.TEXT)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (width + 2 * edge),
                             (float) (height + 2 * edge));
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        final float left = (float) (x + getSpace());
        title.draw(commands, left, (float) (y + getSpace()));
        for (int i = 0; i < columns.size(); i++)
        {
            columns.get(i).draw(commands);
        }
        for (int i = 0; i < rows.size(); i++)
        {
            rows.get(i).draw(commands, shapes, i == focus);
        }
        help.draw(commands, left, (float) helpY);
        buttons.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    public void close()
    {
        title.close();
        help.close();
        columns.forEach(column -> column.blocks.forEach(block -> block.title.close()));
        rows.forEach(SetupRow::close);
        buttons.close();
    }

    /**
     * Make the pictures and give everything its place.
     * 
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     */
    private void layout(Command confirmed)
    {
        title.show(List.of(text.get("setup.title")), (int) Math.round(TITLE * letter), Hud.PLATE, Hud.TEXT);
        help.show(List.of(text.getHelp(rows.get(focus).getSetting())), letter, Hud.PLATE, TITLES);
        for (final SetupRow row : rows)
        {
            row.show(text, letter);
        }
        final double space = getSpace();
        width = space;
        double tallest = 0;
        for (final Column column : columns)
        {
            column.measure(fonts, text, letter);
            width += column.width + space;
            tallest = Math.max(tallest, column.height);
        }
        final double lines = title.getHeight() + tallest + help.getHeight();
        showButtons(confirmed);
        final int button = buttons.getButtons().get(0).getLabel().getHeight();
        height = lines + button + space * SPACES;
        x = Math.floor((frameWidth - width) / 2);
        y = Math.floor((frameHeight - height) / 2);
        double left = x + space;
        final double top = y + 2 * space + title.getHeight();
        for (final Column column : columns)
        {
            column.place(left, top);
            left += column.width + space;
        }
        helpY = top + tallest + space;
        buttons.place(x + space, helpY + help.getHeight(), x + width, space);
    }

    /**
     * Make the buttons.
     * 
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     */
    private void showButtons(Command confirmed)
    {
        for (final Button button : buttons.getButtons())
        {
            final Command command = button.getCommand();
            final boolean asked = command == confirmed;
            final int ground = asked ? WARNING : SetupRow.TRACK_COLOR;
            button.getLabel()
                  .show(icons.get(command.getKey(), true),
                        List.of(text.get(asked ? "tool.confirm" : command.getKey())),
                        letter,
                        ground,
                        Hud.TEXT);
            button.setLook(ground, command == Command.SETUP_START);
        }
    }

    /**
     * Get the space around the columns.
     * 
     * @return The space, in pixels.
     */
    private double getSpace()
    {
        return Math.ceil(SPACE * letter);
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

    /**
     * Sections one over the other.
     */
    private static final class Column
    {
        /** The sections. */
        private final List<Block> blocks;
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
         * Create the column.
         * 
         * @param blocks The sections.
         */
        private Column(List<Block> blocks)
        {
            super();
            this.blocks = blocks;
        }

        /**
         * Make the titles and measure everything.
         * 
         * @param fonts The fonts.
         * @param text The texts.
         * @param size The size of the letters, in pixels.
         */
        private void measure(Fonts fonts, SetupText text, int size)
        {
            final List<String> keys = new ArrayList<>();
            final List<String> values = new ArrayList<>();
            height = 0;
            for (final Block block : blocks)
            {
                block.title.show(List.of(text.get(block.key)), size, Hud.PLATE, TITLES);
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
        private void place(double x, double y)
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
        private void draw(CommandBuffer commands)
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
    }
}
