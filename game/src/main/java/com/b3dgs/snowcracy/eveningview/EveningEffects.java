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

import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.crowd.CrowdPainter;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.evening.Evening;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * Shows the evenings of the holidays: the torches that come down to the town, then the fireworks over it, on the map
 * and in the town. It changes nothing in the game.
 */
public final class EveningEffects
{
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.copyOf(EveningPictures.FILES);
    /** The time for the torches to be lit or to go out, in seconds. */
    private static final double FADE = 1;
    /** The color of the night while the lights of the resort are out. */
    private static final int NIGHT = 0x040A24;
    /** How dark it is then on the mountain, from 0 to 255. */
    private static final double DARK = 172;
    /** How dark it is over the town, whose windows are lit. */
    private static final double DIM = 105;
    /** The place of the opacity in a color. */
    private static final int OPACITY = 24;
    /** Where the rockets open over the map. */
    private static final Fireworks.Range MAP = new Fireworks.Range(330, 300, 620, 135);
    /** Where they open over the streets. */
    private static final Fireworks.Range STREETS = new Fireworks.Range(620, 560, 900, 170);
    /** The height of the display in units, when the town is seen. */
    private static final double TOWN_UNITS = 1080;

    /** Plays the sounds. */
    private final Consumer<Effect> sounds;
    /** The pictures. */
    private final EveningPictures pictures;
    /** The torches. */
    private final TorchLine torches;
    /** The fireworks. */
    private final Fireworks fireworks;
    /** The days, <code>null</code> before the first area. */
    private Season season;
    /** The view of the area. */
    private MapView view;
    /** The place of the town, in pixels of the picture. */
    private double townX;
    /** The line of the town, in pixels of the picture. */
    private double townY;
    /** What goes on, <code>null</code> for nothing. */
    private Act act;
    /** How much of the torches is seen, from 0 to 1. */
    private double lit;

    /**
     * Create the effects.
     * 
     * @param renderer The renderer.
     * @param files The files of the pictures, read.
     * @param sounds Plays the sounds.
     */
    public EveningEffects(RenderBackend renderer, PictureFiles files, Consumer<Effect> sounds)
    {
        super();
        this.sounds = sounds;
        pictures = new EveningPictures(renderer, files);
        torches = new TorchLine(pictures, files, renderer.getTextureStore());
        fireworks = new Fireworks(sounds);
    }

    /**
     * Take the evening of a day.
     * 
     * @param days The days.
     * @param shown The view of the area.
     */
    public void show(Season days, MapView shown)
    {
        if (season != days)
        {
            act = null;
            lit = 0;
            fireworks.clear();
        }
        season = days;
        view = shown;
        int people = 0;
        for (final Party party : days.getVisitors().getParties())
        {
            people += party.getDays() > 1 ? party.getSize() : 0;
        }
        if (days.getEvening().getDescent() != null)
        {
            torches.show(shown, days.getEvening().getDescent(), people);
        }
        final Station town = days.getVisitors().getTraffic().getTrails().getResort().stations().get(0);
        townX = shown.getX(town.getPoint());
        townY = shown.getY(town.getPoint());
    }

    /**
     * Follow the evening.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param streets Whether the town is seen, rather than the map.
     */
    public void update(double seconds, boolean streets)
    {
        if (season == null || season.isPaused())
        {
            return;
        }
        final Act now = season.getEvening().getAct();
        if (now != act)
        {
            if (act != null)
            {
                sounds.accept(Effect.CHEERS);
            }
            act = now;
        }
        final double fade = seconds / FADE;
        lit = Maths.clamp(lit + (isShown(streets) ? fade : -fade), 0, 1);
        final Evening evening = season.getEvening();
        final double time = season.getTime();
        // Once the evening is over, those who wait at the bottom go home.
        torches.update(seconds, now == null ? 1 : Math.min(1, evening.getShare(Act.DESCENT, time)), lit);
        fireworks.update(seconds,
                         now == Act.FIREWORKS ? evening.getShare(Act.FIREWORKS, time) : -1,
                         streets ? STREETS : MAP);
    }

    /**
     * Tell whether what goes on is seen: the torches are not, from the streets.
     * 
     * @param streets Whether the town is seen, rather than the map.
     * @return <code>true</code> if it is.
     */
    private boolean isShown(boolean streets)
    {
        return act == Act.FIREWORKS || act == Act.DESCENT && !streets;
    }

    /**
     * Draw the darker night, then the light on the mountain, the torches and the rockets over the map.
     * 
     * @param commands The frame.
     * @param shapes Draws the night.
     * @param camera How the map is seen.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        if (view != null)
        {
            darken(commands, shapes, DARK);
            fireworks.drawLight(commands, pictures, getX(camera), getY(camera), CrowdPainter.getUnit(camera, view));
            torches.drawLight(commands, camera);
            torches.draw(commands, camera);
            fireworks.draw(commands, pictures, getX(camera), getY(camera), CrowdPainter.getUnit(camera, view));
        }
    }

    /**
     * Draw the darker night, then the rockets over the town.
     * 
     * @param commands The frame.
     * @param shapes Draws the night.
     */
    public void drawTown(CommandBuffer commands, Shapes shapes)
    {
        darken(commands, shapes, DIM);
        final double x = commands.getLogicalWidth() / 2.0;
        final double y = commands.getLogicalHeight();
        final double unit = y / TOWN_UNITS;
        fireworks.drawLight(commands, pictures, x, y, unit);
        fireworks.draw(commands, pictures, x, y, unit);
    }

    /**
     * Make the night darker, so that the torches and the rockets shine.
     * 
     * @param commands The frame.
     * @param shapes Draws it.
     * @param dark How dark it is, from 0 to 255.
     */
    private void darken(CommandBuffer commands, Shapes shapes, double dark)
    {
        if (lit > 0)
        {
            shapes.color((int) Math.round(dark * lit) << OPACITY | NIGHT)
                  .fillRectangle(commands,
                                 0F,
                                 0F,
                                 (float) commands.getLogicalWidth(),
                                 (float) commands.getLogicalHeight());
        }
    }

    /**
     * Get the column of the town.
     * 
     * @param camera How the map is seen.
     * @return The column, in pixels.
     */
    private double getX(MapCamera camera)
    {
        return camera.getLeft() + townX * camera.getScale();
    }

    /**
     * Get the line of the town.
     * 
     * @param camera How the map is seen.
     * @return The line, in pixels.
     */
    private double getY(MapCamera camera)
    {
        return camera.getTop() + townY * camera.getScale();
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        torches.close();
        pictures.close();
    }
}
