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
package com.b3dgs.snowcracy.atmosphere;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link WeatherEffects}.
 */
final class WeatherEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;
    /** The height of the pictures of the flakes. */
    private static final int FLAKE = 64;
    /** The height of the pictures of the drops and of the gusts. */
    private static final int LONG = 128;
    /** The width of the picture of a drop. */
    private static final int DROP = 32;
    /** A fine day with some wind. */
    private static final Weather FINE = Days.create(Sky.CLEAR, 5, 0, 20);
    /** A day of storm, where it snows everywhere. */
    private static final Weather STORM = Days.create(Sky.STORM, 0, 20, 80);

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The camera. */
    private final MapCamera camera = new MapCamera();
    /** The ground. */
    private final Elevations ground = TestArea.open(TestArea.create(Start.EMPTY), WIDTH, HEIGHT).createElevations();
    /** The pictures. */
    private final WeatherImages images = WeatherImages.read(Game.createResources(), Pause.NONE);
    /** The effects. */
    private final WeatherEffects effects = new WeatherEffects(images, renderer, camera, new Light());

    /**
     * Create the test.
     */
    WeatherEffectsTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
        effects.setFrame(WIDTH, HEIGHT);
    }

    /**
     * Show a weather for a time.
     * 
     * @param weather The weather.
     * @param faint Whether the player places something.
     * @param steps The number of steps.
     */
    private void show(Weather weather, boolean faint, int steps)
    {
        effects.setFaint(faint);
        for (int i = 0; i < steps; i++)
        {
            effects.update(STEP, weather);
        }
    }

    /**
     * Get what is drawn in front of the map.
     * 
     * @return The pictures.
     */
    private List<RenderCommand> drawFall()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, FLAKE);
        effects.drawFall(commands, 1);
        return read(commands);
    }

    /**
     * Get what is drawn on the mountain.
     * 
     * @return The pictures.
     */
    private List<RenderCommand> drawFog()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, FLAKE);
        effects.drawFog(commands);
        return read(commands);
    }

    /**
     * Read a frame.
     * 
     * @param commands The frame.
     * @return The pictures.
     */
    private List<RenderCommand> read(CommandBuffer commands)
    {
        final List<RenderCommand> drawn = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++)
        {
            final RenderCommand command = new RenderCommand();
            commands.read(i, command);
            assertTrue(renderer.isAlive(command.getTexture()));
            drawn.add(command);
        }
        return drawn;
    }

    /**
     * Test that a fine day shows nothing.
     */
    @Test
    void testFine()
    {
        effects.open(ground, FINE);
        show(FINE, false, 60);
        assertEquals(0, effects.getCount());
        assertTrue(drawFog().isEmpty());
        assertTrue(drawFall().isEmpty());
    }

    /**
     * Test that a storm has clouds over all the map, snow and gusts, that it fades while the player places something, and
     * that the fine weather comes back.
     */
    @Test
    void testStorm()
    {
        effects.open(ground, STORM);
        show(STORM, false, 120);
        final List<RenderCommand> fog = drawFog();
        assertEquals(1, fog.size());
        assertEquals(WIDTH, fog.get(0).getSourceWidth() * fog.get(0).getScaleX(), 2);
        final List<RenderCommand> drawn = drawFall();
        assertTrue(drawn.stream().filter(command -> command.getSourceHeight() == FLAKE).count() > 200);
        assertTrue(drawn.stream().anyMatch(command -> command.getSourceHeight() == LONG));
        assertTrue(drawn.stream().noneMatch(command -> command.getSourceWidth() == DROP), "It is too cold for rain");

        final double opacity = getOpacity(drawn);
        show(STORM, true, 120);
        assertEquals(opacity * WeatherEffects.FAINT, getOpacity(drawFall()), 0.01);

        show(FINE, false, 1200);
        assertTrue(drawFog().isEmpty());
        assertTrue(drawFall().isEmpty());
    }

    /**
     * Get how opaque the flakes are.
     * 
     * @param drawn What is drawn.
     * @return The highest opacity.
     */
    private static double getOpacity(List<RenderCommand> drawn)
    {
        return drawn.stream()
                    .filter(command -> command.getSourceHeight() == FLAKE)
                    .mapToDouble(RenderCommand::getAlpha)
                    .max()
                    .orElse(0);
    }

    /**
     * Test that it rains in the valley and snows on the summits on the same day.
     */
    @Test
    void testRain()
    {
        final double middle = TestArea.TERRAIN.getBase() + TestArea.TERRAIN.getRise() / 2;
        final Weather mild = Days.create(Sky.WET, 6 * middle / 1000 + 1, 12, 30);
        effects.open(ground, mild);
        show(mild, false, 60);
        final List<RenderCommand> drawn = drawFall();
        assertTrue(drawn.stream()
                        .filter(command -> command.getSourceWidth() == DROP && command.getY() > HEIGHT * 0.9)
                        .count() > 5);
        assertTrue(drawn.stream()
                        .noneMatch(command -> command.getSourceHeight() == FLAKE && command.getY() > HEIGHT * 0.9));
        assertTrue(drawn.stream()
                        .filter(command -> command.getSourceHeight() == FLAKE && command.getY() < HEIGHT * 0.05)
                        .count() > 5);
        assertTrue(drawn.stream()
                        .filter(command -> command.getSourceWidth() == DROP)
                        .allMatch(command -> command.getRotation() > 0),
                   "The wind goes to the right");
    }

    /**
     * Test that the flakes keep their size and their number when the map is closer, and follow it when it is dragged.
     */
    @Test
    void testZoom()
    {
        effects.open(ground, STORM);
        show(STORM, false, 60);
        final int count = effects.getCount();
        final float size = getSize();
        camera.zoom(4, WIDTH / 2.0, HEIGHT / 2.0);
        for (int i = 0; i < 120; i++)
        {
            camera.update(STEP);
            effects.update(STEP, STORM);
        }
        assertEquals(count, effects.getCount(), count * 0.15);
        assertEquals(size, getSize());

        camera.drag(100, 50);
        final float x = drawFall().get(0).getX();
        effects.update(1.0E-6, STORM);
        assertEquals(x + 100, drawFall().get(0).getX(), 1);
    }

    /**
     * Get the size of the largest flake.
     * 
     * @return The size.
     */
    private float getSize()
    {
        float size = 0;
        for (final RenderCommand command : drawFall())
        {
            if (command.getSourceHeight() == FLAKE)
            {
                size = Math.max(size, command.getScaleX());
            }
        }
        return Math.round(size * 10) / 10F;
    }

    /**
     * Test that the textures are released, and that nothing is drawn without a map.
     */
    @Test
    void testClose()
    {
        effects.open(ground, STORM);
        show(STORM, false, 10);
        final List<RenderCommand> drawn = new ArrayList<>(drawFog());
        final int fog = drawn.get(0).getTexture();
        drawn.addAll(drawFall());
        effects.close();
        assertFalse(renderer.isAlive(fog));
        assertTrue(drawFog().isEmpty());
        effects.release();
        drawn.forEach(command -> assertFalse(renderer.isAlive(command.getTexture())));
    }

    /**
     * Test that a renderer without the shader shows no fog rather than the picture of the altitudes.
     */
    @Test
    void testWithoutShader()
    {
        final FogShader shader = new FogShader();
        renderer.refuseShader(shader);
        final WeatherPicture clouds = WeatherPicture.of(renderer.getTextureStore(), images.fog());
        final FogLayer fog = new FogLayer(renderer, clouds, shader);
        fog.open(ground, camera);
        final Air air = new Air();
        air.setWeather(STORM);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, FLAKE);
        fog.draw(commands, air, new Light(), 1);
        assertEquals(0, commands.size());
        fog.release();
        assertFalse(renderer.isAlive(clouds.texture()));
    }

    /**
     * Get what is drawn of the fog in front of the runs.
     * 
     * @return The commands.
     */
    private List<RenderCommand> drawVeil()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, FLAKE);
        effects.drawVeil(commands);
        return read(commands);
    }

    /**
     * Test that the strokes of the wind are only where it blows.
     */
    @Test
    void testWindByHeight()
    {
        final double base = ground.getBase();
        final double top = ground.getTop();
        // 33 km/h in the middle: nothing is seen under it.
        final double middle = (base + top) / 2;
        final Weather windy = Days.create(Sky.CLEAR, 0, 0, 33 * 30 / Days.create(Sky.CLEAR, 0, 0, 30).getGusts(middle));
        effects.open(ground, windy);
        int count = 0;
        for (int i = 0; i < 20; i++)
        {
            show(windy, false, 60);
            for (final RenderCommand command : drawFall())
            {
                final double altitude = ground.getAltitude(camera.getPictureX(command.getX()),
                                                           camera.getPictureY(command.getY()));
                assertTrue(altitude > middle, () -> "A stroke at " + altitude + " m");
                count++;
            }
        }
        assertTrue(count > 0, () -> "No stroke from " + base + " m to " + top + " m");
        assertEquals(1, drawFog().size());
        assertEquals(1, drawVeil().size());
    }

    /**
     * Test the wind in a place shown instead of the map: the one of its altitude, everywhere.
     */
    @Test
    void testInside()
    {
        effects.open(ground, STORM);
        effects.setInside(ground.getBase());
        show(STORM, false, 120);
        assertTrue(drawFall().stream()
                             .anyMatch(command -> command.getSourceHeight() == LONG
                                                  && command.getY() > HEIGHT * 0.8));
        final Weather breeze = Days.create(Sky.CLEAR, 0, 0, 30);
        effects.open(ground, breeze);
        effects.setInside(0);
        show(breeze, false, 600);
        assertTrue(drawFall().isEmpty());
    }

    /**
     * Test that the fog of the valley is in front of the runs, and nothing is on a fine day.
     */
    @Test
    void testVeil()
    {
        final Weather foggy = Days.create(Sky.CLEAR, 2, 0, 10);
        effects.open(ground, foggy);
        show(foggy, false, 10);
        assertEquals(1, drawVeil().size());
        effects.open(ground, FINE);
        show(FINE, false, 10);
        assertTrue(drawVeil().isEmpty());
    }

    /**
     * Test that the wind takes no snow from a green mountain, while it is still seen.
     */
    @Test
    void testGreen()
    {
        final Weather gale = Days.create(Sky.CLEAR, 20, 0, 80);
        effects.open(ground, gale);
        effects.setSnowLine(Double.POSITIVE_INFINITY);
        show(gale, false, 120);
        assertTrue(drawFog().isEmpty());
        assertTrue(drawVeil().isEmpty());
        assertFalse(drawFall().isEmpty());
    }

    /**
     * Test that the weather of the day is taken as soon as the days do not fly by any more.
     */
    @Test
    void testFlying()
    {
        effects.open(ground, FINE);
        effects.setFlying(true);
        show(STORM, false, 30);
        show(FINE, false, 30);
        final double clouds = effects.getClouds();
        show(FINE, false, 30);
        assertTrue(effects.getClouds() > clouds, "The storm is shown for a while");
        effects.setFlying(false);
        show(FINE, false, 30);
        assertTrue(effects.getClouds() < clouds);
    }
}
