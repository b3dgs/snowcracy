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
package com.b3dgs.snowcracy.townview;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.townlife.Agenda;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.townlife.TownLife;

/**
 * Draws those who are alive between the buildings, then the smoke and the birds over the town, and tells which lights
 * are lit.
 */
final class LifePainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape and the pace of the smoke, of the birds and of the lights)
    /** The puffs of a chimney. */
    private static final int PUFFS = 5;
    /** The puffs in a second, for one of them. */
    private static final double PUFFING = 0.14;
    /** How high they go, in meters. */
    private static final double RISE = 8;
    /** How far the wind takes them, in meters along the columns and the rows. */
    private static final double DRIFT = 3.5;
    /** The size of a new puff. */
    private static final double SMALL = 0.22;
    /** What is added to it at the end. */
    private static final double GROWTH = 0.95;
    /** How long it stays thick. */
    private static final double DENSITY = 1.8;
    /** The part of the light it gives back: it is seen over the snow. */
    private static final double GREY = 0.72;
    /** The temperature under which the houses are heated, in degrees Celsius. */
    private static final double COLD = 11;
    /** The part of the chimneys that smoke. */
    private static final double SMOKING = 0.7;
    /** The birds of the flock. */
    private static final int FLOCK = 9;
    /** The turns of the flock in a second. */
    private static final double CIRCLING = 0.045;
    /** How far from the middle it flies, in half cells. */
    private static final double CIRCLE = 6;
    /** How far from each other they fly, in half cells. */
    private static final double APART = 0.9;
    /** The turns of the middle of the flock in a second. */
    private static final double ROAMING = 0.006;
    /** The beats of the wings in a second. */
    private static final double BEATS = 7;
    /** The first and the last hour of the birds. */
    private static final double MORNING = 8;
    /** The last hour of the birds. */
    private static final double EVENING = 17;
    /** The flashes of the plough in a second. */
    private static final double FLASHES = 1.4;
    /** The part of the time it is lit. */
    private static final double LIT = 0.55;
    /** The light left in a house where all sleep. */
    private static final double ASLEEP = 0.22;
    /** How fast a house goes dark when its hour comes. */
    private static final double SHARPNESS = 8;
    /** The meters of a pixel at the full size, upward. */
    private static final double UPWARD = 11.76;
    /** The height of the beacon of the plough, in meters. */
    private static final double BEACON = 3;
    /** The half cells of the ground in the height of a cell. */
    private static final double QUARTER = 4;
    /** Spreads the numbers of the chimneys. */
    private static final int SPREAD = 37;
    /** The bits of a channel of a color. */
    private static final int CHANNEL = 8;
    /** The place of the opacity in a color. */
    private static final int OPAQUE = 24;
    /** The largest value of a channel. */
    private static final int MOST = 0xFF;
    /** The values of the number of a house. */
    private static final int HOUSES = 100;
    // CHECKSTYLE ON: MagicNumber

    /** Who goes through the streets. */
    private final TownLife life = new TownLife();
    /** The moment. */
    private final Moment moment = new Moment();
    /** All those who are seen. */
    private final LifeStage stage = new LifeStage();
    /** The pictures. */
    private TownSheet sheet;
    /** The texture of the pictures. */
    private int texture;
    /** How the town is seen. */
    private final TownCamera camera;
    /** The light on the things. */
    private int tint;
    /** The light on the smoke. */
    private int smoke;
    /** How much the lamps are lit, from 0 to 1. */
    private double lamps;
    /** The next figure to draw. */
    private int next;

    /**
     * Create the painter.
     * 
     * @param camera How the town is seen.
     */
    LifePainter(TownCamera camera)
    {
        super();
        this.camera = camera;
    }

    /**
     * Get the moment.
     * 
     * @return The moment, to be read before each update.
     */
    Moment getMoment()
    {
        return moment;
    }

    /**
     * Get who goes through the streets.
     * 
     * @return The life.
     */
    TownLife getLife()
    {
        return life;
    }

    /**
     * Take the pictures.
     * 
     * @param made The pictures.
     * @param handle Their texture.
     */
    void setSheet(TownSheet made, int handle)
    {
        sheet = made;
        texture = handle;
    }

    /**
     * Start a frame.
     * 
     * @param town The town.
     * @param color The light on the things.
     * @param lit How much the lamps are lit, from 0 to 1.
     */
    void start(TownEditor town, int color, double lit)
    {
        tint = color;
        smoke = MOST << OPAQUE;
        for (int shift = 0; shift < OPAQUE; shift += CHANNEL)
        {
            smoke |= (int) ((color >> shift & MOST) * GREY) << shift;
        }
        lamps = lit;
        next = 0;
        stage.collect(town, life, moment);
    }

    /**
     * Get how much the lights of a building are lit: those of the houses go out one after the other.
     * 
     * @param item A part of the building.
     * @return From 0 to 1.
     */
    double getLamps(TownScenery.Item item)
    {
        if (item.thing() >= StructureType.RESTAURANT.ordinal())
        {
            return lamps;
        }
        final long house = item.across() - item.strip() + (long) item.down() * TownGround.SIZE;
        final double chance = (double) Math.floorMod((int) RandomSource.mix64(house), HOUSES) / HOUSES;
        final double last = chance * (1 - 1 / SHARPNESS);
        final double lit = Maths.clamp((Agenda.getAwake(moment) - last) * SHARPNESS, 0, 1);
        return lamps * Maths.mix(ASLEEP, 1, lit);
    }

    /**
     * Draw those who are farther than something.
     * 
     * @param commands The frame.
     * @param depth The depth of the cell of the thing.
     */
    void draw(CommandBuffer commands, int depth)
    {
        while (next < stage.getCount() && stage.get(next).getDepth() < depth)
        {
            draw(commands, stage.get(next));
            next++;
        }
    }

    /**
     * Draw somebody or something.
     * 
     * @param commands The frame.
     * @param figure The figure.
     */
    private void draw(CommandBuffer commands, Figure figure)
    {
        final boolean lit = lamps > 0 && figure.getLights() >= 0;
        final double frontX = figure.getX() + figure.getLightX();
        final double frontY = figure.getY() + figure.getLightY();
        final float glow = (float) (lamps * figure.getAlpha());
        if (lit)
        {
            draw(commands, LifePictures.BEAMS + figure.getLights(), frontX, frontY, 0, glow);
        }
        if (draw(commands, figure.getFrame(), figure.getX(), figure.getY(), 0, figure.getAlpha()))
        {
            commands.tint(tint);
        }
        if (lit)
        {
            draw(commands,
                 LifePictures.TAILS + figure.getLights(),
                 figure.getX() - figure.getLightX(),
                 figure.getY() - figure.getLightY(),
                 0,
                 glow);
        }
        final double flash = life.getClock() * FLASHES;
        if (figure.isBeacon() && flash - Math.floor(flash) < LIT)
        {
            draw(commands, LifePictures.BEACON, figure.getX(), figure.getY(), BEACON, figure.getAlpha());
        }
    }

    /**
     * Draw a picture at a place, if it is in the frame.
     * 
     * @param commands The frame.
     * @param picture The index of the picture.
     * @param x The column, in cells.
     * @param y The row, in cells.
     * @param high The height over the ground, in meters.
     * @param alpha How opaque it is, from 0 to 1.
     * @return <code>true</code> if it is in the frame.
     */
    private boolean draw(CommandBuffer commands, int picture, double x, double y, double high, float alpha)
    {
        final Atlas.Region region = sheet.getFrame(picture);
        final double left = Math.rint(getColumn(x, y)) + sheet.getLeft(picture);
        final double top = Math.rint(getLine(x, y, high)) + sheet.getTop(picture);
        final boolean seen = isSeen(left, top, region);
        if (seen)
        {
            commands.add(texture, region.x(), region.y(), region.width(), region.height())
                    .position((float) left, (float) top)
                    .alpha(alpha);
        }
        return seen;
    }

    /**
     * Tell whether a picture is in the frame.
     * 
     * @param left Its first column, in pixels.
     * @param top Its first line, in pixels.
     * @param region The picture.
     * @return <code>true</code> if a part of it is.
     */
    private boolean isSeen(double left, double top, Atlas.Region region)
    {
        return left + region.width() > 0 && left < camera.getFrameWidth()
               && top + region.height() > 0 && top < camera.getFrameHeight();
    }

    /**
     * Get the column of a place in the frame.
     * 
     * @param x The column, in cells.
     * @param y The row, in cells.
     * @return The column, in pixels.
     */
    private double getColumn(double x, double y)
    {
        return camera.getX(0) + (x + y) * camera.getCell() / 2;
    }

    /**
     * Get the line of a place in the frame.
     * 
     * @param x The column, in cells.
     * @param y The row, in cells.
     * @param high The height over the ground, in meters.
     * @return The line, in pixels.
     */
    private double getLine(double x, double y, double high)
    {
        return camera.getY(0) + (x - y) * camera.getCell() / QUARTER
               - high * UPWARD * camera.getCell() / TownCamera.FULL;
    }

    /**
     * Draw what is over the town: the smoke, then the birds.
     * 
     * @param commands The frame.
     * @param town The town.
     */
    void drawAir(CommandBuffer commands, TownEditor town)
    {
        draw(commands, Integer.MAX_VALUE);
        for (int i = 0; i < town.getPlan().getStructures().size(); i++)
        {
            final Structure structure = town.getPlan().getStructures().get(i);
            if (town.isBuilt(structure))
            {
                drawSmoke(commands, structure, i);
            }
        }
        final boolean day = moment.getHour() >= MORNING && moment.getHour() < EVENING && lamps <= 0;
        if (day && !moment.isRain() && !moment.isSnowfall())
        {
            drawBirds(commands, town.getGround().getRoad());
        }
    }

    /**
     * Draw the smoke of a building.
     * 
     * @param commands The frame.
     * @param structure The building.
     * @param index Its index.
     */
    private void drawSmoke(CommandBuffer commands, Structure structure, int index)
    {
        final Chimney[] chimneys = Chimney.get(structure.type());
        for (int i = 0; i < chimneys.length * PUFFS; i++)
        {
            final Chimney chimney = chimneys[i / PUFFS];
            final int number = (index * chimneys.length + i / PUFFS) * SPREAD;
            if (chimney.steam() || moment.getTemperature() < COLD && number % HOUSES < SMOKING * HOUSES)
            {
                final double time = life.getClock() * PUFFING + (double) (number % HOUSES) / HOUSES
                                    + (double) (i % PUFFS) / PUFFS;
                drawPuff(commands, structure, chimney, time - Math.floor(time));
            }
        }
    }

    /**
     * Draw a puff of smoke.
     * 
     * @param commands The frame.
     * @param structure The building.
     * @param chimney Where it comes from.
     * @param age The part of its life passed, from 0 to 1.
     */
    private void drawPuff(CommandBuffer commands, Structure structure, Chimney chimney, double age)
    {
        final double away = DRIFT * age * age;
        final double x = structure.tx() + (chimney.x() + away) / Corner.CELL;
        final double y = structure.ty() + (chimney.y() + away) / Corner.CELL;
        final double scale = SMALL + GROWTH * age;
        final Atlas.Region region = sheet.getFrame(LifePictures.SMOKE);
        final double left = getColumn(x, y) - region.width() * scale / 2;
        final double top = getLine(x, y, chimney.z() + RISE * age) - region.height() * scale / 2;
        if (isSeen(left, top, region))
        {
            commands.add(texture, region.x(), region.y(), region.width(), region.height())
                    .position((float) left, (float) top)
                    .scale((float) scale, (float) scale)
                    .tint(smoke)
                    .alpha((float) Math.min(1, Math.min(age * SHARPNESS, DENSITY * (1 - age))));
        }
    }

    /**
     * Draw the flock of birds.
     * 
     * @param commands The frame.
     * @param road The column of the road of the valley, near the middle of the town.
     */
    private void drawBirds(CommandBuffer commands, int road)
    {
        final double clock = life.getClock();
        final double roaming = 2 * Math.PI * ROAMING * clock;
        final double middleX = road + CIRCLE * Maths.cos(roaming);
        final double middleY = TownGround.SIZE / 2.0 + CIRCLE * Maths.sin(roaming);
        for (int i = 0; i < FLOCK; i++)
        {
            final double angle = 2 * Math.PI * CIRCLING * clock + i * APART / CIRCLE * 2;
            final double radius = CIRCLE / 2 + APART * Maths.sin(clock + i * i);
            final int beat = (int) (clock * BEATS + i * i) % LifePictures.STEPS;
            if (draw(commands,
                     LifePictures.BIRDS + beat,
                     middleX + radius * Maths.cos(angle),
                     middleY + radius * Maths.sin(angle),
                     RISE * 2 + i % 2,
                     1))
            {
                commands.tint(tint);
            }
        }
    }
}
