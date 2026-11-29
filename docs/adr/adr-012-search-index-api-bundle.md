# ADR-012: Search Index API Bundle

**Status:** Accepted
**Date:** 2026-11-29
**Issue:** CLD-2898 (parent CLD-2897)
**Deciders:** Norbert Bede
**Supersedes:** [ADR-008](./adr-008-search-service-layer.md) in the parts listed under *Relation to ADR-008*

## Context

### Background

Two other plugins call the search index directly:

| Consumer | Class | What it calls |
|---|---|---|
| REST (`com.trekglobal.idempiere.rest.api`) | `DefaultQueryConverter`, `ProductAttributeQueryConverter`, `IQueryConverter` | `MSearchIndex.get` / `getAD_SearchIndexProvider_ID` → `SearchIndexUtils.getSearchIndexProvider` → `provider.getSearchResults(..., TS_RANK, ...)` |
| GraphQL (`com.cloudempiere.graphql`) | `SearchIndexLookup`, `SearchProductQueries` | the same three steps |

Both import `com.cloudempiere.searchindex.indexprovider`, `.model` and `.util` as mandatory packages, and REST imports them with no version. So:

- REST cannot start without this plugin. Identity, the ops REST endpoints and GraphQL depend on REST, so they cannot start without it either.
- The REST bundle is our fork of upstream idempiere-rest, and the search code sits inside upstream classes (`IQueryConverter`, `DefaultQueryConverter`).
- The consumers depend on internal classes (models, the provider factory), not on a contract.

This breaks boundary rule #5 (capabilities talk through OSGi service interfaces) and bundle rule B1 (imports between plugins carry a version range).

[ADR-008](./adr-008-search-service-layer.md) planned an `ISearchIndexService`, but it was never built: there is no service package in the code (checked on 2026-11-29), although the ADR file says *Implemented*.

### Requirements

- REST and GraphQL start, and answer requests without search, when this plugin is not installed.
- They depend on a small, versioned contract and on no class of the implementation.
- The implementation can change without a new release of REST or GraphQL.

## Decision Drivers

- Plugins start in isolation (boundary rules #5 and #7)
- Less fork divergence in the REST plugin
- No change in search behaviour for the current callers
- As little new machinery as possible

## Considered Options

### Option 1: A separate API bundle (chosen)

**Description:** New bundle `com.cloudempiere.searchindex.api` holds only the contract: `ISearchIndexService` and the `SearchHit` value. Its only dependency is `org.adempiere.base`. The search index bundle implements the interface as a DS component.

**Pros:**
- Consumers can start with only the API bundle installed. The implementation can be absent.
- The contract cannot reach into models or the database, because the bundle has no access to them.
- A small bundle that rarely changes. Its version moves only when the contract changes.

**Cons:**
- One more bundle and feature to build and publish.

**Cost/Effort:** Low

### Option 2: A contract package inside the search index bundle

**Description:** Export `com.cloudempiere.searchindex.service` from the existing bundle.

**Pros:**
- No new bundle.

**Cons:**
- The consumers' import is satisfied only by the search index bundle, so it must still be installed for REST to start. The main problem stays.

**Cost/Effort:** Low

### Option 3: Keep the direct imports and mark them `resolution:=optional`

**Description:** Change only the manifests of the consumers.

**Pros:**
- No new code.

**Cons:**
- The consumers still compile against internal classes, and they fail with `NoClassDefFoundError` at the first search call when the plugin is missing, unless every call site is guarded.
- The upstream REST classes keep the CloudEmpiere code.

**Cost/Effort:** Low, but fragile

## Decision

Option 1.

- **Bundle** `com.cloudempiere.searchindex.api`, exporting `com.cloudempiere.searchindex.api;version="14.0.0"`. Its only dependency is `Require-Bundle: org.adempiere.base;bundle-version="[14.0.0,15.0.0)"`. It has no DS components and no database access.
  - The contract itself uses only `java.util`. The core dependency follows docs.idempiere.org, *OSGi background*: "Every iDempiere plug-in must include it in its dependency list." (The glossary scopes this rule to plug-ins that use core, so the rule could be read either way; we follow the stricter reading.) Core is present in every runtime, so the dependency costs nothing.
- **Contract** `ISearchIndexService`:
  - `searchByTransactionCode(ctx, transactionCode, query, advanced, trxName)`
  - `searchByIndexName(ctx, searchIndexName, query, advanced, trxName)`
  - Both return `List<SearchHit>`, never null. The list is empty when the index does not exist or has no provider.
  - `isIndexPopulated(ctx, transactionCode, trxName)`: whether the index holds any row for the tenant. GraphQL uses it to fall back to a LIKE search while an index is not built yet, as it did with the provider's own `isIndexPopulated` (added under CLD-2899, before the contract was first published, so the export stays `14.0.0`).
- **Result** `SearchHit(tableId, recordId, rank, htmlHeadline)`, an immutable record. It has no label: `ISearchResult.getLabel()` queries the database for each result, and no consumer reads it.
- **Implementation** `com.cloudempiere.searchindex.service.SearchIndexServiceImpl`, a DS component in the search index bundle, not exported. It does what the consumers do today: `MSearchIndex` lookup, `SearchIndexUtils.getSearchIndexProvider`, `SearchType.TS_RANK`.
- **Lookup by consumers:** `Service.locator().locate(ISearchIndexService.class).getService()`, checked for null on each call. This works from classes that are not DS components, such as the Jersey-managed REST converters, so no ServiceTracker class is needed.
- **Consumer imports:** `Import-Package: com.cloudempiere.searchindex.api;version="[14.0.0,15.0.0)"`.
- **p2:** feature `com.cloudempiere.searchindex.api.feature` contains only the API bundle. `com.cloudempiere.searchindex.feature` includes it. Both are in the p2 category. Consumer features require the API feature only (CLD-2900).

## Relation to ADR-008

ADR-008 is replaced in these points:

| ADR-008 | ADR-012 |
|---|---|
| Interface in the search index bundle (`com.cloudempiere.searchindex.service`) | Interface in its own bundle |
| `SearchIndexServiceTracker` with a static accessor in REST | `Service.locator()` with a null check, no tracker |
| `convertResultsToSQLJoin()`, `validateSearchAccess()`, `sanitizeSearchQuery()` on the service | Not in the contract. The SQL join stays with the consumer; access checks and sanitising stay in the provider |
| Result caching, rate limiting, metrics | Not part of this decision. They can be added inside the implementation later without changing the contract |

## Consequences

### Good

- REST, identity, ops and GraphQL can start without the search index plugin once they are moved to the contract (CLD-2899).
- The search code can leave the upstream REST classes.
- Consumers have a versioned contract instead of internal classes.

### Bad

- One more bundle and feature in this repo.
- Until CLD-2899 is merged, REST and GraphQL still import the internal packages, so those packages stay exported.

### Neutral

- Search behaviour is unchanged: the same lookup and `TS_RANK`.

## Implementation

| Step | Where | Issue |
|---|---|---|
| API bundle, implementation, feature, unit test | this repo | CLD-2898 |
| REST and GraphQL use the service | REST plugin, GraphQL plugin | CLD-2899 |
| Feature `<requires>`, version ranges | plugin features | CLD-2900 |

Tests: `SearchIndexServiceImplTest` (unit, no database) covers the conversion of provider results into hits.

## References

- docs.idempiere.org, plugin development: [OSGi background](https://docs.idempiere.org/docs/basic-development/plugin-development/osgi/osgi-background) (org.adempiere.base, singleton), [OSGi glossary](https://docs.idempiere.org/docs/basic-development/plugin-development/osgi/osgi-glossary) (Service-Component, lazy activation, Import-Package), [annotations instead of XML](https://docs.idempiere.org/docs/basic-development/plugin-development/annotations-instead-xml), [distributing plug-ins](https://docs.idempiere.org/docs/basic-development/plugin-development/distributing-plugins) (`update-prd.sh`). The site says nothing on `Service.locator()` null handling, import version ranges or nested features; those follow the OSGi specification and our bundle rules (B1)

- Boundary rules: cloudempiere-workspace `docs/architecture/0-BOUNDARIES.md` (rules #5, #7)
- [ADR-004](./adr-004-rest-api-odata-integration.md), [ADR-008](./adr-008-search-service-layer.md)
