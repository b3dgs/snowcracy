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
package com.b3dgs.snowcracy.parkview;

import java.util.List;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.isometric.IsometricLight;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.parklife.ParkLife;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlan;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.snowpark.ParkProblem;
import com.b3dgs.snowcracy.snowpark.ParkStatus;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Draws the snowpark: the slope, what stands on it, its riders, and what the player places. Its pictures are made on a
 * worker in the size of the zoom and with the snow of the day.
 */
public final class ParkView // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The seed of what the riders do. */
    private static final long SEED = 1080;
    /** The coordinates of the corners of a feature. */
    private static final int COORDINATES = 8;
    /** The depth from which the park is all white, in centimeters. */
    private static final double DEEP = 30;
    /** The opacity of what is only planned. */
    private static final float PLANNED = 0.6F;
    /** The opacity of what follows the pointer. */
    private static final float GHOST = 0.8F;
    /** The color of what cannot be placed. */
    private static final int BAD = 0xFFFF6A5A;
    /** The ground where something cannot be placed. */
    private static final int BAD_GROUND = 0x90E03020;
    /** The ground where it can. */
    private static final int GOOD_GROUND = 0x9030C060;
    /** The ground of what is only planned. */
    private static final int PLANNED_GROUND = 0x70FFC61E;
    /** The edge of what is selected. */
    private static final int SELECTED = 0xFFFFC61E;
    /** The width of this edge, in cells. */
    private static final double LINE = 0.04;
    /** The color of the sign of a closed feature. */
    private static final int CLOSED = 0xFFD01228;
    /** The bar and the edge of this sign. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The radius of this sign, in cells. */
    private static final double SIGN = 0.2;
    /** Its least radius, in pixels. */
    private static final double SMALL = 9;
    /** The size of its edge. */
    private static final double SIGN_EDGE = 1.2;
    /** Half the width of its bar. */
    private static final double BAR_WIDTH = 0.62;
    /** Half the height of its bar. */
    private static final double BAR_HEIGHT = 0.2;
    /** The height of this sign over the snow, in meters. */
    private static final double HIGH = 3;

    /** The game resources. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Make the pictures. */
    private final Workers workers;
    /** Where the park is in the frame. */
    private final ParkCamera camera = new ParkCamera();
    /** The riders. */
    private final ParkLife life = new ParkLife(SEED);
    /** Draws them. */
    private final RiderPainter riders = new RiderPainter(camera, life);
    /** The light. */
    private final IsometricLight light = new IsometricLight();
    /** The corners of a feature. */
    private final float[] corners = new float[COORDINATES];
    /** The files, <code>null</code> before they are read. */
    private ParkPictures pictures;
    /** The pictures being made, <code>null</code> if there are none. */
    private AsyncHandle<ParkSheet> next;
    /** The pictures, <code>null</code> before the first ones. */
    private ParkSheet sheet;
    /** Their texture. */
    private int texture;
    /** What stands there, <code>null</code> before the first park. */
    private ParkScenery scenery;
    /** The park, <code>null</code> before the first one. */
    private ParkEditor park;
    /** The changes of the park that are shown. */
    private int changes;
    /** The day that is shown. */
    private ParkDay day = ParkDay.NONE;

    /**
     * Create the view.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param workers Make the pictures.
     */
    public ParkView(Resources resources, TextureStore textures, Workers workers)
    {
        super();
        this.resources = resources;
        this.textures = textures;
        this.workers = workers;
    }

    /**
     * Get where the park is in the frame.
     * 
     * @return The camera.
     */
    public ParkCamera getCamera()
    {
        return camera;
    }

    /**
     * Get the riders.
     * 
     * @return The riders.
     */
    public ParkLife getLife()
    {
        return life;
    }

    /**
     * Tell whether there is something to draw.
     * 
     * @return <code>false</code> before the first pictures.
     */
    public boolean isReady()
    {
        return sheet != null;
    }

    /**
     * Take the state of the park.
     * 
     * @param shown The park.
     * @param today What is open in it.
     * @param hour The light of the hour.
     */
    public void update(ParkEditor shown, ParkDay today, Light hour)
    {
        final int snow = (int) Math.ceil(Maths.clamp(today.getDepth() / DEEP, 0, 1) * ParkSheet.SNOWS);
        final int cell = camera.getWanted();
        if (next == null && (sheet == null || sheet.getCell() != cell || sheet.getSnow() != snow))
        {
            next = workers.submit(() -> create(cell, snow), this::take);
        }
        if (park != shown || changes != shown.getChanges())
        {
            park = shown;
            changes = shown.getChanges();
            scenery = new ParkScenery(shown);
        }
        day = today;
        light.set(hour);
    }

    /**
     * Make the pictures, on a worker.
     * 
     * @param cell The width of a cell, in pixels.
     * @param snow The amount of snow.
     * @return The pictures.
     */
    private ParkSheet create(int cell, int snow)
    {
        final Pause pause = new Pause();
        if (pictures == null)
        {
            pictures = new ParkPictures(resources, pause);
        }
        return new ParkSheet(pictures, cell, snow, pause);
    }

    /**
     * Take the pictures once they are made.
     * 
     * @param made The pictures.
     */
    private void take(ParkSheet made)
    {
        release();
        next = null;
        sheet = made;
        final Atlas atlas = made.getAtlas();
        texture = textures.create(atlas.getWidth(), atlas.getHeight(), atlas.getPixels());
        riders.setSheet(made, texture);
        camera.setCell(made.getCell());
    }

    /**
     * Draw the park.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param planning What the player does.
     */
    public void draw(CommandBuffer commands, Shapes shapes, ParkPlanning planning)
    {
        if (sheet == null || scenery == null)
        {
            return;
        }
        drawGround(commands);
        shapes.color(light.getTint()).blend(BlendMode.MULTIPLY);
        shapes.fillRectangle(commands, 0, 0, (float) camera.getFrameWidth(), (float) camera.getFrameHeight());
        shapes.blend(BlendMode.NORMAL);
        drawMarks(commands, shapes, planning);
        final List<ParkScenery.Item> items = scenery.getItems();
        riders.start(light.getTint());
        for (int i = 0; i < items.size(); i++)
        {
            riders.draw(commands, items.get(i).depth());
            draw(commands, items.get(i));
        }
        riders.draw(commands, Integer.MAX_VALUE);
        drawClosed(commands, shapes);
        if (planning.getSelected() != null)
        {
            setCorners(planning.getSelected());
            shapes.color(SELECTED).width((float) Math.max(2.0, LINE * camera.getCell())).polygon(commands, corners);
        }
        if (planning.getGhost() != null)
        {
            drawGhost(commands, planning);
        }
    }

    /**
     * Draw the slope: only the cells in the frame.
     * 
     * @param commands The frame.
     */
    private void drawGround(CommandBuffer commands)
    {
        final int cell = sheet.getCell();
        final int part = cell / ParkCamera.STEP;
        final int left = camera.getX(0, 0);
        final int top = camera.getY(0, 0) - ParkCamera.ROW * part;
        final int half = cell / 2;
        final int last = Math.floorDiv(camera.getFrameWidth() - left, half);
        for (int across = Math.floorDiv(-left, half) - 1; across <= last; across++)
        {
            // The cells of a column of the frame, from top to bottom.
            final int start = top - ParkCamera.ROW * part * across;
            final int step = ParkSheet.HIGH * part;
            final int bottom = Math.floorDiv(camera.getFrameHeight() - start, step);
            for (int tx = Math.floorDiv(-start, step) - 1; tx <= bottom; tx++)
            {
                final Atlas.Region region = sheet.getGround(ParkScenery.getGround(tx, across - tx));
                final int x = left + across * half;
                final int y = start + tx * step;
                commands.add(texture, region.x(), region.y(), region.width(), region.height())
                        .position((float) x, (float) y);
            }
        }
    }

    /**
     * Draw a strip of what stands there.
     * 
     * @param commands The frame.
     * @param item The strip.
     */
    private void draw(CommandBuffer commands, ParkScenery.Item item)
    {
        final Atlas.Region region = sheet.get(item.thing());
        final int half = sheet.getCell() / 2;
        final int x = camera.getX(item.tx(), item.ty()) + item.strip() * half;
        final int y = camera.getY(item.tx() + item.thing().getColumns(), item.ty()) - region.height();
        if (x + half > 0 && x < camera.getFrameWidth() && y + region.height() > 0 && y < camera.getFrameHeight())
        {
            commands.add(texture, region.x() + item.strip() * half, region.y(), half, region.height())
                    .position((float) x, (float) y)
                    .tint(light.getTint())
                    .alpha(item.planned() ? PLANNED : 1);
        }
    }

    /**
     * Draw the ground of what is planned and of what follows the pointer.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param planning What the player does.
     */
    private void drawMarks(CommandBuffer commands, Shapes shapes, ParkPlanning planning)
    {
        final List<Fixture> fixtures = park.getPlan().fixtures();
        for (int i = 0; i < fixtures.size(); i++)
        {
            if (!park.isBuilt(fixtures.get(i)))
            {
                setCorners(fixtures.get(i));
                shapes.color(PLANNED_GROUND).fillPolygon(commands, corners);
            }
        }
        if (planning.getGhost() != null)
        {
            setCorners(planning.getGhost());
            shapes.color(planning.getProblem() == ParkProblem.NONE ? GOOD_GROUND : BAD_GROUND)
                  .fillPolygon(commands, corners);
        }
    }

    /**
     * Draw what follows the pointer.
     * 
     * @param commands The frame.
     * @param planning What the player does.
     */
    private void drawGhost(CommandBuffer commands, ParkPlanning planning)
    {
        final Fixture ghost = planning.getGhost();
        final int color = planning.getProblem() == ParkProblem.NONE ? light.getTint() : BAD;
        drawWhole(commands, Decor.get(ghost.feature()), ghost, color);
        if (ghost.feature().getKind() == Feature.Kind.PIPE)
        {
            drawWhole(commands, Decor.HALFPIPE_FRONT, ghost, color);
        }
    }

    /**
     * Draw a feature at once, over the others.
     * 
     * @param commands The frame.
     * @param thing Its picture.
     * @param fixture The feature.
     * @param color Its tint.
     */
    private void drawWhole(CommandBuffer commands, Decor thing, Fixture fixture, int color)
    {
        final Atlas.Region region = sheet.get(thing);
        final int x = camera.getX(fixture.tx(), fixture.ty());
        final int y = camera.getY(fixture.getEndX(), fixture.ty()) - region.height();
        commands.add(texture, region.x(), region.y(), region.width(), region.height())
                .position((float) x, (float) y)
                .alpha(GHOST)
                .tint(color);
    }

    /**
     * Mark the features that cannot be ridden today for want of snow or because of the wind.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     */
    private void drawClosed(CommandBuffer commands, Shapes shapes)
    {
        final List<Fixture> fixtures = park.getPlan().fixtures();
        for (int i = 0; i < fixtures.size(); i++)
        {
            final ParkStatus status = day.getStatus(fixtures.get(i));
            if (status == ParkStatus.SNOW || status == ParkStatus.WIND)
            {
                final Fixture fixture = fixtures.get(i);
                final double x = fixture.tx() * ParkPlan.CELL;
                final double y = (fixture.ty() + fixture.getEndY()) * ParkPlan.CELL / 2;
                drawSign(commands, shapes, camera.getColumn(x, y), camera.getLine(x, y, HIGH));
            }
        }
    }

    /**
     * Draw the sign of what is closed.
     * 
     * @param commands The frame.
     * @param shapes Draws it.
     * @param x The column of its middle, in pixels.
     * @param y Its line, in pixels.
     */
    private void drawSign(CommandBuffer commands, Shapes shapes, double x, double y)
    {
        final double radius = Math.max(SMALL, SIGN * camera.getCell());
        shapes.color(WHITE).fillCircle(commands, (float) x, (float) y, (float) (radius * SIGN_EDGE));
        shapes.color(CLOSED).fillCircle(commands, (float) x, (float) y, (float) radius);
        shapes.color(WHITE)
              .fillRectangle(commands,
                             (float) (x - BAR_WIDTH * radius),
                             (float) (y - BAR_HEIGHT * radius),
                             (float) (2 * BAR_WIDTH * radius),
                             (float) (2 * BAR_HEIGHT * radius));
    }

    /**
     * Get the corners of a feature.
     * 
     * @param fixture The feature.
     */
    private void setCorners(Fixture fixture)
    {
        for (int i = 0; i < corners.length / 2; i++)
        {
            // The first corner, the next one along the slope, then those across it.
            final int tx = i == 1 || i == 2 ? fixture.getEndX() : fixture.tx();
            final int ty = i >= 2 ? fixture.getEndY() : fixture.ty();
            corners[i * 2] = (float) camera.getX(tx, ty);
            corners[i * 2 + 1] = (float) camera.getY(tx, ty);
        }
    }

    /**
     * Release the pictures shown.
     */
    private void release()
    {
        if (sheet != null)
        {
            textures.release(texture);
            sheet = null;
        }
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        if (next != null)
        {
            next.cancel();
            next = null;
        }
        release();
    }
}
