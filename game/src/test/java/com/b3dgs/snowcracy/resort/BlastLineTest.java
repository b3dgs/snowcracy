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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the blasting lines of a {@link ResortEditor} and {@link BlastCover}.
 */
final class BlastLineTest
{
    /** The resort. */
    private final ResortEditor editor = TestArea.create(Start.DEVELOPED).getEditor();
    /** The ends of a line that can be planned. */
    private final List<GroundPoint> ends = TestBlast.findEnds(editor, TestArea.TERRAIN, line -> line.drops().size());

    /**
     * Create the test.
     */
    BlastLineTest()
    {
        super();
    }

    /**
     * Test that the charges are dropped where the ground is steep and away from each other, and that there are few
     * pylons.
     */
    @Test
    void testLine()
    {
        final BlastDraft draft = editor.draftBlast(ends);
        final BlastLine line = draft.line();
        assertEquals(Problem.NONE, draft.problem());
        assertEquals(ends, line.getLine());
        assertTrue(line.length() >= 700, "With the slope: " + line.length());
        assertFalse(line.drops().isEmpty());
        for (final Station drop : line.drops())
        {
            assertTrue(TestArea.TERRAIN.getSlope(drop.x(), drop.y()) >= BlastCover.STEEP);
            final long close = line.drops()
                                   .stream()
                                   .filter(other -> other.getPoint().getDistance(drop.getPoint()) < 140)
                                   .count();
            assertEquals(1, close, "Only itself");
        }
        final List<GroundPoint> pylons = line.getPylons();
        assertEquals(4, pylons.size());
        for (int i = 1; i < pylons.size(); i++)
        {
            assertTrue(pylons.get(i).getDistance(pylons.get(i - 1)) <= 320);
        }
        assertTrue(line.getTop() >= line.points().get(0).altitude());
    }

    /**
     * Test why a line cannot be planned.
     */
    @Test
    void testProblems()
    {
        final GroundPoint first = ends.get(0);
        final GroundPoint last = ends.get(1);
        assertEquals(Problem.SHORT, editor.draftBlast(List.of(first, first.mix(last, 0.1))).problem());
        assertEquals(Problem.LONG_CABLE, editor.draftBlast(List.of(first, last, first, last, first)).problem());
        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        final BlastDraft flat = editor.draftBlast(List.of(town, new GroundPoint(town.x() + 120, town.y())));
        assertEquals(Problem.NO_SLOPE, flat.problem());
        assertThrows(IllegalArgumentException.class, () -> editor.add(flat));
        final List<GroundPoint> lift = editor.getResort().getLine(editor.getResort().lifts().get(0));
        final GroundPoint middle = lift.get(0).mix(lift.get(lift.size() - 1), 0.5);
        final List<GroundPoint> across = List.of(new GroundPoint(middle.x() - 200, middle.y() - 30),
                                                 new GroundPoint(middle.x() + 200, middle.y() + 30));
        final Problem crossing = editor.draftBlast(across).problem();
        assertTrue(crossing == Problem.CROSSING || crossing == Problem.CABLE, crossing.name());
        editor.setPurse((plan, next) -> false);
        assertEquals(Problem.MONEY, editor.draftBlast(ends).problem());
    }

    /**
     * Test that a line is planned, kept through the other changes, saved, undone and removed.
     */
    @Test
    void testEditor()
    {
        final BlastLine line = TestBlast.add(editor, TestArea.TERRAIN);
        assertEquals(List.of(line), editor.getResort().blasts());
        editor.setGrade(0, Grade.BLACK);
        editor.removeLift(editor.getResort().lifts().size() - 1);
        assertEquals(List.of(line), editor.getResort().blasts());

        final StateWriter file = new StateWriter();
        editor.write(file);
        final ResortEditor other = TestArea.create(Start.DEVELOPED).getEditor();
        other.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        assertEquals(List.of(line), other.getResort().blasts());

        editor.removeBlast(0);
        assertTrue(editor.getResort().blasts().isEmpty());
        editor.undo();
        assertEquals(List.of(line), editor.getResort().blasts());
    }

    /**
     * Test that a line makes the run under it safe, and not the ones far from it nor over it.
     */
    @Test
    void testCover()
    {
        final BlastCover cover = new BlastCover(TestArea.TERRAIN);
        final Resort resort = editor.getResort();
        final List<GroundPoint> best = TestBlast.findEnds(editor,
                                                          TestArea.TERRAIN,
                                                          line -> (int) resort.runs()
                                                                              .stream()
                                                                              .filter(run -> cover.isSafe(run.path(),
                                                                                                          List.of(line)))
                                                                              .count());
        final BlastLine line = editor.draftBlast(best).line();
        int safe = 0;
        for (final Run run : resort.runs())
        {
            assertFalse(cover.isSafe(run.path(), List.of()), "Nothing was blasted");
            if (cover.isSafe(run.path(), List.of(line)))
            {
                safe++;
                final BlastLine low = new BlastLine(line.points(),
                                                    List.of(line.drops()
                                                                .stream()
                                                                .map(drop -> new Station(drop.x(), drop.y(), 0))
                                                                .toArray(Station[]::new)),
                                                    line.length());
                assertFalse(cover.isSafe(run.path(), List.of(low)), "The snow over it stays");
            }
        }
        assertTrue(safe > 0 && safe < resort.runs().size(), safe + " runs");
    }
}
