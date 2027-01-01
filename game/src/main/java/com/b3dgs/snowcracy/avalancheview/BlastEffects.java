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
package com.b3dgs.snowcracy.avalancheview;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Shows the blasting lines at work: a carrier goes along the cable, its charges go off one after the other, and the
 * snow they loosen slides down. The ones the game uses by itself work in the morning, before the lifts open.
 */
final class BlastEffects
{
    /** The most slides and tracks at once. */
    private static final int SLOTS = 8;
    /** The width of a slide, in meters. */
    private static final double WIDTH = 70;
    /** The least snow on its way, in centimeters. */
    private static final double THIN = 15;

    /** Plays the sounds. */
    private final Consumer<Effect> sounds;
    /** The pictures. */
    private final SlidePictures pictures;
    /** The slides and their tracks. */
    private final Slide[] slides = new Slide[SLOTS];
    /** The lines at work. */
    private final List<BlastRide> rides = new ArrayList<>();
    /** The lines of the day already shown. */
    private final Set<BlastLine> seen = new HashSet<>();
    /** The day shown. */
    private int day = -1;

    /**
     * Create the effects.
     * 
     * @param pictures The pictures.
     * @param textures The textures of the renderer.
     * @param sounds Plays the sounds.
     */
    BlastEffects(SlidePictures pictures, TextureStore textures, Consumer<Effect> sounds)
    {
        super();
        this.pictures = pictures;
        this.sounds = sounds;
        for (int i = 0; i < SLOTS; i++)
        {
            slides[i] = new Slide(pictures, textures);
        }
    }

    /**
     * Start again on another area or in another game: what was used before is not shown again.
     */
    void reset()
    {
        clear();
        day = -1;
    }

    /**
     * Forget what moves.
     */
    void clear()
    {
        rides.clear();
        for (final Slide slide : slides)
        {
            slide.clear();
        }
    }

    /**
     * Follow the days. What moves goes on while the time is stopped: the player can ask for a blast then.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param view The view of the area.
     * @param seconds The duration of the step, in seconds.
     * @param slow Whether the days are slow enough to be followed.
     */
    void update(Season season, Resort resort, MapView view, double seconds, boolean slow)
    {
        look(season, view, slow);
        for (int i = rides.size() - 1; i >= 0; i--)
        {
            final BlastRide ride = rides.get(i);
            final int count = ride.update(seconds);
            for (int j = count - 1; j >= 0; j--)
            {
                sounds.accept(Effect.BLAST);
                slide(ride.getBlast(j), season, resort, view);
            }
            if (ride.isOver())
            {
                rides.remove(i);
            }
        }
        for (final Slide slide : slides)
        {
            slide.update(seconds);
            if (!slide.isMoving() && AvalancheEffects.getTrace(slide, season.getTime()) <= 0)
            {
                slide.clear();
            }
        }
    }

    /**
     * Find the lines that dropped their charges since the last time. Those used before the map was shown are not seen.
     * 
     * @param season The season.
     * @param view The view.
     * @param slow Whether the days can be followed.
     */
    private void look(Season season, MapView view, boolean slow)
    {
        final int today = season.getDate().number();
        final boolean missed = day < 0 || !slow;
        if (today != day)
        {
            seen.clear();
            day = today;
        }
        if (seen.size() != season.getBlasts().getFired().size())
        {
            for (final BlastLine line : season.getBlasts().getFired())
            {
                if (seen.add(line) && !missed)
                {
                    rides.add(new BlastRide(line, view));
                }
            }
        }
    }

    /**
     * Let the snow slide from where a charge went off.
     * 
     * @param place The place.
     * @param season The days.
     * @param resort The resort.
     * @param view The view of the area.
     */
    private void slide(GroundPoint place, Season season, Resort resort, MapView view)
    {
        final SlidePath path = SlideFinder.findBlasted(view, place, resort);
        final double length = path == null ? 0 : path.getSnowLength(season.getSnowpack(), THIN, THIN);
        if (length > 0)
        {
            getNext().start(path, length, WIDTH, season.getTime());
        }
    }

    /**
     * Get the place of the next slide: a free one, or the one of the oldest track.
     * 
     * @return The place.
     */
    private Slide getNext()
    {
        Slide found = slides[0];
        for (final Slide slide : slides)
        {
            if (slide.getPath() == null)
            {
                return slide;
            }
            if (slide.getDay() < found.getDay())
            {
                found = slide;
            }
        }
        return found;
    }

    /**
     * Get the number of lines at work.
     * 
     * @return The count.
     */
    int getRides()
    {
        return rides.size();
    }

    /**
     * Draw the tracks and the clouds, under the runs.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param now The day, with what is passed of it.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param strength How much of them is seen, from 0 to 1.
     */
    void draw(CommandBuffer commands, MapCamera camera, double now, double alpha, double strength)
    {
        for (final Slide slide : slides)
        {
            if (slide.getPath() != null)
            {
                slide.drawTrack(commands, camera, strength * AvalancheEffects.getTrace(slide, now));
            }
        }
        for (final Slide slide : slides)
        {
            if (slide.isMoving())
            {
                slide.drawCloud(commands, camera, alpha, strength);
            }
        }
    }

    /**
     * Draw the carriers and the blasts, over the runs.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param view The view of the area.
     * @param light The light of the hour.
     */
    void drawFront(CommandBuffer commands, MapCamera camera, MapView view, int light)
    {
        final double growth = MapOverlay.getGrowth(camera.getCloseness()) / camera.getCloseness();
        final double unit = view.getUnit() * camera.getScale() * growth;
        for (int i = 0; i < rides.size(); i++)
        {
            rides.get(i).draw(commands, pictures, camera, unit, light);
        }
    }

    /**
     * Release the clouds.
     */
    void close()
    {
        for (final Slide slide : slides)
        {
            slide.close();
        }
    }
}
