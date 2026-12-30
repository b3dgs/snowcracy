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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.resort.Peak;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Text;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link Neighbor} and the area of a neighbor.
 */
final class NeighborTest
{
    /** The width of the views, in pixels. */
    private static final int WIDTH = 640;
    /** The height of the views, in pixels. */
    private static final int HEIGHT = 360;
    /** The name of a resort. */
    private static final Text HOME = new Text("town.0");

    /**
     * Get how much two columns differ.
     * 
     * @param first The pixels of the first picture.
     * @param x The column on it.
     * @param second The pixels of the second picture.
     * @param column The column on it.
     * @return The mean difference of a channel, from 0 to 255.
     */
    private static double compare(int[] first, int x, int[] second, int column)
    {
        long sum = 0;
        for (int y = 0; y < HEIGHT; y++)
        {
            final int a = first[y * WIDTH + x];
            final int b = second[y * WIDTH + column];
            for (int shift = 0; shift < 24; shift += 8)
            {
                sum += Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF));
            }
        }
        return sum / (3.0 * HEIGHT);
    }

    /**
     * Create the test.
     */
    NeighborTest()
    {
        super();
    }

    /**
     * Test that an area always has the same neighbors, one or two beside it and one behind its ridge, on their own sides and with their own names, and that
     * both ways to them exist.
     */
    @Test
    void testCreateAll()
    {
        int two = 0;
        int far = 0;
        for (long seed = 0; seed < 100; seed++)
        {
            final List<Neighbor> neighbors = Neighbor.createAll(MapSettings.of(seed), HOME);
            assertEquals(neighbors, Neighbor.createAll(MapSettings.of(seed), HOME));
            final Set<Integer> sides = new HashSet<>();
            final Set<Text> names = new HashSet<>(List.of(HOME));
            for (final Neighbor neighbor : neighbors)
            {
                if (neighbor.isOpposite())
                {
                    assertFalse(neighbor.far());
                    assertEquals(MapSettings.of(seed).exposure().getOpposite(), neighbor.settings().exposure());
                }
                else
                {
                    assertEquals(1, Math.abs(neighbor.side()));
                    assertEquals(MapSettings.of(seed).exposure(), neighbor.settings().exposure());
                }
                assertTrue(sides.add(Integer.valueOf(neighbor.side())));
                assertTrue(names.add(neighbor.name()));
                assertTrue(neighbor.isFree() || neighbor.share() > 0 && neighbor.share() < 1);
                assertFalse(neighbor.isFree() && neighbor.isOpposite());
                two += neighbor.isFree() ? 0 : 1;
                assertNotEquals(seed, neighbor.settings().seed());
                far += neighbor.far() ? 1 : 0;
            }
            two -= 2;
            assertTrue(neighbors.get(neighbors.size() - 1).isOpposite());
            assertEquals(3, neighbors.size());
        }
        assertTrue(two > 30 && two < 90);
        assertTrue(far > 40);
    }

    /**
     * Test that the picture of a neighbor goes on from the one of the player on both sides, over a pass and over a far
     * valley: the columns on both sides of the fold are as close as two columns of the same picture.
     * 
     * @param side The side of the neighbor.
     * @param far Whether it is in a far valley.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1, false", "-1, true"
    })
    void testFold(int side, boolean far)
    {
        final PisteMap home = TestArea.create(Start.DEVELOPED);
        final int[] first = home.createView(WIDTH, HEIGHT).drawGround(new Look(SnowDepths.DEEP, 0));
        final MapSettings settings = MapSettings.of(7);
        final Neighbor neighbor = new Neighbor(side, far, settings, new Text("town.3"), 0.6);
        final PisteMap map = home.createNeighbor(neighbor);
        final int[] second = map.createView(WIDTH, HEIGHT).drawGround(new Look(SnowDepths.DEEP, 0));

        final int edge = side > 0 ? WIDTH - 1 : 0;
        final double fold = compare(first, edge, second, WIDTH - 1 - edge);
        final double inside = compare(first, edge, first, edge - side)
                              + compare(second, WIDTH - 1 - edge, second, WIDTH - 1 - edge + side);
        assertTrue(fold < inside, "The fold is seen: " + fold + " against " + inside);
        assertTrue(compare(first, WIDTH / 2, second, WIDTH / 2) > fold, "The mountain is another one");

        final Resort resort = map.getEditor().getResort();
        assertEquals(neighbor.name(), resort.name());
        assertFalse(resort.lifts().isEmpty());
        assertFalse(resort.runs().isEmpty());
        final Terrain ground = home.getTerrain();
        assertEquals(ground.getBase(), map.getTerrain().getBase());
        assertEquals(ground.getMapRise(), map.getTerrain().getMapRise());
        assertEquals(side, map.getTerrain().getPanel());

        // What the player sees does not change when the map unfolds.
        assertArrayEquals(first, home.createView(WIDTH, HEIGHT).drawGround(new Look(SnowDepths.DEEP, 0)));
    }

    /**
     * Test that a free mountain has a village and nothing else.
     */
    @Test
    void testFree()
    {
        final PisteMap home = TestArea.create(Start.DEVELOPED);
        final Neighbor neighbor = new Neighbor(1, true, MapSettings.of(7), new Text("town.3"), 0);
        final Resort resort = home.createNeighbor(neighbor).getEditor().getResort();

        assertTrue(neighbor.isFree());
        assertEquals(neighbor.name(), resort.name());
        assertTrue(resort.lifts().isEmpty());
        assertTrue(resort.runs().isEmpty());
        assertEquals(1, resort.stations().size());
    }

    /**
     * Test that the opposite valley is behind the ridge of the area: the same summits, with the same names and the same
     * altitudes, on the other side of the picture.
     */
    @Test
    void testOpposite()
    {
        final PisteMap home = TestArea.create(Start.DEVELOPED);
        final List<Neighbor> neighbors = home.getNeighbors();
        final Neighbor neighbor = neighbors.get(neighbors.size() - 1);
        final PisteMap map = home.createNeighbor(neighbor);
        final Terrain ground = map.getTerrain();
        assertTrue(ground.isOpposite());
        assertFalse(home.getTerrain().isOpposite());
        assertEquals(home.getTerrain().getBase(), ground.getBase());

        final Resort resort = map.getEditor().getResort();
        assertEquals(neighbor.name(), resort.name());
        assertFalse(resort.lifts().isEmpty());
        assertFalse(resort.runs().isEmpty());
        int same = 0;
        for (final Peak peak : resort.peaks())
        {
            for (final Peak other : home.getEditor().getResort().peaks())
            {
                if (peak.name().equals(other.name()))
                {
                    assertEquals(other.altitude(), peak.altitude());
                    assertEquals(Terrain.SIZE - other.x(), peak.x(), 500, "Left and right are swapped");
                    same++;
                }
            }
        }
        assertTrue(same >= 2, "Summits of the ridge seen from both sides: " + same);
    }
}
