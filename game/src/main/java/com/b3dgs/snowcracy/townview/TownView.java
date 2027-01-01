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

import java.util.List;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGrid;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.IsometricLayout;
import com.b3dgs.lionengine.tilemap.TileLayoutView;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.snowcracy.construction.WorkBar;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.isometric.IsometricLight;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.town.TownPlan;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.town.TownProblem;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.townlife.TownLife;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Draws the town: its ground, what stands on it, the light of the hour, and what the player places. Its pictures are
 * made on a loading worker for each size and each amount of snow, and the last ones stay until the next ones are ready.
 */
public final class TownView // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The name of the pictures of the ground. */
    private static final ResourceKey GROUND_NAME = TownPictures.GROUND_FILE;
    /** The coordinates of the corners of a part of the ground. */
    private static final int COORDINATES = 8;
    /** Spreads the pictures of grass over the columns. */
    private static final int SPREAD_X = 7;
    /** Spreads them over the rows. */
    private static final int SPREAD_Y = 13;
    /** Added to the picture of a road that goes on to the next column. */
    private static final int EAST = 2;
    /** Added when it goes on to the row before. */
    private static final int SOUTH = 4;
    /** Added when it goes on to the column before. */
    private static final int WEST = 8;
    /** The first cell of the ground with a road, before those that join others. */
    private static final int ROAD = 4;
    /** The cell of the ground under a building. */
    private static final int PAVING = 20;
    /** The pictures of grass. */
    private static final int GRASS = 4;
    /** The depth of the snow that covers all, in centimeters. */
    private static final double DEEP = 30;
    /** The opacity of what is only planned. */
    private static final float PLANNED = 0.35F;
    /** The size of a unit of the bar of the works, in cells. */
    private static final double BAR = 0.025;
    /** The opacity of what is at the pointer. */
    private static final float GHOST = 0.8F;
    /** The color of what cannot be placed. */
    private static final int BAD = 0xFFFF6A5A;
    /** The color on the ground under what cannot be placed. */
    private static final int BAD_GROUND = 0x90E03020;
    /** The color on the ground under what can be. */
    private static final int GOOD_GROUND = 0x9030C060;
    /** The color on the ground under what is planned. */
    private static final int PLANNED_GROUND = 0x70FFC61E;
    /** The color around what is selected. */
    private static final int SELECTED = 0xFFFFC61E;
    /** The width of the line around it, in shares of a cell. */
    private static final double LINE = 0.025;

    /** The game resources. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Make the pictures. */
    private final Workers workers;
    /** How it is seen. */
    private final TownCamera camera = new TownCamera();
    /** Draws what lives there. */
    private final LifePainter life = new LifePainter(camera);
    /** The corners of a shape. */
    private final float[] corners = new float[COORDINATES];
    /** The files, <code>null</code> before the first time the town is seen. */
    private TownPictures pictures;
    /** The pictures being made, <code>null</code> for none. */
    private AsyncHandle<TownSheet> next;
    /** The pictures, <code>null</code> before the first ones. */
    private TownSheet sheet;
    /** The texture of the things. */
    private int texture;
    /** The tiles of the ground, <code>null</code> before the first ones. */
    private SheetGroup tiles;
    /** Draws the ground. */
    private TileLayoutView ground;
    /** What stands on it. */
    private TownScenery scenery;
    /** The town shown, <code>null</code> before the first one. */
    private TownEditor town;
    /** Its changes that are shown. */
    private int changes;
    /** The light. */
    private final IsometricLight hour = new IsometricLight();

    /**
     * Create the view.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param workers Make the pictures.
     */
    public TownView(Resources resources, TextureStore textures, Workers workers)
    {
        super();
        this.resources = resources;
        this.textures = textures;
        this.workers = workers;
    }

    /**
     * Get how the town is seen.
     * 
     * @return The camera.
     */
    public TownCamera getCamera()
    {
        return camera;
    }

    /**
     * Tell whether the town can be drawn.
     * 
     * @return <code>false</code> until the first pictures are ready.
     */
    public boolean isReady()
    {
        return sheet != null;
    }

    /**
     * Follow the town.
     * 
     * @param shown The town.
     * @param depth The snow in the streets, in centimeters.
     * @param light The light of the hour.
     */
    public void update(TownEditor shown, double depth, Light light)
    {
        final int snow = (int) Math.ceil(Maths.clamp(depth / DEEP, 0, 1) * TownSheet.SNOWS);
        final int cell = camera.getWanted();
        if (next == null && (sheet == null || sheet.getCell() != cell || sheet.getSnow() != snow))
        {
            next = workers.submit(() -> create(cell, snow), this::take);
        }
        if (sheet != null && (town != shown || changes != shown.getChanges()))
        {
            town = shown;
            place();
        }
        hour.set(light);
    }

    /**
     * Read the moment the town lives.
     * 
     * @return The moment, to be read before the life goes on.
     */
    public Moment getMoment()
    {
        return life.getMoment();
    }

    /**
     * Get who goes through the streets.
     * 
     * @return The life of the town.
     */
    public TownLife getLife()
    {
        return life.getLife();
    }

    /**
     * Make the pictures, on a worker.
     * 
     * @param cell The width of a cell, in pixels.
     * @param snow The amount of snow.
     * @return The pictures.
     */
    private TownSheet create(int cell, int snow)
    {
        final Pause pause = new Pause();
        if (pictures == null)
        {
            pictures = new TownPictures(resources, pause);
        }
        return new TownSheet(pictures, cell, snow, pause);
    }

    /**
     * Take pictures that are ready.
     * 
     * @param made The pictures.
     */
    private void take(TownSheet made)
    {
        release();
        next = null;
        sheet = made;
        texture = textures.create(made.getAtlas().getWidth(), made.getAtlas().getHeight(), made.getAtlas().getPixels());
        life.setSheet(made, texture);
        tiles = new SheetGroup(new ImageCache(resources, textures));
        tiles.add(GROUND_NAME, "town", made.getGround(), new SheetGrid(made.getCell(), made.getCell() / 2));
        camera.setCell(made.getCell());
        if (town != null)
        {
            place();
        }
    }

    /**
     * Put the town on its ground.
     */
    private void place()
    {
        changes = town.getChanges();
        scenery = new TownScenery(town);
        final int size = TownGround.SIZE;
        final TileMap map = new TileMap(tiles, GROUND_NAME, size, size);
        final TownPlan plan = town.getPlan();
        for (int i = 0; i < size * size; i++)
        {
            map.set(i % size, i / size, getTile(plan, i % size, i / size));
        }
        ground = new TileLayoutView(map, new IsometricLayout(size, size, sheet.getCell(), sheet.getCell() / 2));
    }

    /**
     * Get the picture of the ground on a cell.
     * 
     * @param plan The town.
     * @param tx The column.
     * @param ty The row.
     * @return The index of the picture.
     */
    private static int getTile(TownPlan plan, int tx, int ty)
    {
        if (plan.isRoad(tx, ty))
        {
            // The road of the valley goes on out of the ground.
            final boolean before = ty == 0 || plan.isRoad(tx, ty - 1);
            final boolean after = ty == TownGround.SIZE - 1 || plan.isRoad(tx, ty + 1);
            final int along = (after ? 1 : 0) + (before ? SOUTH : 0);
            return ROAD + along + (plan.isRoad(tx + 1, ty) ? EAST : 0) + (plan.isRoad(tx - 1, ty) ? WEST : 0);
        }
        return plan.isFree(tx, ty) ? (tx * SPREAD_X + ty * SPREAD_Y + tx * ty) % GRASS : PAVING;
    }

    /**
     * Draw the town.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param planning What the player does.
     */
    public void draw(CommandBuffer commands, Shapes shapes, TownPlanning planning)
    {
        if (ground == null)
        {
            return;
        }
        drawGround(commands);
        shapes.color(hour.getTint()).blend(BlendMode.MULTIPLY);
        shapes.fillRectangle(commands, 0, 0, (float) camera.getFrameWidth(), (float) camera.getFrameHeight());
        shapes.blend(BlendMode.NORMAL);
        drawPlanned(commands, shapes);
        drawDraft(commands, shapes, planning);
        final List<TownScenery.Item> items = scenery.getItems();
        life.start(town, hour.getTint(), hour.getLamps());
        for (int i = 0; i < items.size(); i++)
        {
            life.draw(commands, items.get(i).depth());
            draw(commands, items.get(i));
        }
        life.drawAir(commands, town);
        drawWorks(commands, shapes);
        drawSelected(commands, shapes, planning);
        drawGhost(commands, planning);
    }

    /**
     * Draw the ground.
     * 
     * @param commands The frame.
     */
    private void drawGround(CommandBuffer commands)
    {
        final int size = TownGround.SIZE;
        final int bottom = camera.getY(size);
        ground.render(commands,
                      -camera.getX(0),
                      bottom - camera.getFrameHeight(),
                      camera.getFrameWidth(),
                      camera.getFrameHeight());
    }

    /**
     * Draw a thing or a part of it, if it is in the frame.
     * 
     * @param commands The frame.
     * @param item The thing.
     */
    private void draw(CommandBuffer commands, TownScenery.Item item)
    {
        final Atlas.Region region = sheet.getThing(item.thing());
        if (item.share() < 1)
        {
            // It grows from the ground.
            final int walls = (int) Math.round(region.height() * item.share());
            drawPart(commands, item, region, 0, region.height() - walls, PLANNED);
            drawPart(commands, item, region, region.height() - walls, walls, 1);
        }
        else if (draw(commands, item, region))
        {
            commands.tint(hour.getTint()).alpha(1);
            final Atlas.Region lights = sheet.getLights(item.thing());
            if (hour.getLamps() > 0 && lights != null && draw(commands, item, lights))
            {
                commands.alpha((float) life.getLamps(item));
            }
        }
    }

    /**
     * Draw some lines of the picture of a building.
     * 
     * @param commands The frame.
     * @param item The building, or a part of it.
     * @param region Its picture.
     * @param from The first line.
     * @param lines The count of lines.
     * @param alpha How much it hides what is behind, from 0 to 1.
     */
    private void drawPart(CommandBuffer commands,
                          TownScenery.Item item,
                          Atlas.Region region,
                          int from,
                          int lines,
                          float alpha)
    {
        if (lines > 0 && draw(commands, item, region, from, lines))
        {
            commands.tint(hour.getTint()).alpha(alpha);
        }
    }

    /**
     * Draw a picture at the place of a thing.
     * 
     * @param commands The frame.
     * @param item The thing.
     * @param region Its picture.
     * @return <code>true</code> if it is in the frame.
     */
    private boolean draw(CommandBuffer commands, TownScenery.Item item, Atlas.Region region)
    {
        return draw(commands, item, region, 0, region.height());
    }

    /**
     * Draw some lines of a picture at the place of a thing.
     * 
     * @param commands The frame.
     * @param item The thing.
     * @param region Its picture.
     * @param from The first line.
     * @param lines The count of lines.
     * @return <code>true</code> if it is in the frame.
     */
    private boolean draw(CommandBuffer commands, TownScenery.Item item, Atlas.Region region, int from, int lines)
    {
        final boolean whole = item.strip() == TownScenery.WHOLE;
        final int half = sheet.getCell() / 2;
        final int width = whole ? region.width() : half;
        final int x = camera.getX(item.across());
        final int y = camera.getY(item.down()) - region.height() + from;
        final boolean seen = x + width > 0 && x < camera.getFrameWidth()
                             && y + lines > 0 && y < camera.getFrameHeight();
        if (seen)
        {
            commands.add(texture, region.x() + (whole ? 0 : item.strip() * half), region.y() + from, width, lines)
                    .position((float) x, (float) y);
        }
        return seen;
    }

    /**
     * Mark what is only planned on the ground.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     */
    private void drawPlanned(CommandBuffer commands, Shapes shapes)
    {
        final List<Structure> structures = town.getPlan().getStructures();
        for (int i = 0; i < structures.size(); i++)
        {
            if (!town.isBuilt(structures.get(i)))
            {
                fill(commands, shapes, structures.get(i), PLANNED_GROUND);
            }
        }
        final List<Cell> roads = town.getPlannedRoads();
        for (int i = 0; i < roads.size(); i++)
        {
            fill(commands, shapes, roads.get(i), PLANNED_GROUND);
        }
    }

    /**
     * Draw the bars of the works over the buildings that are not finished.
     * 
     * @param commands The frame.
     * @param shapes Draws the bars.
     */
    private void drawWorks(CommandBuffer commands, Shapes shapes)
    {
        final double unit = Math.max(1, BAR * camera.getCell());
        final List<Structure> structures = town.getPlan().getStructures();
        for (int i = 0; i < structures.size(); i++)
        {
            final Structure structure = structures.get(i);
            if (!town.isBuilt(structure))
            {
                final int across = structure.tx() + structure.ty();
                final StructureType type = structure.type();
                final int height = sheet.getThing(type.ordinal()).height();
                WorkBar.draw(commands,
                             shapes,
                             (camera.getX(across) + camera.getX(across + type.getWidth() + type.getHeight())) / 2.0,
                             camera.getY(structure.tx() + type.getWidth() - structure.ty()) - (double) height,
                             unit,
                             town.getProgress(structure).getShare());
            }
        }
    }

    /**
     * Mark what is at the pointer on the ground.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param planning What the player does.
     */
    private void drawDraft(CommandBuffer commands, Shapes shapes, TownPlanning planning)
    {
        final int color = planning.getProblem() == TownProblem.NONE ? GOOD_GROUND : BAD_GROUND;
        if (planning.getGhost() != null)
        {
            fill(commands, shapes, planning.getGhost(), color);
        }
        if (planning.getDraft() != null)
        {
            final List<Cell> cells = planning.getDraft().cells();
            for (int i = 0; i < cells.size(); i++)
            {
                fill(commands, shapes, cells.get(i), color);
            }
        }
    }

    /**
     * Draw the building at the pointer, over all the others.
     * 
     * @param commands The frame.
     * @param planning What the player does.
     */
    private void drawGhost(CommandBuffer commands, TownPlanning planning)
    {
        final Structure ghost = planning.getGhost();
        if (ghost != null)
        {
            final Atlas.Region region = sheet.getThing(ghost.type().ordinal());
            final int x = camera.getX(ghost.tx() + ghost.ty());
            final int y = camera.getY(ghost.tx() + ghost.type().getWidth() - ghost.ty()) - region.height();
            commands.add(texture, region.x(), region.y(), region.width(), region.height())
                    .position((float) x, (float) y)
                    .alpha(GHOST)
                    .tint(planning.getProblem() == TownProblem.NONE ? hour.getTint() : BAD);
        }
    }

    /**
     * Draw a line around what is selected.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param planning What the player does.
     */
    private void drawSelected(CommandBuffer commands, Shapes shapes, TownPlanning planning)
    {
        final Cell cell = planning.getSelected();
        if (cell != null)
        {
            final Structure structure = planning.getSelectedStructure();
            if (structure == null)
            {
                setCorners(cell.tx(), cell.ty(), 1, 1);
            }
            else
            {
                setCorners(structure);
            }
            shapes.color(SELECTED).width((float) Math.max(2.0, LINE * camera.getCell())).polygon(commands, corners);
        }
    }

    /**
     * Mark the ground under a building.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param structure The building.
     * @param color The color.
     */
    private void fill(CommandBuffer commands, Shapes shapes, Structure structure, int color)
    {
        setCorners(structure);
        shapes.color(color).fillPolygon(commands, corners);
    }

    /**
     * Mark a cell of the ground.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks.
     * @param cell The cell.
     * @param color The color.
     */
    private void fill(CommandBuffer commands, Shapes shapes, Cell cell, int color)
    {
        setCorners(cell.tx(), cell.ty(), 1, 1);
        shapes.color(color).fillPolygon(commands, corners);
    }

    /**
     * Take the corners of a building on the ground.
     * 
     * @param structure The building.
     */
    private void setCorners(Structure structure)
    {
        setCorners(structure.tx(), structure.ty(), structure.type().getWidth(), structure.type().getHeight());
    }

    /**
     * Take the corners of a part of the ground: the left one, the nearest one, the right one and the farthest one.
     * 
     * @param tx The first column.
     * @param ty The first row.
     * @param columns The columns.
     * @param rows The rows.
     */
    private void setCorners(int tx, int ty, int columns, int rows)
    {
        for (int i = 0; i < corners.length / 2; i++)
        {
            // The first corner, the next ones along the columns, then along the rows.
            final int x = tx + (i == 1 || i == 2 ? columns : 0);
            final int y = ty + (i >= 2 ? rows : 0);
            corners[i * 2] = (float) camera.getX(x + y);
            corners[i * 2 + 1] = (float) camera.getY(x - y);
        }
    }

    /**
     * Release the textures.
     */
    private void release()
    {
        if (sheet != null)
        {
            textures.release(texture);
            tiles.release();
            sheet = null;
            ground = null;
        }
    }

    /**
     * Forget everything: the pictures are made again if the town is seen again.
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
