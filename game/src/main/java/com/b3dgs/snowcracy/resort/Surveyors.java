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

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * What finds the ways on the ground of an area.
 * 
 * @param lifts Measures the lifts.
 * @param runs Finds the runs.
 * @param trails Finds the cross-country ski trails.
 * @param blasts Measures the blasting lines.
 */
record Surveyors(LiftSurveyor lifts, RunSurveyor runs, NordicSurveyor trails, BlastSurveyor blasts)
{
    /**
     * Create what finds the ways.
     * 
     * @param survey The ground.
     */
    Surveyors(Survey survey)
    {
        this(new LiftSurveyor(survey),
             new RunSurveyor(survey, Pause.NONE),
             new NordicSurveyor(survey, Pause.NONE),
             new BlastSurveyor(survey));
    }
}
