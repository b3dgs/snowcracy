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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Building;
import com.b3dgs.snowcracy.resort.Service;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Draws the plate with the name and the altitude of the town, and the services.
 */
final class TownLayer
{
    // CHECKSTYLE OFF: MagicNumber (the places of the texts and symbols, each read once beside what it does)

    /** The size of the town, from its middle to its edge, in meters. */
    private static final double RADIUS = 0.075 * Terrain.SIZE;
    /** The places tried for the plate: to the right in widths of the plate, then under the town in units. */
    private static final double[][] PLACES =
    {
        {
            0, 8
        },
        {
            -0.7, 4
        },
        {
            0.7, 4
        },
        {
            0, 36
        },
        {
            -1, -20
        },
        {
            1, -20
        },
        {
            -0.8, 34
        },
        {
            0.8, 34
        },
        {
            0, 58
        }
    };
    /** The places tried for a service around its station, in units to the right and down. */
    private static final double[][] SERVICE_PLACES =
    {
        {
            16, -4
        },
        {
            -16, -4
        },
        {
            16, -22
        },
        {
            -16, -22
        },
        {
            0, -22
        },
        {
            34, -4
        },
        {
            -34, -4
        },
        {
            16, 14
        },
        {
            -16, 14
        }
    };
    /** The size of the name, in units. */
    private static final double NAME_SIZE = 21;
    /** The size of the altitude, in units. */
    private static final double ALTITUDE_SIZE = 19;

    /** What it is drawn with. */
    private final Sheet sheet;
    /** Draws the symbols. */
    private final ServiceSymbol symbol;

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    TownLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        symbol = new ServiceSymbol(sheet.pen(), sheet.fonts().bold());
    }

    /**
     * Get the altitude of a town, as it is written.
     * 
     * @param town The station of the town.
     * @return The altitude, in meters.
     */
    static String getAltitude(Station town)
    {
        return Long.toString(Math.round(town.altitude() / 10) * 10);
    }

    /**
     * Draw the plate of the town, at the first free place, with its services under it.
     */
    void drawTown()
    {
        final double unit = sheet.unit();
        final Station town = sheet.resort().stations().get(0);
        final String name = sheet.words().getUpper(sheet.resort().name());
        final double width = sheet.fonts().bold().getWidth(name, NAME_SIZE * unit)
                             + sheet.fonts().regular().getWidth(getAltitude(town), ALTITUDE_SIZE * unit)
                             + 33 * unit;
        final double height = 31 * unit;
        final double bottom = getBottom(town);
        for (final double[] place : PLACES)
        {
            final double x = Maths.clamp(sheet.getX(town.x(), town.y()) + (place[0] - 0.5) * width,
                                         6,
                                         sheet.pen().getWidth() - width - 6);
            final double y = Math.min(sheet.pen().getHeight() - height - 6, bottom + place[1] * unit);
            final Box all = new Box(x, y, width, height + 24 * unit);
            if (sheet.room().isFree(all) && !sheet.isUnderLift(all))
            {
                drawPlate(new Box(x, y, width, height), name, getAltitude(town));
                sheet.room().take(all);
                return;
            }
        }
    }

    /**
     * Draw the services of the mountain, around their stations.
     */
    void drawServices()
    {
        sheet.resort().services().stream().filter(service -> service.station() > 0).forEach(this::drawService);
    }

    /**
     * Get the line of the lowest building of the town.
     * 
     * @param town The station of the town.
     * @return The line, in pixels.
     */
    private double getBottom(Station town)
    {
        double bottom = sheet.getY(town.x(), town.y());
        for (final Building building : sheet.resort().town().buildings())
        {
            if (Maths.length(building.x() - town.x(), building.y() - town.y()) < RADIUS * 1.2)
            {
                bottom = Math.max(bottom, sheet.getY(building.x(), building.y()));
            }
        }
        return bottom;
    }

    /**
     * Draw the plate of the town.
     * 
     * @param box Its place.
     * @param name The name of the town.
     * @param altitude Its altitude.
     */
    private void drawPlate(Box box, String name, String altitude)
    {
        final double unit = sheet.unit();
        final Outline plate = Outline.roundBox(box, 6 * unit);
        final OutlineFont bold = sheet.fonts().bold();
        final double x = box.x() + 12 * unit;
        final double y = box.y() + 23 * unit;
        sheet.pen().fill(plate, Placement.NONE, Sheet.HALO);
        sheet.pen().draw(plate, Placement.NONE, 1.6 * unit, Sheet.NAVY);
        sheet.write(name, bold, NAME_SIZE, Sheet.NAVY, x, y);
        sheet.write(altitude,
                    sheet.fonts().regular(),
                    ALTITUDE_SIZE,
                    Sheet.NAVY,
                    x + bold.getWidth(name, NAME_SIZE * unit) + 9 * unit,
                    y);
        double symbolX = box.x() + 20 * unit;
        for (final Service service : sheet.resort().services())
        {
            if (service.station() == 0)
            {
                symbol.draw(service.kind(), Placement.at(symbolX, box.getBottom() + 12 * unit, unit));
                symbolX += 21 * unit;
            }
        }
    }

    /**
     * Draw a service at the first free place around its station.
     * 
     * @param service The service.
     */
    private void drawService(Service service)
    {
        final double unit = sheet.unit();
        final Station station = sheet.resort().stations().get(service.station());
        for (final double[] place : SERVICE_PLACES)
        {
            final double x = sheet.getX(station.x(), station.y()) + place[0] * unit;
            final double y = sheet.getY(station.x(), station.y()) + place[1] * unit;
            final Box box = Box.around(x, y, 9 * unit);
            if (sheet.room().isFree(box) && !sheet.isUnderLift(box))
            {
                symbol.draw(service.kind(), Placement.at(x, y, unit));
                sheet.room().take(box);
                return;
            }
        }
    }
}
