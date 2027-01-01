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
package com.b3dgs.snowcracy.traffic;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.construction.WorkBar;
import com.b3dgs.snowcracy.crowd.CrowdPainter;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.crowd.PictureSheet;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.road.RoadMap;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.Parking;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Draws the vehicles, the car parks and their signs over the map.
 */
public final class TrafficPainter
{
    /** The file of the vehicles. */
    private static final ResourceKey VEHICLES_FILE = new ResourceKey("images/road/vehicles.png");
    /** The file of the car parks. */
    private static final ResourceKey PARKS_FILE = new ResourceKey("images/road/car-parks.png");
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.of(VEHICLES_FILE, PARKS_FILE);
    /** The pictures of a car park, from an empty one to a full one. */
    private static final int FILLS = 4;
    /** The width of the picture of a vehicle, at the usual size of the marks. */
    private static final double VEHICLE = 26;
    /** The width of the picture of a car park. */
    private static final double PARK = 46;
    /** The smallest picture of a vehicle, in pixels. */
    private static final int SMALLEST = 18;
    /** What the widths are a multiple of, to make fewer pictures while the map glides, in pixels. */
    private static final int STEP = 2;
    /** The part of the picture of a vehicle under its wheels. */
    private static final double UNDER = 6.0 / 64;
    /** The part of the picture of a car park under it. */
    private static final double GROUND = 6.0 / 112;
    /** How far from the middle of the road the vehicles drive. */
    private static final double LANE = 2.6;
    /** Half of the side of a sign. */
    private static final double SIGN = 8;
    /** How high a sign is over its place, in halves of its side. */
    private static final double POST = 2.6;
    /** How high it is over a car park that is drawn. */
    private static final double HIGH = 4.6;
    /** The least half of a side of a sign, in pixels. */
    private static final double LEAST = 9;
    /** How near the pointer catches a sign, in halves of its side. */
    private static final double REACH = 1.5;
    /** The snow from which a car park is white, in meters. */
    private static final double DEPTH = 0.03;
    /** The blue of the signs. */
    private static final int BLUE = 0xFF1F57B8;
    /** How high the bar of the works is over the middle of a sign, in halves of its side. */
    private static final double BAR_RISE = 1.9;
    /** The size of a unit of this bar, in halves of the side of a sign. */
    private static final double BAR = 0.13;
    /** The color of a sign without any car park. */
    private static final int PLANNED = 0xFF7888A0;
    /** The white of the signs. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The dark of the edges. */
    private static final int DARK = 0xFF14161E;
    /** The color of a car park with places left. */
    private static final int FREE = 0xFF4CC06A;
    /** The color of one that is almost full. */
    private static final int SHORT = 0xFFF5B51E;
    /** The color of a full one. */
    private static final int FULL = 0xFFE0262E;
    /** The use from which a car park is almost full. */
    private static final double BUSY = 0.7;
    /** The use from which it is full. */
    private static final double LAST = 0.95;

    /** The vehicles. */
    private final RoadTraffic traffic;
    /** Their pictures. */
    private final PictureSheet vehicles;
    /** The pictures of the car parks. */
    private final PictureSheet parks;
    /** The signs shown. */
    private final List<Sign> signs = new ArrayList<>();
    /** Where the vehicle that is drawn is. */
    private final Way.Place place = new Way.Place();
    /** The map of the roads that is shown. */
    private RoadMap map;
    /** The view it is shown on. */
    private MapView view;

    /**
     * Create the painter.
     * 
     * @param traffic The vehicles.
     * @param files The files of the pictures, read.
     * @param textures The textures of the renderer.
     */
    public TrafficPainter(RoadTraffic traffic, PictureFiles files, TextureStore textures)
    {
        super();
        this.traffic = traffic;
        vehicles = new PictureSheet(files.get(VEHICLES_FILE), textures, 2, RoadTraffic.ROWS);
        parks = new PictureSheet(files.get(PARKS_FILE), textures, FILLS, 2);
    }

    /**
     * Take what the player sees.
     * 
     * @param season The days.
     * @param shown The map.
     * @param all Whether the places without a car park have a sign too.
     */
    public void show(Season season, MapView shown, boolean all)
    {
        final RoadAccess road = season.getRoad();
        final Rush rush = Rush.of(season);
        if (map != road.getMap() || view != shown)
        {
            map = road.getMap();
            view = shown;
            traffic.open(new Way(shown, map), rush);
        }
        traffic.follow(rush);
        signs.clear();
        final RoadDay day = road.getDay();
        for (final CarPark park : CarPark.values())
        {
            final int places = road.getBuilt(park);
            final Progress works = road.getProgress(park);
            if (map.has(park) && (all || places > 0 || works != null))
            {
                final double altitude = map.getAltitude(park);
                final boolean snow = season.getSnowpack()
                                           .getDepth(altitude, season.getSites().town().exposure()) > DEPTH;
                add(map.getPlace(park), places, day.getPeople(park), places > 0, snow, works);
            }
        }
        if (all)
        {
            final Parking town = Parking.of(season.getTownEditor(), road.getRules().walk());
            add(map.getTown(), town.places(), day.town(), false, false, null);
        }
    }

    /**
     * Add a sign.
     * 
     * @param point The place of the car park.
     * @param places The visitors whose cars it takes.
     * @param used Those who left theirs there.
     * @param lot Whether the car park is drawn.
     * @param snow Whether it is under the snow.
     * @param works How far its works are, <code>null</code> without any.
     */
    private void add(GroundPoint point, int places, int used, boolean lot, boolean snow, Progress works)
    {
        signs.add(new Sign(view.getX(point),
                           view.getY(point),
                           places,
                           Math.min(1, used / Math.max(1.0, places)),
                           lot,
                           snow,
                           works == null ? -1 : works.getShare()));
    }

    /**
     * Draw the car parks, then the vehicles and the signs.
     * 
     * @param commands The frame.
     * @param shapes The shapes.
     * @param camera Where the map is.
     * @param driven Whether the vehicles are seen.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera, boolean driven)
    {
        if (view != null)
        {
            final double unit = CrowdPainter.getUnit(camera, view);
            parks.setWidth(getWidth(PARK * unit, STEP));
            for (int i = 0; i < signs.size(); i++)
            {
                if (signs.get(i).lot())
                {
                    drawPark(commands, camera, signs.get(i));
                }
            }
            if (driven && !traffic.getWay().isEmpty())
            {
                vehicles.setWidth(getWidth(VEHICLE * unit, SMALLEST));
                for (int i = 0; i < traffic.getVehicles().size(); i++)
                {
                    drawVehicle(commands, camera, traffic.getVehicles().get(i), unit);
                }
            }
            for (int i = 0; i < signs.size(); i++)
            {
                drawSign(commands, shapes, camera, signs.get(i));
            }
        }
    }

    /**
     * Get the width of a picture.
     * 
     * @param width The width wished, in pixels.
     * @param least The least one.
     * @return The width.
     */
    private static int getWidth(double width, int least)
    {
        return Math.max(least, (int) Math.round(width / STEP) * STEP);
    }

    /**
     * Draw a car park.
     * 
     * @param commands The frame.
     * @param camera Where the map is.
     * @param sign Its sign.
     */
    private void drawPark(CommandBuffer commands, MapCamera camera, Sign sign)
    {
        final int fill = (int) Math.ceil(sign.used() * (FILLS - 1) - 1.0 / FILLS);
        final double x = camera.getLeft() + sign.x() * camera.getScale();
        final double y = camera.getTop() + sign.y() * camera.getScale();
        parks.draw(commands, fill, sign.snow() ? 1 : 0, x, y + parks.getHeight() * (1.0 / 2 + GROUND), 1);
    }

    /**
     * Draw a vehicle, on the right of the road.
     * 
     * @param commands The frame.
     * @param camera Where the map is.
     * @param vehicle The vehicle.
     * @param unit The size of the marks.
     */
    private void drawVehicle(CommandBuffer commands, MapCamera camera, Vehicle vehicle, double unit)
    {
        traffic.getWay().locate(vehicle.distance, place);
        if (place.seen)
        {
            final double side = vehicle.up ? LANE * unit : -LANE * unit;
            final double x = camera.getLeft() + place.x * camera.getScale() - place.down * side;
            final double y = camera.getTop() + place.y * camera.getScale() + place.right * side;
            final boolean right = place.right >= 0 == vehicle.up;
            vehicles.draw(commands,
                          right ? 1 : 0,
                          vehicle.row,
                          x,
                          y + vehicles.getHeight() * UNDER + LANE * unit / 2,
                          1);
        }
    }

    /**
     * Get half of the side of a sign.
     * 
     * @param camera Where the map is.
     * @return The half, in pixels.
     */
    private double getHalf(MapCamera camera)
    {
        return Math.max(LEAST, SIGN * CrowdPainter.getUnit(camera, view));
    }

    /**
     * Get the middle of a sign.
     * 
     * @param camera Where the map is.
     * @param sign The sign.
     * @return The line, in pixels.
     */
    private double getMiddle(MapCamera camera, Sign sign)
    {
        return camera.getTop() + sign.y() * camera.getScale() - (sign.lot() ? HIGH : POST) * getHalf(camera);
    }

    /**
     * Draw a sign: the letter of the car parks on blue, over the part of the places that are taken.
     * 
     * @param commands The frame.
     * @param shapes The shapes.
     * @param camera Where the map is.
     * @param sign The sign.
     */
    private void drawSign(CommandBuffer commands, Shapes shapes, MapCamera camera, Sign sign)
    {
        final double half = getHalf(camera);
        final double x = Math.rint(camera.getLeft() + sign.x() * camera.getScale());
        final double y = Math.rint(getMiddle(camera, sign));
        final double foot = camera.getTop() + sign.y() * camera.getScale();
        ParkSign.draw(commands, shapes, x, y, half, foot, sign.places() > 0 ? BLUE : PLANNED);
        if (sign.works() >= 0)
        {
            WorkBar.draw(commands, shapes, x, y - half * BAR_RISE, half * BAR, sign.works());
        }
        if (sign.places() > 0)
        {
            final double top = y + half * ParkSign.EDGE;
            final double height = Math.max(2, half / 2);
            fill(commands, shapes, DARK, x - half * ParkSign.EDGE, top, 2 * half * ParkSign.EDGE, height + 2);
            fill(commands, shapes, WHITE, x - half, top, 2 * half, height);
            fill(commands, shapes, getColor(sign.used()), x - half, top, 2 * half * sign.used(), height);
        }
    }

    /**
     * Get the color of the use of a car park.
     * 
     * @param used The part of the places that are taken, from 0 to 1.
     * @return The color.
     */
    public static int getColor(double used)
    {
        if (used < BUSY)
        {
            return FREE;
        }
        return used < LAST ? SHORT : FULL;
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands The frame.
     * @param shapes The shapes.
     * @param color The color.
     * @param x The left, in pixels.
     * @param y The top, in pixels.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    private static void fill(CommandBuffer commands,
                             Shapes shapes,
                             int color,
                             double x,
                             double y,
                             double width,
                             double height)
    {
        shapes.color(color).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
    }

    /**
     * Tell whether there is a sign under the pointer.
     * 
     * @param column The column of the pointer, in pixels.
     * @param line The line of the pointer, in pixels.
     * @param camera Where the map is.
     * @return <code>true</code> if there is.
     */
    public boolean isSign(double column, double line, MapCamera camera)
    {
        boolean found = false;
        for (final Sign sign : signs)
        {
            final double reach = REACH * getHalf(camera);
            final double x = camera.getLeft() + sign.x() * camera.getScale();
            found |= Math.abs(column - x) <= reach && Math.abs(line - getMiddle(camera, sign)) <= reach;
        }
        return found;
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        vehicles.close();
        parks.close();
    }
}
