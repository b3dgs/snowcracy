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
package com.b3dgs.snowcracy.viewer;

import com.b3dgs.lionengine.render.CustomShader;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Mixes the four nearest pixels of a picture drawn at another size. Without it, as on the display without a graphics
 * card, the picture is drawn with the nearest one.
 */
public final class SmoothShader implements CustomShader
{
    /** The file of the shader. */
    private static final ResourceKey FILE = new ResourceKey("shaders/smooth.frag");

    /**
     * Create the material of the pictures drawn with the shader.
     * 
     * @param renderer The renderer, which takes the shader.
     * @return The material.
     */
    public static Material createMaterial(RenderBackend renderer)
    {
        final SmoothShader shader = new SmoothShader();
        renderer.registerShader(shader);
        return new Material(shader);
    }

    /**
     * Create the shader.
     */
    private SmoothShader()
    {
        super();
    }

    @Override
    public ResourceKey getFragmentShader()
    {
        return FILE;
    }
}
