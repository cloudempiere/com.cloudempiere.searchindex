/**********************************************************************
* Copyright (C) Contributors                                          *
*                                                                     *
* This program is free software; you can redistribute it and/or       *
* modify it under the terms of the GNU General Public License         *
* as published by the Free Software Foundation; either version 2      *
* of the License, or (at your option) any later version.              *
*                                                                     *
* This program is distributed in the hope that it will be useful,     *
* but WITHOUT ANY WARRANTY; without even the implied warranty of      *
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the        *
* GNU General Public License for more details.                        *
*                                                                     *
* You should have received a copy of the GNU General Public License   *
* along with this program; if not, write to the Free Software         *
* Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,          *
* MA 02110-1301, USA.                                                 *
*                                                                     *
* Contributors:                                                       *
* - CloudEmpiere                                                      *
**********************************************************************/
package com.cloudempiere.searchindex.api;

/**
 * One search result: the record found and its relevance.
 *
 * @param tableId      AD_Table_ID of the record
 * @param recordId     ID of the record
 * @param rank         relevance; higher is better
 * @param htmlHeadline matching text with the hits marked in HTML, or null
 */
public record SearchHit(int tableId, int recordId, double rank, String htmlHeadline) {
}
