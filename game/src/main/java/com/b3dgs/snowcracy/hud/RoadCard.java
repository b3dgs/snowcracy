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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.traffic.ParkSign;
import com.b3dgs.snowcracy.traffic.TrafficPainter;

/**
 * The card of the road: its picture from the valley to the heights, under the snow or not, with a sign and the places
 * of each car park where it is.
 */
final class RoadCard
{
    /** The picture on a clear road. */
    private static final ResourceKey CLEAR = new ResourceKey("images/road/road-clear.png");
    /** The picture on a road under the snow. */
    private static final ResourceKey SNOW = new ResourceKey("images/road/road-snow.png");
    /** Where the car parks are on the picture, from the lowest to the highest, in shares of its width. */
    private static final double[] PLACES_X =
    {
        0.156, 0.5, 0.849
    };
    /** Where they are from top to bottom, in shares of its height. */
    private static final double[] PLACES_Y =
    {
        0.795, 0.565, 0.295
    };
    /** Where the plates of their texts are, in shares of the free width. */
    private static final double[] PLATES_X =
    {
        0.01, 0.5, 0.99
    };
    /** The ground of the texts over the picture. */
    private static final int PLATE = 0xF0101C3C;
    /** The color of the text. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The color of what is less important. */
    private static final int NOTES_COLOR = 0xFFB9C8E6;
    /** The blue of the signs. */
    private static final int BLUE = 0xFF1F57B8;
    /** The color of a sign without any car park. */
    private static final int NONE = 0xFF7888A0;
    /** The color of the empty part of a gauge. */
    private static final int EMPTY = 0xFF4F69A6;
    /** The thickness of the edge, in shares of the size of the letters. */
    private static final double EDGE = 0.12;
    /** The thickness of a gauge, in shares of the size of the letters. */
    private static final double THICK = 0.45;
    /** Half of a sign, in shares of the size of the letters. */
    private static final double SIGN = 0.95;
    /** How high a sign is over its car park, in halves of its side. */
    private static final double POST = 2.2;
    /** The space around the plates, in shares of the size of the letters. */
    private static final double SPACE = 0.5;
    /** The plates side by side. */
    private static final int PLATES = RoadCardText.PLACES;
    /** The fewest lines of the plates, so that the card seldom changes of size. */
    private static final int LINES = 3;

    /** The fonts. */
    private final Fonts fonts;
    /** What it tells. */
    private final RoadCardText text;
    /** The picture. */
    private final CardPictures picture;
    /** The title. */
    private final Label title;
    /** The texts of the car parks. */
    private final Label[] places = new Label[PLATES];
    /** The lines under the picture. */
    private final Label notes;
    /** Whether it is asked. */
    private boolean asked;
    /** Whether it is shown. */
    private boolean shown;
    /** The left. */
    private double x;
    /** The top. */
    private double y;
    /** The width. */
    private double width;
    /** The width of a plate. */
    private double plateWidth;
    /** The height. */
    private double height;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the card.
     * 
     * @param resources The game resources.
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    RoadCard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new RoadCardText(strings);
        picture = new CardPictures(resources, textures);
        title = new Label(textures, fonts);
        notes = new Label(textures, fonts);
        for (int i = 0; i < places.length; i++)
        {
            places[i] = new Label(textures, fonts);
        }
    }

    /**
     * Ask for the card, or not.
     * 
     * @param wished Whether it is asked.
     */
    void ask(boolean wished)
    {
        asked = wished;
        shown &= wished;
    }

    /**
     * Tell whether the card is asked.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Tell whether the card is shown.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Hide the card.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Show the road.
     * 
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, int size)
    {
        text.read(season);
        shown = true;
        if (size != letter)
        {
            letter = size;
            plateWidth = Caption.getWidth(fonts, text.getWidestPlaces(), size) + SPACE * size;
            width = Math.ceil(PLATES * plateWidth + SPACE * size);
        }
        final RoadDay day = season.getRoad().getDay();
        picture.show(day.state().isWhite() ? SNOW : CLEAR, (int) width);
        title.show(List.of(text.getTitle()), size, Hud.PLATE, WHITE);
        for (int i = 0; i < places.length; i++)
        {
            places[i].show(text.getPlace(i), size, PLATE, WHITE);
        }
        notes.show(text.getNotes(), size, Hud.PLATE, NOTES_COLOR);
        height = (double) title.getHeight() + picture.getHeight() + getRoom() + notes.getHeight();
    }

    /**
     * Get the height of the plates under the picture.
     * 
     * @return The height, in pixels.
     */
    private double getRoom()
    {
        int lines = LINES;
        for (int i = 0; i < PLATES; i++)
        {
            lines = Math.max(lines, text.getPlace(i).size());
        }
        return Caption.getHeight(lines, letter);
    }

    /**
     * Set the place, once it is shown: beside the tools, at the top if the panel leaves room, so that the town and its
     * roads are seen under it, else at the bottom.
     * 
     * @param panel The right of the panel, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     */
    void setPlace(double panel, double tools, double bottom)
    {
        x = Math.floor(tools - width);
        y = Math.floor(x >= panel ? letter : Math.max(0, bottom - height));
    }

    /**
     * Get the left of the card.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return x;
    }

    /**
     * Tell whether a point is on the card.
     * 
     * @param pointer The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointer, double line)
    {
        final boolean across = pointer >= x && pointer < x + width;
        final boolean down = line >= y && line < y + height;
        return shown && across && down;
    }

    /**
     * Draw the card.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double edge = Math.ceil(EDGE * letter);
            fill(commands, shapes.color(WHITE), x - edge, y - edge, width + 2 * edge, height + 2 * edge);
            fill(commands, shapes.color(Hud.PLATE), x, y, width, height);
            title.draw(commands, (float) x, (float) y);
            final double top = y + title.getHeight();
            picture.draw(commands, (float) x, (float) top);
            for (int i = 0; i < places.length; i++)
            {
                drawPlace(commands, shapes, i, top);
            }
            notes.draw(commands, (float) x, (float) (top + picture.getHeight() + getRoom()));
        }
    }

    /**
     * Draw a car park: its sign on the picture, and its places under it.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     * @param index Its place from the lowest one.
     * @param top The top of the picture, in pixels.
     */
    private void drawPlace(CommandBuffer commands, Shapes shapes, int index, double top)
    {
        final double half = SIGN * letter;
        final double column = Math.floor(x + PLACES_X[index] * width);
        final double foot = Math.floor(top + PLACES_Y[index] * picture.getHeight());
        final double use = text.getUse(index);
        ParkSign.draw(commands, shapes, column, foot - POST * half, half, foot, use < 0 ? NONE : BLUE);
        final double left = Math.floor(x + PLATES_X[index] * (width - plateWidth));
        final double under = top + picture.getHeight();
        places[index].draw(commands, (float) left, (float) under);
        final double thick = Math.ceil(THICK * letter);
        fill(commands, shapes.color(EMPTY), left, under, plateWidth, thick);
        if (use > 0)
        {
            fill(commands, shapes.color(TrafficPainter.getColor(use)), left, under, plateWidth * use, thick);
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes, with their color.
     * @param left The left, in pixels.
     * @param top The top, in pixels.
     * @param wide The width, in pixels.
     * @param tall The height, in pixels.
     */
    private static void fill(CommandBuffer commands, Shapes shapes, double left, double top, double wide, double tall)
    {
        shapes.fillRectangle(commands, (float) left, (float) top, (float) wide, (float) tall);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final Label place : places)
        {
            place.close();
        }
        picture.close();
        title.close();
        notes.close();
    }
}
