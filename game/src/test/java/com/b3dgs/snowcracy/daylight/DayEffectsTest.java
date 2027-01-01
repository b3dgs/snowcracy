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
package com.b3dgs.snowcracy.daylight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test {@link DayEffects}.
 */
final class DayEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** What is passed of a day at the start of the night. */
    private static final double NIGHT = 0.7;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The camera. */
    private final MapCamera camera = new MapCamera();
    /** The ground. */
    private final Elevations ground = TestArea.open(TestArea.create(Start.EMPTY), WIDTH, HEIGHT).createElevations();

    /**
     * Create the test.
     */
    DayEffectsTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
    }

    /**
     * Draw the hour.
     * 
     * @param effects The effects.
     * @return The frame.
     */
    private static CommandBuffer draw(DayEffects effects)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8);
        effects.draw(commands);
        return commands;
    }

    /**
     * Test that the light then the sky are drawn over all the map, and released with it.
     */
    @Test
    void testDraw()
    {
        final DayEffects effects = new DayEffects(renderer, camera);
        assertEquals(0, draw(effects).size());
        effects.open(ground, Exposure.EAST, 320);
        final CommandBuffer drawn = draw(effects);
        assertEquals(2, drawn.size());
        final RenderCommand command = new RenderCommand();
        for (int i = 0; i < 2; i++)
        {
            drawn.read(i, command);
            assertEquals(i == 0 ? BlendMode.MULTIPLY : BlendMode.NORMAL, command.getBlend());
            assertEquals(WIDTH, command.getSourceWidth() * command.getScaleX(), 2);
            assertEquals(HEIGHT, command.getSourceHeight() * command.getScaleY(), 2);
        }
        effects.close();
        assertFalse(renderer.isAlive(command.getTexture()));
        assertEquals(0, draw(effects).size());
    }

    /**
     * Test that the night is clearer while the player places something, also when the time is stopped.
     */
    @Test
    void testFaint()
    {
        final DayEffects effects = new DayEffects(renderer, camera);
        effects.open(ground, Exposure.EAST, 320 + NIGHT);
        final double night = effects.getLight().getLit(0);
        assertTrue(night < 0.6);
        effects.setFaint(true);
        for (int i = 0; i < 120; i++)
        {
            effects.update(1.0 / 60, 320 + NIGHT, 0, false);
        }
        assertEquals(1 - (1 - night) * DayEffects.FAINT, effects.getLight().getLit(0), 0.01);
    }

    /**
     * Test that a renderer without the shaders keeps the painted map.
     */
    @Test
    void testWithoutShader()
    {
        final RecordingBackend simple = new RecordingBackend();
        final LightShader light = new LightShader();
        final SkyShader sky = new SkyShader();
        simple.refuseShader(light);
        simple.refuseShader(sky);
        final DayEffects effects = new DayEffects(simple, camera, light, sky);
        effects.open(ground, Exposure.EAST, 320 + NIGHT);
        assertEquals(0, draw(effects).size());
    }

    /**
     * Test that the horizon is behind the ranges and that the places of the sky stay in the picture.
     */
    @Test
    void testLine()
    {
        assertEquals(SkyLayer.HORIZON, SkyLayer.getLine(0));
        assertTrue(SkyLayer.getLine(20) < SkyLayer.getLine(10));
        assertTrue(SkyLayer.getLine(90) > 0);
        assertTrue(SkyLayer.getLine(-1) > SkyLayer.HORIZON);
    }
}
