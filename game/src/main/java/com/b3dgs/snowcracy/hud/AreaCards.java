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
import com.b3dgs.snowcracy.painting.Miniature;
import com.b3dgs.snowcracy.terrain.Area;

/**
 * The mountains to choose from, side by side as folded maps: a picture with a name under it.
 */
final class AreaCards
{
    /** The color of the paper. */
    private static final int PAPER = 0xFFF6F2E6;
    /** The color of the names. */
    private static final int INK = 0xFF14284F;
    /** The color of a picture that is not painted yet. */
    private static final int SKY = 0xFF5FA6D6;
    /** The shadow of a fold. */
    private static final int SHADOW = 0x30081428;
    /** The light beside a fold. */
    private static final int LIGHT = 0x48FFFFFF;
    /** The parts of a folded map. */
    private static final int FOLDS = 3;
    /** The height of a picture for a width of 1. */
    private static final double SHAPE = (double) Miniature.HEIGHT / Miniature.WIDTH;
    /** The space around a picture, in letters. */
    private static final double EDGE = 0.3;
    /** The space between two maps, in letters. */
    private static final double SPACE = 0.7;
    /** The space around the maps when the keys change them, in pixels. */
    private static final double AROUND = 5;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The maps. */
    private final List<Card> cards = new ArrayList<>();
    /** The size of the letters, in pixels. */
    private int letter;
    /** The width of a map, in pixels. */
    private double wide;
    /** The height of a map, in pixels. */
    private double high;
    /** The first line, in pixels. */
    private double top;
    /** The mountain under the pointer, <code>null</code> for none. */
    private Area hint;

    /**
     * Create the maps, without pictures.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    AreaCards(TextureStore textures, Fonts fonts)
    {
        super();
        this.textures = textures;
        for (final Area area : Area.values())
        {
            cards.add(new Card(area, new Label(textures, fonts)));
        }
    }

    /**
     * Take the mountain under the pointer.
     * 
     * @param area The mountain, <code>null</code> for none.
     */
    void setHint(Area area)
    {
        hint = area;
    }

    /**
     * Get the mountain to explain.
     * 
     * @param chosen The mountain chosen.
     * @return The one under the pointer, the one chosen without one.
     */
    Area getExplained(Area chosen)
    {
        return hint == null ? chosen : hint;
    }

    /**
     * Give a map its picture.
     * 
     * @param area The mountain.
     * @param pixels The pixels from {@link Miniature}.
     */
    void setPicture(Area area, int[] pixels)
    {
        final Card card = cards.get(area.ordinal());
        card.release(textures);
        card.picture = pixels;
    }

    /**
     * Show the names.
     * 
     * @param text The texts.
     * @param size The size of the letters, in pixels.
     */
    void show(SetupText text, int size)
    {
        letter = size;
        cards.forEach(card -> card.name.show(List.of(text.get(card.area.getKey())), size, PAPER, INK));
    }

    /**
     * Get the least width.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        double widest = 0;
        for (final Card card : cards)
        {
            widest = Math.max(widest, card.name.getWidth());
        }
        return cards.size() * widest + (cards.size() - 1) * getSpace();
    }

    /**
     * Give the maps their place.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param width The width to fill, in pixels.
     */
    void place(double x, double y, double width)
    {
        top = Math.floor(y);
        wide = Math.floor((width - (cards.size() - 1) * getSpace()) / cards.size());
        high = getHeight(width);
        for (int i = 0; i < cards.size(); i++)
        {
            cards.get(i).left = Math.floor(x + i * (wide + getSpace()));
        }
    }

    /**
     * Get the height.
     * 
     * @param width The width to fill, in pixels.
     * @return The height, in pixels.
     */
    double getHeight(double width)
    {
        final double card = Math.floor((width - (cards.size() - 1) * getSpace()) / cards.size());
        return Math.floor((card - 2 * getEdge()) * SHAPE + getEdge()) + cards.get(0).name.getHeight();
    }

    /**
     * Find the map at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return Its mountain, <code>null</code> if there is none.
     */
    Area find(double x, double y)
    {
        for (final Card card : cards)
        {
            if (x >= card.left && x < card.left + wide && y >= top && y < top + high)
            {
                return card.area;
            }
        }
        return null;
    }

    /**
     * Draw the maps.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param chosen The mountain chosen.
     * @param focused Whether the keys change it.
     * @param hover Lights the map under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Area chosen, boolean focused, Hover hover)
    {
        for (final Card card : cards)
        {
            final double names = card.name.getHeight();
            shapes.color(PAPER);
            fill(commands, shapes, card.left, top, wide, high);
            drawPicture(commands, shapes, card, getEdge(), high - names - getEdge());
            card.name.draw(commands,
                           (float) Math.floor(card.left + (wide - card.name.getWidth()) / 2),
                           (float) (top + high - names));
            drawFolds(commands, shapes, card.left);
            hover.draw(commands, shapes, card.left, top, wide, high);
            if (card.area == chosen)
            {
                shapes.color(Button.FRAME).width(Button.FRAME_WIDTH);
                shapes.rectangle(commands, (float) card.left, (float) top, (float) wide, (float) high);
            }
        }
        if (focused)
        {
            final double left = cards.get(0).left;
            final double right = cards.get(cards.size() - 1).left + wide;
            SetupPanel.drawFocus(commands,
                                 shapes,
                                 left - AROUND,
                                 top - AROUND,
                                 right - left + 2 * AROUND,
                                 high + 2 * AROUND);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final Card card : cards)
        {
            card.name.close();
            card.release(textures);
        }
    }

    /**
     * Draw the picture of a map.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param card The map.
     * @param edge The space around it, in pixels.
     * @param height Its height, in pixels.
     */
    private void drawPicture(CommandBuffer commands, Shapes shapes, Card card, double edge, double height)
    {
        final int width = (int) (wide - 2 * edge);
        if (card.picture == null || width < 1)
        {
            shapes.color(SKY);
            fill(commands, shapes, card.left + edge, top + edge, width, height);
        }
        else
        {
            card.prepare(textures, width, (int) height);
            commands.add(card.texture.intValue(), 0, 0, width, (int) height)
                    .position((float) (card.left + edge), (float) (top + edge));
        }
    }

    /**
     * Draw the folds of a map.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left Its first column, in pixels.
     */
    private void drawFolds(CommandBuffer commands, Shapes shapes, double left)
    {
        final double line = Math.max(1, Math.rint(letter / 12.0));
        for (int i = 1; i < FOLDS; i++)
        {
            final double fold = Math.floor(left + wide * i / FOLDS);
            shapes.color(SHADOW);
            fill(commands, shapes, fold - line, top, line, high);
            shapes.color(LIGHT);
            fill(commands, shapes, fold, top, line, high);
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left The first column, in pixels.
     * @param line The first line, in pixels.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    private static void fill(CommandBuffer commands,
                             Shapes shapes,
                             double left,
                             double line,
                             double width,
                             double height)
    {
        shapes.fillRectangle(commands, (float) left, (float) line, (float) width, (float) height);
    }

    /**
     * Get the space around a picture.
     * 
     * @return The space, in pixels.
     */
    private double getEdge()
    {
        return Math.ceil(EDGE * letter);
    }

    /**
     * Get the space between two maps.
     * 
     * @return The space, in pixels.
     */
    private double getSpace()
    {
        return Math.ceil(SPACE * letter);
    }

    /**
     * A map.
     */
    private static final class Card
    {
        /** The mountain. */
        private final Area area;
        /** Its name. */
        private final Label name;
        /** Its picture, <code>null</code> before it is painted. */
        private int[] picture;
        /** The picture at the size it is drawn, <code>null</code> before that. */
        private Integer texture;
        /** The width of the picture, in pixels. */
        private int width;
        /** The height of the picture, in pixels. */
        private int height;
        /** The first column, in pixels. */
        private double left;

        /**
         * Create the map.
         * 
         * @param area The mountain.
         * @param name Its name.
         */
        private Card(Area area, Label name)
        {
            super();
            this.area = area;
            this.name = name;
        }

        /**
         * Make the picture at the size it is drawn, unless it is there already.
         * 
         * @param textures The textures of the renderer.
         * @param wide The width, in pixels.
         * @param high The height, in pixels.
         */
        private void prepare(TextureStore textures, int wide, int high)
        {
            if (texture == null || wide != width || high != height)
            {
                release(textures);
                width = wide;
                height = high;
                texture = Integer.valueOf(textures.create(wide, high, Miniature.resize(picture, wide, high)));
            }
        }

        /**
         * Release the picture.
         * 
         * @param textures The textures of the renderer.
         */
        private void release(TextureStore textures)
        {
            if (texture != null)
            {
                textures.release(texture.intValue());
                texture = null;
            }
        }
    }
}
