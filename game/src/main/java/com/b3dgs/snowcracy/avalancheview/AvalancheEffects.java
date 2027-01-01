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

import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.BlastCover;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Shows avalanches on the steep slopes, as many as the danger of the day, away from all that the player built. They
 * change nothing in the game.
 */
public final class AvalancheEffects
{
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.copyOf(SlidePictures.FILES);
    /** The most avalanches and tracks at once. */
    static final int SLOTS = 8;
    /** The most avalanches that come down at once. */
    static final int MOVING = 3;
    /** The days that pass in a second from which they are not shown: nobody could follow them. */
    static final double FASTEST = 0.2;
    /** The time a track stays, in days. */
    private static final double TRACE = 1.5;
    /** How fast they fade when the days fly by, and come back, per second. */
    private static final double FADE = 3;
    /** The shortest time between two sounds, in seconds. */
    private static final double SILENCE = 5;
    /** The snow where an avalanche breaks, in centimeters. */
    private static final double DEEP = 40;
    /** The least snow on its way, in centimeters. */
    private static final double THIN = 15;
    /** The width of an avalanche at the lowest danger, in meters. */
    private static final double WIDTH = 95;
    /** What each level of danger adds to it, in meters. */
    private static final double WIDER = 22;
    /** The distance between the tracks, in meters. */
    private static final double APART = 200;
    /** How much the widths differ. */
    private static final double SPREAD = 0.25;

    /** Plays the sounds. */
    private final Consumer<Effect> sounds;
    /** The pictures. */
    private final SlidePictures pictures;
    /** The avalanches and their tracks. */
    private final Slide[] slides = new Slide[SLOTS];
    /** When they come down. */
    private final SlideHours hours = new SlideHours();
    /** The random numbers of the day. */
    private final RandomSource random = new RandomSource(0);
    /** The blasting lines at work. */
    private final BlastEffects blasts;
    /** The days, <code>null</code> before the first area. */
    private Season season;
    /** The resort. */
    private Resort resort;
    /** The view of the area. */
    private MapView view;
    /** The ways of this view, <code>null</code> before they are needed. */
    private List<SlidePath> paths;
    /** The day whose hours are drawn. */
    private long day = -1;
    /** The time at the last step, in days. */
    private double last;
    /** The minute of the clock at the last step. */
    private int minute;
    /** The light of the hour. */
    private int tint = SlidePictures.BRIGHT;
    /** How much of them is seen, from 0 to 1. */
    private double strength = 1;
    /** The time before the next sound, in seconds. */
    private double quiet;

    /**
     * Create the effects.
     * 
     * @param renderer The renderer.
     * @param files The files of the pictures, read.
     * @param sounds Plays the sounds.
     */
    public AvalancheEffects(RenderBackend renderer, PictureFiles files, Consumer<Effect> sounds)
    {
        super();
        this.sounds = sounds;
        pictures = new SlidePictures(renderer, files);
        blasts = new BlastEffects(pictures, renderer.getTextureStore(), sounds);
        for (int i = 0; i < SLOTS; i++)
        {
            slides[i] = new Slide(pictures, renderer.getTextureStore());
        }
    }

    /**
     * Take the state of the resort.
     * 
     * @param days The days.
     * @param built The resort.
     * @param shown The view of the area.
     */
    public void show(Season days, Resort built, MapView shown)
    {
        if (view != shown || season != days)
        {
            clear();
            blasts.reset();
            paths = null;
            day = -1;
            last = days.getTime();
            minute = days.getMinute();
        }
        season = days;
        resort = built;
        view = shown;
    }

    /**
     * Forget all the avalanches.
     */
    private void clear()
    {
        for (final Slide slide : slides)
        {
            slide.clear();
        }
    }

    /**
     * Follow the days.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    public void update(double seconds)
    {
        if (season != null)
        {
            final double now = season.getTime();
            final boolean slow = now - last <= FASTEST * seconds;
            blasts.update(season, resort, view, seconds, slow);
            if (!season.isPaused())
            {
                follow(now, seconds, slow);
            }
        }
    }

    /**
     * Let the avalanches come down.
     * 
     * @param now The day, with what is passed of it.
     * @param seconds The duration of the step, in seconds.
     * @param slow Whether the days are slow enough to be followed.
     */
    private void follow(double now, double seconds, boolean slow)
    {
        last = now;
        quiet -= seconds;
        strength = Maths.clamp(strength + (slow ? FADE : -FADE) * seconds, 0, 1);
        if (strength <= 0)
        {
            clear();
            blasts.clear();
        }
        final int started = countStarted(now) * (slow ? 1 : 0);
        for (int i = 0; i < started; i++)
        {
            start(now);
        }
        for (final Slide slide : slides)
        {
            slide.update(seconds);
            // One without a way is cleared again, which changes nothing.
            if (!slide.isMoving() && getTrace(slide, now) <= 0)
            {
                slide.clear();
            }
        }
    }

    /**
     * Count the avalanches that start since the last step, the hours of a new day drawn first.
     * 
     * @param now The day, with what is passed of it.
     * @return The count.
     */
    private int countStarted(double now)
    {
        final long today = (long) Math.floor(now);
        if (today != day)
        {
            day = today;
            random.reseed(RandomSource.mix64(view.getTerrain().getSettings().seed() * SLOTS + day));
            hours.draw(random, getDanger());
        }
        final int before = minute;
        minute = season.getMinute();
        return hours.count(before, minute);
    }

    /**
     * Get the danger of the day.
     * 
     * @return The level.
     */
    private DangerLevel getDanger()
    {
        return season.getOperation().getDanger();
    }

    /**
     * Get what is left of a track.
     * 
     * @param slide The avalanche.
     * @param now The day, with what is passed of it.
     * @return The share, from 0 to 1.
     */
    static double getTrace(Slide slide, double now)
    {
        return 1 - Maths.smooth(0, TRACE, now - slide.getDay());
    }

    /**
     * Let an avalanche come down, if there is a slope for it.
     * 
     * @param now The day, with what is passed of it.
     */
    private void start(double now)
    {
        if (paths == null)
        {
            paths = SlideFinder.find(view);
        }
        final Slide slide = getFree();
        final SlidePath path = slide == null ? null : choose();
        if (path != null)
        {
            final double width = (WIDTH + WIDER * getDanger().ordinal()) * random.nextDouble(1 - SPREAD, 1 + SPREAD);
            slide.start(path, getLength(path), width, now);
            if (quiet <= 0)
            {
                sounds.accept(Effect.AVALANCHE);
                quiet = SILENCE;
            }
        }
    }

    /**
     * Choose a way with enough snow and nothing on it.
     * 
     * @return The way, <code>null</code> without any.
     */
    private SlidePath choose()
    {
        SlidePath found = null;
        final int first = paths.isEmpty() ? 0 : random.nextInt(paths.size());
        for (int i = 0; i < paths.size() && found == null; i++)
        {
            final SlidePath path = paths.get((first + i) % paths.size());
            final boolean used = isUsed(path) || isBlasted(path);
            if (getLength(path) >= SlideFinder.SHORTEST && !used && SlideFinder.isFree(path, resort))
            {
                found = path;
            }
        }
        return found;
    }

    /**
     * Tell whether charges already took the snow of a way down today.
     * 
     * @param path The way.
     * @return <code>true</code> if they did.
     */
    private boolean isBlasted(SlidePath path)
    {
        return season.getBlasts()
                     .getFired()
                     .stream()
                     .flatMap(line -> line.drops().stream())
                     .anyMatch(drop -> drop.getPoint().getDistance(path.getPoint(0)) < BlastCover.REACH);
    }

    /**
     * Get how far an avalanche goes down a way today.
     * 
     * @param path The way.
     * @return The distance, in meters, 0 if nothing can slide.
     */
    private double getLength(SlidePath path)
    {
        return path.getSnowLength(season.getSnowpack(), DEEP, THIN);
    }

    /**
     * Get the place of the next avalanche: a free one, or the one of the oldest track.
     * 
     * @return The place, <code>null</code> if enough of them come down.
     */
    private Slide getFree()
    {
        Slide found = null;
        int moving = 0;
        for (final Slide slide : slides)
        {
            if (slide.isMoving())
            {
                moving++;
            }
            else if (found == null || found.getPath() != null
                                      && (slide.getPath() == null || slide.getDay() < found.getDay()))
            {
                found = slide;
            }
        }
        return moving < MOVING ? found : null;
    }

    /**
     * Tell whether the track of another avalanche is on a way, or close to it.
     * 
     * @param path The way.
     * @return <code>true</code> if there is one.
     */
    private boolean isUsed(SlidePath path)
    {
        for (final Slide slide : slides)
        {
            if (path.isNear(slide.getPath(), APART))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get the number of avalanches that come down.
     * 
     * @return The count, without those that left only a track.
     */
    int getMoving()
    {
        int moving = 0;
        for (final Slide slide : slides)
        {
            moving += slide.isMoving() ? 1 : 0;
        }
        return moving;
    }

    /**
     * Draw the tracks, then the clouds.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param light The light of the hour.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    public void draw(CommandBuffer commands, MapCamera camera, int light, double alpha)
    {
        if (season == null)
        {
            return;
        }
        tint = light;
        pictures.setLight(light);
        blasts.draw(commands, camera, last, alpha, strength);
        for (final Slide slide : slides)
        {
            if (slide.getPath() != null)
            {
                slide.drawTrack(commands, camera, strength * getTrace(slide, last));
            }
        }
        for (final Slide slide : slides)
        {
            if (slide.isMoving())
            {
                slide.drawCloud(commands, camera, season.isPaused() ? 1 : alpha, strength);
            }
        }
    }

    /**
     * Draw the blasting lines at work, over the runs.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     */
    public void drawFront(CommandBuffer commands, MapCamera camera)
    {
        if (season != null)
        {
            blasts.drawFront(commands, camera, view, tint);
        }
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        blasts.close();
        for (final Slide slide : slides)
        {
            slide.close();
        }
        pictures.close();
    }
}
