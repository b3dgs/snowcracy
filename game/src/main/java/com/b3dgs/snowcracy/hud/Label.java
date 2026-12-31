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

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * A text on a plain ground, after an icon or alone, whose picture is made again only when it changes.
 */
final class Label
{
    /** The side of an icon, in letters. */
    private static final double ICON = 1.9;
    /** The space before an icon, in letters. */
    private static final double BEFORE = 0.6;
    /** The width an icon adds, with the spaces around it, in letters. */
    private static final double ADDED = 2;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The first row of the letters of a line, accents included, in letters. */
    private static final double ABOVE = 0.6;
    /** The row under these letters, in letters. */
    private static final double UNDER = 1.95;
    /** The fonts. */
    private final Fonts fonts;
    /** What is shown, <code>null</code> before the first text. */
    private Look look;
    /** The texture, <code>null</code> before the first text. */
    private Integer texture;
    /** The width, in pixels. */
    private int width;
    /** The height, in pixels. */
    private int height;

    /**
     * Create the label, without text.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    Label(TextureStore textures, Fonts fonts)
    {
        super();
        this.textures = textures;
        this.fonts = fonts;
    }

    /**
     * Show a text.
     * 
     * @param lines Its lines.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind it.
     * @param color The color of the letters.
     */
    void show(List<String> lines, int size, int ground, int color)
    {
        show(new Look(null, List.copyOf(lines), size, ground, color, false));
    }

    /**
     * Show a text after an icon.
     * 
     * @param icon The icon, <code>null</code> for none.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind them.
     * @param color The color of the letters.
     */
    void show(Icon icon, List<String> lines, int size, int ground, int color)
    {
        show(new Look(icon, List.copyOf(lines), size, ground, color, false));
    }

    /**
     * Show figures, which end at the same column.
     * 
     * @param lines Its lines.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind it.
     * @param color The color of the letters.
     */
    void showFigures(List<String> lines, int size, int ground, int color)
    {
        show(new Look(null, List.copyOf(lines), size, ground, color, true));
    }

    /**
     * Show a text, unless it is there already.
     * 
     * @param next The text.
     */
    private void show(Look next)
    {
        if (!next.equals(look))
        {
            close();
            final Caption caption = next.draw(fonts);
            final int added = next.icon == null ? 0 : getIconWidth(next.size);
            width = caption.getWidth() + added;
            height = caption.getHeight();
            final int[] pixels = next.icon == null ? caption.getPixels() : draw(next.icon, caption, added, next);
            texture = Integer.valueOf(textures.create(width, height, pixels));
            look = next;
        }
    }

    /**
     * Draw an icon before a text.
     * 
     * @param icon The icon.
     * @param caption The text.
     * @param added The width the icon adds, in pixels.
     * @param shown What is shown.
     * @return The pixels, row by row.
     */
    private static int[] draw(Icon icon, Caption caption, int added, Look shown)
    {
        final int row = caption.getWidth() + added;
        final int[] pixels = new int[row * caption.getHeight()];
        Arrays.fill(pixels, shown.ground);
        final int[] text = caption.getPixels();
        for (int y = 0; y < caption.getHeight(); y++)
        {
            System.arraycopy(text, y * caption.getWidth(), pixels, y * row + added, caption.getWidth());
        }
        final int side = (int) Math.round(ICON * shown.size);
        icon.draw(pixels, row, (int) Math.round(BEFORE * shown.size), (caption.getHeight() - side) / 2, side);
        return pixels;
    }

    /**
     * Draw the text.
     * 
     * @param commands The frame.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, float x, float y)
    {
        draw(commands, x, y, 1);
    }

    /**
     * Draw the text with an opacity.
     * 
     * @param commands The frame.
     * @param x The left of the plate, in pixels.
     * @param y The top of the plate, in pixels.
     * @param opacity The opacity, from 0 to 1.
     */
    void draw(CommandBuffer commands, float x, float y, float opacity)
    {
        if (texture != null)
        {
            commands.add(texture.intValue(), 0, 0, width, height).position(x, y).alpha(opacity);
        }
    }

    /**
     * Draw the first line alone, without the space around it, so that lines can be closer.
     * 
     * @param commands The frame.
     * @param x The column of its first letter, in pixels.
     * @param base The line under its letters, in pixels.
     */
    void drawLine(CommandBuffer commands, double x, double base)
    {
        if (texture != null && getTextWidth() > 0)
        {
            final int size = look.size;
            final int top = (int) Math.floor(ABOVE * size);
            final int rows = Math.min(height, (int) Math.ceil(UNDER * size)) - top;
            final double y = Math.floor(base) - Math.round(Caption.getBase(size)) + top;
            commands.add(texture.intValue(), size, top, width - 2 * size, rows)
                    .position((float) Math.floor(x), (float) y);
        }
    }

    /**
     * Get the width an icon adds to a text.
     * 
     * @param size The size of the letters, in pixels.
     * @return The width, in pixels.
     */
    static int getIconWidth(int size)
    {
        return (int) Math.round(ADDED * size);
    }

    /**
     * Get the width of the text without the space around it.
     * 
     * @return The width, in pixels.
     */
    int getTextWidth()
    {
        return texture == null ? 0 : width - 2 * look.size;
    }

    /**
     * Draw some columns of the text.
     * 
     * @param commands The frame.
     * @param from The first column of the label drawn, in pixels.
     * @param columns The number of columns.
     * @param x The first column on the frame, in pixels.
     * @param y The first line on the frame, in pixels.
     */
    void drawPart(CommandBuffer commands, int from, int columns, float x, float y)
    {
        if (texture != null)
        {
            commands.add(texture.intValue(), from, 0, columns, height).position(x, y);
        }
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Release the texture.
     */
    void close()
    {
        if (texture != null)
        {
            textures.release(texture.intValue());
            texture = null;
            look = null;
        }
    }

    /**
     * What a label shows.
     * 
     * @param icon The icon before the text, <code>null</code> for none.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind it.
     * @param color The color of the letters.
     * @param right Whether the lines end at the same column.
     */
    private record Look(Icon icon, List<String> lines, int size, int ground, int color, boolean right)
    {
        /**
         * Draw the text.
         * 
         * @param fonts The fonts.
         * @return The picture.
         */
        private Caption draw(Fonts fonts)
        {
            return new Caption(fonts.bold(), lines, size, ground, color, right);
        }
    }
}
