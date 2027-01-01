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
package com.b3dgs.snowcracy.fleetview;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.crowd.CrowdPainter;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Shift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Shows the snow groomers of the resort at work on the map, each winter night: one machine for each one that goes out,
 * on the runs that are groomed in the morning. They change nothing in the game.
 */
public final class GroomerEffects
{
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.copyOf(GroomerPictures.FILES);
    /** The hour they leave the town, once the last skiers are down. */
    static final double START = 18;
    /** The hour they leave after the torches and the fireworks. */
    static final double LATE = 22;
    /** The longest night of a groomer, in hours. */
    static final double NIGHT = 8;
    /** The night of a groomer with almost nothing to do, in hours: it takes its time. */
    private static final double SHORTEST = 4;
    /** The time from a groomer that leaves to the next one, in hours. */
    private static final double APART = 0.2;
    /** How many times a run is followed side by side, when the eye can follow it. */
    private static final int PASSES = 5;
    /** How many times faster than at the normal speed each run is only followed once. */
    private static final double HURRIED = 5;
    /** The time to appear and to go home, in hours. */
    private static final double FADE = 0.15;
    /** The time the fresh snow of a run shines once it is groomed, in hours. */
    private static final double SHINE = 2;
    /** The side of a machine, in sides of a mark. */
    private static final double SIDE = 40;
    /** The smallest side of a machine, in pixels. */
    private static final double SMALLEST = 36;
    /** The width of a pass, in sides of a machine. */
    private static final double LANE = 0.08;
    /** How high the lamps are, in sides of a machine. */
    private static final double LAMPS = 0.1;
    /** How far before its middle they are, in sides of a machine. */
    private static final double FRONT = 0.23;
    /** How short a distance from front to back looks from above, in shares of one from left to right. */
    private static final double FLAT = 0.67;
    /** How many times its tracks are seen turning in a second. */
    private static final double TRACKS = 8;
    /** How high the beacon is, in sides of a machine. */
    private static final double BEACON = 0.42;
    /** How far the lamps light, in sides of a machine. */
    private static final double REACH = 2;
    /** How strong the lamps are. */
    private static final double BRIGHT = 0.9;
    /** The color of the light on the snow. */
    private static final int WARM = 0xFFFFE2A0;
    /** How strong this light is. */
    private static final double SOFT = 0.45;
    /** The color of the beacon. */
    private static final int AMBER = 0xFFFF9A20;
    /** The flashes of a beacon in a second. */
    private static final double FLASHES = 1.3;
    /** The share of the time a beacon is lit. */
    private static final double FLASH = 0.45;
    /** The color of the fresh snow, without its opacity. */
    private static final int FRESH = 0xE4F2FF;
    /** How opaque the fresh snow is, from 0 to 255. */
    private static final double OPACITY = 100;
    /** The bits of a color before its opacity. */
    private static final int SHIFT = 24;
    /** The shortest part of a line that is drawn, in pixels. */
    private static final double SHORT = 3;

    /** The pictures. */
    private final GroomerPictures pictures;
    /** The night of each groomer that is out. */
    private final List<Round> rounds = new ArrayList<>();
    /** Where the one that is drawn is. */
    private final Spot spot = new Spot();
    /** The ways between the runs, <code>null</code> before the first night. */
    private WayMap ways;
    /** The days, <code>null</code> before the first area. */
    private Season season;
    /** The resort. */
    private Resort resort;
    /** The view of the area. */
    private MapView view;
    /** Whether the night has to be planned. */
    private boolean stale = true;
    /** When the first one leaves, in hours since the midnight before. */
    private double departure = START;
    /** The time since the first one left, in hours, negative before. */
    private double time = -1;
    /** The time of the player, in seconds. */
    private double clock;

    /**
     * Create the effects.
     * 
     * @param renderer The renderer.
     * @param files The files of the pictures, read.
     */
    public GroomerEffects(RenderBackend renderer, PictureFiles files)
    {
        super();
        pictures = new GroomerPictures(renderer, files);
    }

    /**
     * Take the resort.
     * 
     * @param days The days.
     * @param shownResort The resort.
     * @param shown The view of the area.
     */
    public void show(Season days, Resort shownResort, MapView shown)
    {
        stale |= days != season || !shownResort.equals(resort) || shown != view;
        season = days;
        resort = shownResort;
        view = shown;
    }

    /**
     * Follow the night.
     * 
     * @param seconds The time of the player, in seconds.
     */
    public void update(double seconds)
    {
        // The days fly by without an hour.
        if (season == null || !season.isNight() || season.getMinute() < 0)
        {
            rounds.clear();
            stale = true;
            return;
        }
        if (stale)
        {
            plan();
            stale = false;
        }
        clock += seconds;
        final double days = season.getTime();
        time = DayHours.OPENING + (days - Math.floor(days)) * DayHours.HOURS - departure;
    }

    /**
     * Plan the night of each groomer that goes out.
     */
    private void plan()
    {
        rounds.clear();
        if (ways == null || !ways.getResort().equals(resort))
        {
            ways = new WayMap(resort);
        }
        departure = season.getEvening().getDescent() == null ? START : LATE;
        final double reach = season.getOperation().getCare().getFleet().getRules().reach();
        for (final Shift shift : season.getOperation().getCare().getShifts(season.getSnowDay()))
        {
            final double share = Math.min(1, shift.getWork() / reach);
            rounds.add(new Round(ways.plan(view, shift.getRuns()), Maths.mix(SHORTEST, NIGHT, share)));
        }
    }

    /**
     * Get the groomers on the mountain.
     * 
     * @return Their count.
     */
    int count()
    {
        int count = 0;
        for (int i = 0; i < rounds.size(); i++)
        {
            count += getAlpha(i) > 0 ? 1 : 0;
        }
        return count;
    }

    /**
     * Get how much a groomer is seen: not before it leaves, nor once it is back.
     * 
     * @param index The index of the groomer.
     * @return The opacity, from 0 to 1.
     */
    private double getAlpha(int index)
    {
        final double passed = time - index * APART;
        return Maths.clamp(Math.min(passed, rounds.get(index).hours() - passed) / FADE, 0, 1);
    }

    /**
     * Get how many times a run is followed side by side.
     * 
     * @return The count, an odd one.
     */
    private int getPasses()
    {
        return season.getHaste() > HURRIED ? 1 : PASSES;
    }

    /**
     * Draw the fresh snow, then the groomers with their lights.
     * 
     * @param commands The frame.
     * @param shapes Draws the snow.
     * @param camera How the map is seen.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        if (rounds.isEmpty())
        {
            return;
        }
        final double side = Math.max(SMALLEST, SIDE * CrowdPainter.getUnit(camera, view));
        for (int i = 0; i < rounds.size(); i++)
        {
            drawSnow(commands, shapes, camera, rounds.get(i), time - i * APART, side);
        }
        for (int i = 0; i < rounds.size(); i++)
        {
            if (getAlpha(i) > 0)
            {
                drawGroomer(commands, camera, i, side);
            }
        }
    }

    /**
     * Draw the snow a groomer leaves behind it.
     * 
     * @param commands The frame.
     * @param shapes Draws it.
     * @param camera How the map is seen.
     * @param round Its night.
     * @param passed The time since it left, in hours.
     * @param side The side of a machine, in pixels.
     */
    private void drawSnow(CommandBuffer commands,
                          Shapes shapes,
                          MapCamera camera,
                          Round round,
                          double passed,
                          double side)
    {
        final List<Leg> legs = round.legs();
        for (int i = 0; i < legs.size(); i++)
        {
            final Leg leg = legs.get(i);
            final double share = leg.isWork() ? leg.getShare(passed) : 0;
            final double shine = Maths.clamp(1 - (passed - leg.getEnd()) / SHINE, 0, 1);
            if (share > 0 && shine > 0)
            {
                final int passes = getPasses();
                final double done = share * passes;
                final int full = Math.min(passes, (int) done);
                final double lane = passes == 1 ? LANE * PASSES / 2 : LANE;
                shapes.color((int) (OPACITY * shine) << SHIFT | FRESH).width((float) (Math.max(1, full) * lane * side));
                drawLine(commands, shapes, camera, leg, full > 0 ? 1 : done);
            }
        }
    }

    /**
     * Draw a run from its start.
     * 
     * @param commands The frame.
     * @param shapes Draws it, with the color and the width of the line.
     * @param camera How the map is seen.
     * @param leg The run.
     * @param to Where the line ends, from 0 to 1.
     */
    private static void drawLine(CommandBuffer commands,
                                 Shapes shapes,
                                 MapCamera camera,
                                 Leg leg,
                                 double to)
    {
        final int last = leg.getIndex(to);
        final double scale = camera.getScale();
        double x = camera.getLeft() + leg.getX(0) * scale;
        double y = camera.getTop() + leg.getY(0) * scale;
        for (int i = 0; i <= last; i++)
        {
            final double part = i == last ? leg.getPart(i, to) : 1;
            final double nextX = camera.getLeft() + Maths.mix(leg.getX(i), leg.getX(i + 1), part) * scale;
            final double nextY = camera.getTop() + Maths.mix(leg.getY(i), leg.getY(i + 1), part) * scale;
            final boolean visible = leg.isVisible(i) && leg.isVisible(i + 1);
            if (!visible || i == last || Maths.length(nextX - x, nextY - y) > SHORT)
            {
                if (visible && isInside(commands, x, y, nextX, nextY))
                {
                    shapes.line(commands, (float) x, (float) y, (float) nextX, (float) nextY);
                }
                x = nextX;
                y = nextY;
            }
        }
    }

    /**
     * Tell whether a part of a line may be on the display.
     * 
     * @param commands The frame.
     * @param x The column of its start, in pixels.
     * @param y The line of its start, in pixels.
     * @param endX The column of its end, in pixels.
     * @param endY The line of its end, in pixels.
     * @return <code>true</code> if it may be there.
     */
    private static boolean isInside(CommandBuffer commands, double x, double y, double endX, double endY)
    {
        return Math.max(x, endX) > 0
               && Math.min(x, endX) < commands.getLogicalWidth()
               && Math.max(y, endY) > 0
               && Math.min(y, endY) < commands.getLogicalHeight();
    }

    /**
     * Draw a groomer where it is.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param index The index of the groomer.
     * @param side The side of a machine, in pixels.
     */
    private void drawGroomer(CommandBuffer commands, MapCamera camera, int index, double side)
    {
        final int passes = getPasses();
        rounds.get(index).locate(time - index * APART, passes, spot);
        final double across = spot.work ? (spot.pass - (passes - 1) / 2.0) * LANE * side : 0;
        final boolean back = spot.pass % 2 == 1;
        // Side by side across the run, whichever way the machine goes.
        final double x = camera.getLeft() + spot.x * camera.getScale() + (back ? spot.headY : -spot.headY) * across;
        final double y = camera.getTop() + spot.y * camera.getScale() + (back ? -spot.headX : spot.headX) * across;
        final double reach = side * (1 + REACH);
        if (spot.visible && isInside(commands, x - reach, y - reach, x + reach, y + reach))
        {
            drawLights(commands, index, x, y, side);
        }
    }

    /**
     * Draw the groomer that was found, and its lights.
     * 
     * @param commands The frame.
     * @param index The index of the groomer.
     * @param x The column where it stands, in pixels.
     * @param y The line where it stands, in pixels.
     * @param side The side of a machine, in pixels.
     */
    private void drawLights(CommandBuffer commands, int index, double x, double y, double side)
    {
        final double alpha = getAlpha(index);
        pictures.drawGlow(commands, x, y, side * 2, WARM, alpha * SOFT);
        pictures.drawBeam(commands,
                          spot,
                          x + spot.headX * FRONT * side,
                          y + spot.headY * FRONT * FLAT * side - side * LAMPS,
                          side * REACH,
                          alpha * BRIGHT);
        final boolean turned = (int) (clock * TRACKS) % 2 == 1;
        pictures.drawMachine(commands, spot, turned, x, y, side, alpha);
        final double flash = clock * FLASHES + index * FLASH;
        if (flash - Math.floor(flash) < FLASH)
        {
            pictures.drawGlow(commands, x, y - side * BEACON, side, AMBER, alpha);
        }
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        pictures.close();
    }
}
