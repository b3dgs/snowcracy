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
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.season.Season;

/**
 * The texts of the panel about what is neither a lift nor a run: the cross-country ski trails and the blasting lines.
 */
final class LineNotes
{
    /** The texts of the trails. */
    private final NordicText trails;
    /** The texts of the blasting lines. */
    private final BlastNotes blasts;

    /**
     * Create the texts.
     * 
     * @param strings The texts.
     */
    LineNotes(StringTable strings)
    {
        super();
        trails = new NordicText(strings);
        blasts = new BlastNotes(strings);
    }

    /**
     * Tell whether a tool draws one of them.
     * 
     * @param tool The tool.
     * @return <code>true</code> if it does.
     */
    static boolean isDrawn(Tool tool)
    {
        return tool == Tool.NORDIC || tool == Tool.BLAST;
    }

    /**
     * Tell about the one that is drawn.
     * 
     * @param lines The lines of the panel.
     * @param planning What the player is doing.
     * @param season The season.
     */
    void addDraft(List<String> lines, Planning planning, Season season)
    {
        if (planning.getTool() == Tool.NORDIC)
        {
            trails.addDraft(lines, planning, season);
        }
        else
        {
            blasts.addDraft(lines, planning, season);
        }
    }

    /**
     * Tell about the one that is selected.
     * 
     * @param lines The lines of the panel.
     * @param planning What the player is doing.
     * @param season The season.
     */
    void addSelected(List<String> lines, Planning planning, Season season)
    {
        if (BlastTool.getSelected(planning) == null)
        {
            trails.addTrail(lines, planning.getEditor().getResort(), planning.getSelection().index(), season);
        }
        else
        {
            blasts.addLine(lines, planning, season);
        }
    }

    /**
     * Tell whether the one that is selected is open today.
     * 
     * @param lines The lines of the panel.
     * @param season The season.
     * @param selection What is selected.
     */
    void addStatus(List<String> lines, Season season, Selection selection)
    {
        if (selection.kind() == Selection.Kind.TRAIL)
        {
            trails.addStatus(lines, season, selection.index());
        }
        else
        {
            blasts.addStatus(lines, season, selection.index());
        }
    }

    /**
     * Tell what the blasting lines do for the run that is selected.
     * 
     * @param lines The lines of the panel.
     * @param season The season.
     * @param selection What is selected, which can be something else.
     */
    void addRun(List<String> lines, Season season, Selection selection)
    {
        if (selection.kind() == Selection.Kind.RUN)
        {
            blasts.addRun(lines, season, selection.index());
        }
    }
}
