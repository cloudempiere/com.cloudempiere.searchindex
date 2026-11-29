package com.cloudempiere.searchindex.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.cloudempiere.searchindex.api.SearchHit;
import com.cloudempiere.searchindex.util.ISearchResult;

/**
 * Unit tests for the conversion of provider results into {@link SearchHit}s (ADR-012).
 * No database: the provider lookup is not exercised here.
 */
@Tag("unit")
public class SearchIndexServiceImplTest {

	/** Result without database access; the provider's own result class reads the database for its label. */
	private static ISearchResult result(int tableId, int recordId, double rank, String headline) {
		return new ISearchResult() {
			public int getAD_Table_ID() { return tableId; }
			public void setAD_Table_ID(int AD_Table_ID) { throw new UnsupportedOperationException(); }
			public int getRecord_ID() { return recordId; }
			public void setRecord_ID(int Record_ID) { throw new UnsupportedOperationException(); }
			public double getRank() { return rank; }
			public void setRank(double r) { throw new UnsupportedOperationException(); }
			public String getHtmlHeadline() { return headline; }
			public void setHtmlHeadline(String htmlHeadline) { throw new UnsupportedOperationException(); }
			public String getLabel() { throw new AssertionError("the label must not be read: it queries the database"); }
		};
	}

	@Test
	public void copiesEveryFieldAndKeepsTheProviderOrder() {
		List<SearchHit> hits = SearchIndexServiceImpl.toHits(Arrays.asList(
				result(208, 134, 0.9, "<b>Oak</b> tree"),
				result(208, 50, 0.4, null)));

		assertThat(hits).extracting(SearchHit::recordId).containsExactly(134, 50);
		SearchHit first = hits.get(0);
		assertThat(first.tableId()).isEqualTo(208);
		assertThat(first.rank()).isEqualTo(0.9);
		assertThat(first.htmlHeadline()).isEqualTo("<b>Oak</b> tree");
		assertThat(hits.get(1).htmlHeadline()).isNull();
	}

	@Test
	public void noResultsGiveAnEmptyListNeverNull() {
		assertThat(SearchIndexServiceImpl.toHits(null)).isEmpty();
		assertThat(SearchIndexServiceImpl.toHits(new ArrayList<>())).isEmpty();
	}

	@Test
	public void skipsNullEntries() {
		List<SearchHit> hits = SearchIndexServiceImpl.toHits(Arrays.asList(null, result(208, 7, 0.1, null)));

		assertThat(hits).extracting(SearchHit::recordId).containsExactly(7);
	}

	@Test
	public void theHitsCannotBeChanged() {
		List<SearchHit> hits = SearchIndexServiceImpl.toHits(Arrays.asList(result(208, 7, 0.1, null)));

		assertThatThrownBy(() -> hits.add(new SearchHit(208, 8, 0.2, null)))
				.isInstanceOf(UnsupportedOperationException.class);
	}
}
