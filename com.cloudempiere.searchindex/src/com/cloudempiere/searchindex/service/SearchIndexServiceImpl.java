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
package com.cloudempiere.searchindex.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import org.osgi.service.component.annotations.Component;

import com.cloudempiere.searchindex.api.ISearchIndexService;
import com.cloudempiere.searchindex.api.SearchHit;
import com.cloudempiere.searchindex.indexprovider.ISearchIndexProvider;
import com.cloudempiere.searchindex.indexprovider.ISearchIndexProvider.SearchType;
import com.cloudempiere.searchindex.model.MSearchIndex;
import com.cloudempiere.searchindex.util.ISearchResult;
import com.cloudempiere.searchindex.util.SearchIndexUtils;

/**
 * {@link ISearchIndexService} on the configured search index providers.
 * <p>
 * It does what REST and GraphQL do today themselves: find the index, create its provider and
 * search with {@link SearchType#TS_RANK}. Stateless; every call reads the index definition anew.
 */
@Component(service = ISearchIndexService.class)
public class SearchIndexServiceImpl implements ISearchIndexService {

	@Override
	public List<SearchHit> searchByTransactionCode(Properties ctx, String transactionCode, String query, boolean advanced, String trxName) {
		MSearchIndex searchIndex = MSearchIndex.get(ctx, transactionCode, trxName);
		if (searchIndex == null)
			return Collections.emptyList();
		return search(ctx, searchIndex.getAD_SearchIndexProvider_ID(), searchIndex.getSearchIndexName(), query, advanced, trxName);
	}

	@Override
	public List<SearchHit> searchByIndexName(Properties ctx, String searchIndexName, String query, boolean advanced, String trxName) {
		if (searchIndexName == null)
			return Collections.emptyList();
		int providerId = MSearchIndex.getAD_SearchIndexProvider_ID(ctx, searchIndexName, trxName);
		return search(ctx, providerId, searchIndexName, query, advanced, trxName);
	}

	@Override
	public boolean isIndexPopulated(Properties ctx, String transactionCode, String trxName) {
		MSearchIndex searchIndex = MSearchIndex.get(ctx, transactionCode, trxName);
		if (searchIndex == null || searchIndex.getAD_SearchIndexProvider_ID() <= 0)
			return false;
		ISearchIndexProvider provider = SearchIndexUtils.getSearchIndexProvider(ctx, searchIndex.getAD_SearchIndexProvider_ID(), null, trxName);
		return provider != null && provider.isIndexPopulated(ctx, searchIndex.getSearchIndexName(), trxName);
	}

	private List<SearchHit> search(Properties ctx, int providerId, String searchIndexName, String query, boolean advanced, String trxName) {
		if (providerId <= 0)
			return Collections.emptyList();
		ISearchIndexProvider provider = SearchIndexUtils.getSearchIndexProvider(ctx, providerId, null, trxName);
		if (provider == null)
			return Collections.emptyList();
		return toHits(provider.getSearchResults(ctx, searchIndexName, query, advanced, SearchType.TS_RANK, trxName));
	}

	/**
	 * Copy provider results into hits, keeping their order. The label is not copied:
	 * {@link ISearchResult#getLabel()} queries the database for each result.
	 *
	 * @param results provider results, or null
	 * @return the hits, never null
	 */
	static List<SearchHit> toHits(List<ISearchResult> results) {
		if (results == null || results.isEmpty())
			return Collections.emptyList();
		List<SearchHit> hits = new ArrayList<>(results.size());
		for (ISearchResult result : results) {
			if (result != null)
				hits.add(new SearchHit(result.getAD_Table_ID(), result.getRecord_ID(), result.getRank(),
						result.getHtmlHeadline()));
		}
		return Collections.unmodifiableList(hits);
	}
}
