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
package com.b3dgs.snowcracy.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link BlastNotes} and {@link BlastText}.
 */
final class BlastNotesTest
{
    /** The texts. */
    private final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, 1280, 800);

    /**
     * Create the test.
     */
    BlastNotesTest()
    {
        super();
    }

    /**
     * Get what is told, in the reference language, each language complete and with as many lines.
     * 
     * @param told Adds the lines.
     * @return The lines.
     */
    private static List<String> tell(BiConsumer<BlastNotes, List<String>> told)
    {
        final List<String> reference = new ArrayList<>();
        told.accept(new BlastNotes(Strings.load(Game.createResources(), Strings.REFERENCE)), reference);
        for (final String language : Strings.LANGUAGES)
        {
            final List<String> lines = new ArrayList<>();
            told.accept(new BlastNotes(Strings.load(Game.createResources(), language)), lines);
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            assertEquals(reference.size(), lines.size());
        }
        return reference;
    }

    /**
     * Test that the panel leads from the first click to the last one, and that the card tells the line and its price.
     */
    @Test
    void testDraft()
    {
        final Season season = TestArea.createSeason(map, true);
        final Planning planning = new Planning(map.getEditor(), view);
        final BlastText card = new BlastText(strings, season.getBlasts().getRules());
        card.setPrices(season.getBudget().getPrices());
        card.read(planning);
        assertNull(card.getPicture());

        planning.choose(Tool.BLAST);
        card.read(planning);
        assertNotNull(card.getPicture());
        assertEquals(List.of(strings.get("hint.blast_first")),
                     tell((notes, lines) -> notes.addDraft(lines, planning, season)));
        final List<GroundPoint> ends = TestBlast.findEnds(map.getEditor(),
                                                          TestArea.TERRAIN,
                                                          line -> line.drops().size());
        planning.move(view.getX(ends.get(0)), view.getY(ends.get(0)));
        planning.click();
        assertEquals(strings.get("hint.blast_next"),
                     tell((notes, lines) -> notes.addDraft(lines, planning, season)).get(0));
        planning.move(view.getX(ends.get(1)), view.getY(ends.get(1)));
        final List<String> told = tell((notes, lines) -> notes.addDraft(lines, planning, season));
        assertEquals(3, told.size(), told.toString());
        card.read(planning);
        final double length = planning.getBlast().line().length();
        assertEquals(CardText.group(season.getBudget().getPrices().getBlastCost(length)),
                     card.getValues().get(card.getValues().size() - 1));
        planning.click();
        assertEquals(strings.get("hint.blast_end"),
                     tell((notes, lines) -> notes.addDraft(lines, planning, season)).get(0));
    }

    /**
     * Test that the panel tells what a built line does today.
     */
    @Test
    void testStatus()
    {
        TestBlast.add(map.getEditor(), TestArea.TERRAIN);
        final Season season = TestArea.createSeason(map, true);
        final Planning planning = new Planning(map.getEditor(), view);
        TestBlast.select(planning, view);
        assertEquals(strings.get("type.blast"), tell((notes, lines) -> notes.addLine(lines, planning, season)).get(0));
        assertEquals(1, tell((notes, lines) -> notes.addStatus(lines, season, 0)).size());

        season.toggle(Automation.BLASTING);
        while (!season.getBlasts().isReady(0))
        {
            season.setSpeed(Pace.FLYING);
            season.update(0.1, false);
        }
        assertEquals(List.of(strings.get("status.blast_ready")),
                     tell((notes, lines) -> notes.addStatus(lines, season, 0)));
        season.getBlasts().fire(0);
        assertEquals(List.of(strings.get("status.blast_done")),
                     tell((notes, lines) -> notes.addStatus(lines, season, 0)));
    }
}
