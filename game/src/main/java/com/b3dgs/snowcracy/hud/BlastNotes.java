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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.BlastDraft;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.BlastDays;
import com.b3dgs.snowcracy.season.Season;

/**
 * The texts of the panel about the blasting lines, and about the runs they keep open.
 */
final class BlastNotes
{
    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts.
     */
    BlastNotes(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell about the line that is drawn.
     * 
     * @param lines The lines of the panel.
     * @param planning What the player is doing.
     * @param season The season.
     */
    void addDraft(List<String> lines, Planning planning, Season season)
    {
        final BlastDraft draft = planning.getBlast();
        final String key;
        if (planning.getPoints().isEmpty())
        {
            key = "hint.blast_first";
        }
        else
        {
            key = planning.getEnd() == null ? "hint.blast_next" : "hint.blast_end";
        }
        lines.add(strings.get(key));
        if (draft != null)
        {
            final boolean still = planning.getPoints().size() == 1
                                  && planning.getPoints().get(0).equals(planning.getTarget());
            if (draft.problem() != Problem.NONE && !still)
            {
                lines.add(strings.get(draft.problem().getKey()));
            }
            addUse(lines, planning, draft.line(), season);
        }
    }

    /**
     * Tell about the line that is selected.
     * 
     * @param lines The lines of the panel.
     * @param planning What the player is doing.
     * @param season The season.
     */
    void addLine(List<String> lines, Planning planning, Season season)
    {
        lines.add(strings.get("type.blast"));
        final BlastLine line = BlastTool.getSelected(planning);
        if (line != null)
        {
            addUse(lines, planning, line, season);
        }
    }

    /**
     * Tell what a line is for.
     * 
     * @param lines The lines of the panel.
     * @param planning What the player is doing.
     * @param line The line.
     * @param season The season.
     */
    private void addUse(List<String> lines, Planning planning, BlastLine line, Season season)
    {
        if (!line.drops().isEmpty())
        {
            final BlastDays blasts = season.getBlasts();
            final int safe = blasts.getSafe(planning.getEditor().getResort(), List.of(line)).size();
            lines.add(format("info.blast_safe", Integer.toString(safe)));
            lines.add(format("info.blast_price", CardText.group(blasts.getRules().getCost(line.drops().size()))));
        }
    }

    /**
     * Tell whether a line can work today.
     * 
     * @param lines The lines of the panel.
     * @param season The season.
     * @param index The index of the line.
     */
    void addStatus(List<String> lines, Season season, int index)
    {
        final BlastDays blasts = season.getBlasts();
        final Status status = blasts.getStatus(index);
        if (status == Status.PLANNED)
        {
            final Operation operation = season.getOperation();
            final BlastLine planned = operation.getResort().blasts().get(index);
            new WorkText(strings).add(lines, operation.getWorks().getProgress(planned), season.isWinter());
        }
        else if (status == Status.SEASON)
        {
            final int first = season.getRules().calendar().winter().first();
            lines.add(format(status.getKey(), new SeasonText(strings).getDay(first)));
        }
        else if (blasts.isFired(index))
        {
            lines.add(strings.get("status.blast_done"));
        }
        else if (status == Status.OPEN)
        {
            lines.add(strings.get(blasts.isReady(index) ? "status.blast_ready" : "status.blast_quiet"));
        }
        else
        {
            lines.add(strings.get(status.getKey()));
        }
    }

    /**
     * Tell what the lines do, or could do, for a run.
     * 
     * @param lines The lines of the panel.
     * @param season The season.
     * @param index The index of the run.
     */
    void addRun(List<String> lines, Season season, int index)
    {
        final Operation operation = season.getOperation();
        final Run run = operation.getResort().runs().get(index);
        if (operation.getRun(index) == Status.AVALANCHE)
        {
            lines.add(strings.get("hint.blast_run"));
        }
        else if (operation.getRun(index) == Status.OPEN && season.getBlasts().isHelped(run))
        {
            lines.add(strings.get("status.blasted"));
        }
    }

    /**
     * Get a text with its values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
