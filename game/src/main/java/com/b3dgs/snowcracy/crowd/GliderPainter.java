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
package com.b3dgs.snowcracy.crowd;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Draws the cross-country skiers, in the size of the other ones.
 */
public final class GliderPainter
{
    /** The file: an outfit in each row, a pose in each column. */
    private static final ResourceKey FILE = new ResourceKey("images/visitors/nordic.png");
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.of(FILE);
    /** The poses: two halves of a stride to the right, then to the left. */
    private static final int POSES = 4;
    /** The outfits. */
    private static final int OUTFITS = Outfits.ADULTS + Outfits.CHILDREN;

    /** The skiers. */
    private final Gliders skiers = new Gliders();
    /** Their pictures. */
    private final PictureSheet sheet;
    /** Where the one that is drawn is. */
    private final Spot spot = new Spot();

    /**
     * Create the painter.
     * 
     * @param files The files of the pictures, read.
     * @param textures The textures of the renderer.
     */
    public GliderPainter(PictureFiles files, TextureStore textures)
    {
        super();
        sheet = new PictureSheet(files.get(FILE), textures, POSES, OUTFITS);
    }

    /**
     * Get the skiers.
     * 
     * @return The skiers.
     */
    public Gliders getSkiers()
    {
        return skiers;
    }

    /**
     * Draw the skiers.
     * 
     * @param commands The frame.
     * @param camera What is seen of the map.
     * @param view The view of the area.
     */
    public void draw(CommandBuffer commands, MapCamera camera, MapView view)
    {
        if (skiers.getAlpha() > 0 && skiers.count() > 0)
        {
            sheet.setWidth(CrowdPainter.getSide(CrowdPainter.getUnit(camera, view)));
            for (int i = 0; i < skiers.count(); i++)
            {
                skiers.locate(i, spot);
                if (spot.seen)
                {
                    final int pose = (spot.right ? 0 : 2) + (skiers.isFirstHalf(i) ? 0 : 1);
                    sheet.draw(commands,
                               pose,
                               i % OUTFITS,
                               camera.getLeft() + spot.x * camera.getScale(),
                               camera.getTop() + spot.y * camera.getScale(),
                               skiers.getAlpha());
                }
            }
        }
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        sheet.close();
    }
}
