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

import java.util.List;
import java.util.Properties;

/**
 * Full-text search over the search indexes, for plugins that must not depend on the
 * search index implementation (REST, GraphQL).
 * <p>
 * The search index plugin registers the implementation as an OSGi service. A caller looks it up
 * each time and handles its absence, so the caller still starts when the search index plugin is
 * not installed:
 * <pre>
 * ISearchIndexService search = Service.locator().locate(ISearchIndexService.class).getService();
 * if (search == null) { ... search is not available ... }
 * </pre>
 * Results are ranked by relevance (ts_rank), highest first, as the provider returns them.
 * Indexes of the context's tenant and of the System tenant are searched.
 *
 * @see <a href="https://github.com/cloudempiere/com.cloudempiere.searchindex/blob/master/docs/adr/adr-012-search-index-api-bundle.md">ADR-012</a>
 */
public interface ISearchIndexService {

	/**
	 * Search the index identified by its transaction code (AD_SearchIndex.TransactionCode).
	 *
	 * @param ctx             context; its AD_Client_ID selects the tenant
	 * @param transactionCode transaction code of the index
	 * @param query           search text
	 * @param advanced        true to read the query as a text search expression (operators, prefix search)
	 * @param trxName         transaction, or null
	 * @return the hits; empty when there is no active index with this code or it has no provider, never null
	 */
	List<SearchHit> searchByTransactionCode(Properties ctx, String transactionCode, String query, boolean advanced, String trxName);

	/**
	 * Search the index identified by its name (AD_SearchIndex.SearchIndexName).
	 *
	 * @param ctx             context; its AD_Client_ID selects the tenant
	 * @param searchIndexName name of the index
	 * @param query           search text
	 * @param advanced        true to read the query as a text search expression (operators, prefix search)
	 * @param trxName         transaction, or null
	 * @return the hits; empty when there is no active index with this name or it has no provider, never null
	 */
	List<SearchHit> searchByIndexName(Properties ctx, String searchIndexName, String query, boolean advanced, String trxName);

	/**
	 * Whether the index identified by its transaction code holds any row for the context's tenant
	 * or the System tenant. A caller can use it to tell "no match" from "the index is not built yet"
	 * and fall back to another search in the second case.
	 *
	 * @param ctx             context; its AD_Client_ID selects the tenant
	 * @param transactionCode transaction code of the index
	 * @param trxName         transaction, or null
	 * @return true when the index exists, has a provider and holds at least one row
	 */
	boolean isIndexPopulated(Properties ctx, String transactionCode, String trxName);
}
