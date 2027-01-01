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
package com.b3dgs.snowcracy.eveningview;

import java.util.Objects;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.crowd.CrowdPainter;
import com.b3dgs.snowcracy.crowd.Outfits;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.evening.Descent;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * The skiers and snowboarders who come down with a torch. They wait for each other at the bottom, for the fireworks.
 */
final class TorchLine
{
    /** The fewest torches. */
    static final int FEWEST = 24;
    /** The most torches. */
    static final int MOST = 64;
    /** The people of the town for each torch more. */
    private static final int PEOPLE = 60;
    /** The distance between two torches, in meters. */
    private static final double GAP = 32;
    /** The most of the way the line takes. */
    private static final double SPREAD = 0.6;
    /** The part of the act after which all of them are at the bottom. */
    private static final double ARRIVED = 0.95;
    /** The space between two torches that wait, in units of the marks of the map. */
    private static final double WAIT = 5;
    /** How much lower the ends of the line that waits are, in units for each of them. */
    private static final double BOW = 0.03;
    /** The color of the light on the snow. */
    private static final int WARM = 0xFFFF8A2B;
    /** The color of the light around a flame. */
    private static final int FIRE = 0xFFFFA23C;
    /** The color of a flame. */
    private static final int HEART = 0xFFFFE7A8;
    /** How wide the light on the snow is, in units. */
    private static final double SNOW_SIDE = 110;
    /** How strong it is. */
    private static final double SNOW_LIGHT = 0.2;
    /** How wide the light around a flame is, in units. */
    private static final double FIRE_SIDE = 32;
    /** How strong it is. */
    private static final double FIRE_LIGHT = 0.75;
    /** How wide a flame is, in units. */
    private static final double HEART_SIDE = 10;
    /** How much the light of a flame changes. */
    private static final double FLICKER = 0.18;
    /** How fast it does, in turns for each second. */
    private static final double FLICKERS = 1.7;
    /** Keeps the flames from changing together. */
    private static final double APART = 2.4;
    /** The frames of a flame in a second. */
    private static final double FLAMES = 10;
    /** The side of a skier, in units. */
    private static final double SKIER = 13;
    /** The smallest side of a skier, in pixels. */
    private static final int SMALLEST = 8;
    /** The height of a torch, in sides of a skier. */
    private static final double TORCH = 0.75;
    /** How far from the middle of the skier the torch is, in sides of a skier. */
    private static final double HAND = 0.42;
    /** How high the hand is, in sides of a skier. */
    private static final double RAISED = 0.45;
    /** How high the flame is over the snow, in sides of a skier. */
    private static final double FLAME = 0.95;
    /** One skier out of this number is on a snowboard. */
    private static final int BOARDS = 3;

    /** The pictures. */
    private final EveningPictures pictures;
    /** The skiers. */
    private final Outfits outfits;
    /** Where the torch drawn is. */
    private final TorchTrack.Place place = new TorchTrack.Place();
    /** The way, <code>null</code> without any. */
    private TorchTrack track;
    /** The way on the ground. */
    private Descent descent;
    /** The view of the area. */
    private MapView view;
    /** The number of torches. */
    private int count = FEWEST;
    /** How far the descent is, over 1 once all are at the bottom. */
    private double share;
    /** How much of the torches is seen, from 0 to 1. */
    private double strength;
    /** The time, for the flames, in seconds. */
    private double time;
    /** The column of the torch, in pixels. */
    private double x;
    /** The line of the torch, in pixels. */
    private double y;

    /**
     * Create the line.
     * 
     * @param pictures The pictures.
     * @param files The files of the pictures, read.
     * @param textures The textures of the renderer.
     */
    TorchLine(EveningPictures pictures, PictureFiles files, TextureStore textures)
    {
        super();
        this.pictures = pictures;
        outfits = new Outfits(files, textures);
    }

    /**
     * Take the way of a day.
     * 
     * @param shown The view of the area.
     * @param way The way, <code>null</code> without any.
     * @param people The people who sleep in the town.
     */
    void show(MapView shown, Descent way, int people)
    {
        count = Maths.clamp(FEWEST + people / PEOPLE, FEWEST, MOST);
        if (view != shown || !Objects.equals(descent, way))
        {
            view = shown;
            descent = way;
            track = way == null ? null : new TorchTrack(shown, way);
        }
    }

    /**
     * Let the torches burn.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param done How far the descent is, from 0 to 1, over 1 once it is over.
     * @param seen How much of the torches is seen, from 0 to 1.
     */
    void update(double seconds, double done, double seen)
    {
        time += seconds;
        share = done;
        strength = seen;
    }

    /**
     * Tell whether there is something to draw.
     * 
     * @return <code>true</code> if torches burn.
     */
    private boolean isLit()
    {
        return track != null && strength > 0;
    }

    /**
     * Get the number of torches.
     * 
     * @return The count.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get how far a torch is.
     * 
     * @param index The index of the torch, 0 for the first one.
     * @return The distance from the top, in meters, over the length of the way for one that is at the bottom.
     */
    double getDistance(int index)
    {
        final double line = Math.min(SPREAD * track.getLength(), GAP * (count - 1));
        return share / ARRIVED * (track.getLength() + line) - line * index / (count - 1);
    }

    /**
     * Find a torch on the display.
     * 
     * @param camera How the map is seen.
     * @param index The index of the torch.
     * @param unit The unit of the marks of the map, in pixels of the display.
     */
    private void locate(MapCamera camera, int index, double unit)
    {
        final double distance = Math.max(0, getDistance(index));
        final int side = index % 2 == 0 ? 1 : -1;
        track.locate(Math.min(distance, track.getLength()), side, unit / camera.getScale(), place);
        // They join a bow at the bottom, the first ones at its ends.
        final double late = (distance - track.getLength()) / GAP;
        final double joined = Maths.smooth(0, 1, late / 4);
        final double rank = side * (count - index) / 2.0;
        x = camera.getLeft() + place.getX() * camera.getScale() + joined * rank * WAIT * unit;
        y = camera.getTop() + place.getY() * camera.getScale() - joined * rank * rank * BOW * unit;
    }

    /**
     * Get the light of a flame, which changes all the time.
     * 
     * @param index The index of the torch.
     * @return The light, around 1.
     */
    private double getFlicker(int index)
    {
        final double turn = 2 * Math.PI * FLICKERS * time + APART * index;
        return 1 - FLICKER + FLICKER * Maths.sin(turn) * Maths.cos(APART * turn);
    }

    /**
     * Draw the light of the torches on the snow.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     */
    void drawLight(CommandBuffer commands, MapCamera camera)
    {
        if (isLit())
        {
            final double unit = CrowdPainter.getUnit(camera, view);
            for (int i = 0; i < count; i += 2)
            {
                locate(camera, i, unit);
                if (place.isSeen())
                {
                    pictures.drawGlow(commands, x, y, SNOW_SIDE * unit, WARM, strength * SNOW_LIGHT * getFlicker(i));
                }
            }
        }
    }

    /**
     * Draw the torches, and those who hold them from near.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     */
    void draw(CommandBuffer commands, MapCamera camera)
    {
        if (isLit())
        {
            final double unit = CrowdPainter.getUnit(camera, view);
            final boolean near = camera.getCloseness() >= CrowdPainter.CLICKED;
            final int side = Math.max(SMALLEST, (int) Math.round(SKIER * unit));
            if (near)
            {
                outfits.setSize(side);
            }
            for (int i = count - 1; i >= 0; i--)
            {
                locate(camera, i, unit);
                if (place.isSeen())
                {
                    drawTorch(commands, i, near ? side : 0, unit);
                }
            }
        }
    }

    /**
     * Draw a torch with its light.
     * 
     * @param commands The frame.
     * @param index The index of the torch.
     * @param side The side of a skier, in pixels, 0 when it is too far to be seen.
     * @param unit The unit of the marks of the map, in pixels.
     */
    private void drawTorch(CommandBuffer commands, int index, int side, double unit)
    {
        if (side > 0)
        {
            drawSkier(commands, index, side);
        }
        final double light = strength * getFlicker(index);
        pictures.drawGlow(commands, x, y, FIRE_SIDE * unit, FIRE, FIRE_LIGHT * light);
        pictures.drawGlow(commands, x, y, HEART_SIDE * unit, HEART, light);
    }

    /**
     * Draw a skier with a torch. The place becomes the one of the flame.
     * 
     * @param commands The frame.
     * @param index The index of the torch.
     * @param side The side of a skier, in pixels.
     */
    private void drawSkier(CommandBuffer commands, int index, int side)
    {
        final boolean standing = getDistance(index) <= 0 || getDistance(index) >= track.getLength();
        final int moving = place.isRight() ? Outfits.RIGHT : Outfits.LEFT;
        outfits.draw(commands,
                     index % Outfits.ADULTS,
                     standing ? Outfits.STANDING : moving,
                     index % BOARDS == 0 ? Outfits.BOARD : Outfits.SKIS,
                     x,
                     y,
                     strength);
        x += (place.isRight() ? HAND : -HAND) * side;
        if (strength >= 1)
        {
            final int flame = (int) (time * FLAMES + index * APART) % EveningPictures.FLAMES;
            pictures.drawTorch(commands, flame, x, y - RAISED * side, TORCH * side);
        }
        y -= FLAME * side;
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        outfits.close();
    }
}
