# Jimmer Query

Use for typed Jimmer queries, filters, pagination, aggregates, tuple projections, base tables/window functions, and bulk update/delete.

## Workflow

1. Clarify data shape, filters, sorting, pagination, and return type.
2. Run project scan when package/style unknown:

```bash
scripts/scan-project.sh /path/to/project
```

3. Choose approach from table below.
4. Write only query methods called by current task.
5. Compile:

```bash
scripts/compile.sh /path/to/project
```

## Approach Table

| Need | Approach |
|---|---|
| Scalar/FK filters | `createQuery` + `TABLE` |
| Root has a matching to-many child | EXISTS/implicit subquery; `TABLE_EX` for an intentional collection join |
| Return entity/view | `.select(t.fetch(ViewClass.class))` or `.select(t)` |
| Aggregate/subquery/expression not entity property | `@TypedTuple` class or `Tuple2..TupleN` |
| Window functions / reuse of query result columns | `createBaseQuery` + `asBaseTable` |
| Nonstandard join condition | `WeakJoin` (`t.asTableEx().weakJoin(...)`) |
| Bulk update/delete | `createUpdate` / `createDelete` |
| Insert/upsert rows selected by a query | `createInsert` / `createUpsert` — see `jimmer-dml` |
| Page without exact count (scroll/typeahead) | `fetchSlice(limit, offset)` → `isTail` |
| Existence check | `exists()` — never `count() > 0` |
| Export/ETL over a large result (must not hold all rows) | `.stream()` (JDBC cursor) in try-with-resources/`use`; tune `jdbcFetchSize(n)`/`jdbcQueryTimeout(s)` per query |
| Bulk update whose new values are needed | `returning(...)` on the update (see jimmer-performance) |

Streaming constraint: a fetcher may use join-loaded associations, but an association needing a secondary select after root rows is rejected for `stream()` — such shapes need `execute()`.

## Java DSL Rules

- Method order: `.where()` -> `.groupBy()` -> `.orderBy()` -> `.select()`. `select()` is last.
- `.as("name")` does not exist inside Java DSL `select()`.
- Extract a table variable when a table constant is used more than once.
- Dynamic predicates: `eqIf`, `likeIf`, `geIf`, ... skip null **and empty string** operands; `whereIf(cond, ...)` and `orderByIf(cond, ...)` for conditional clauses.
- Use `LikeMode.ANYWHERE`, `START`, `END`, `EXACT` intentionally. The pattern is raw: caller-supplied `%`/`_` remain wildcards and Jimmer adds no `ESCAPE` clause. For literal search escape `\`, `%`, `_` with the database's default escape character (backslash on PostgreSQL/MySQL/H2; SQLite has none, so escaping does not work there without custom SQL). Since 0.12.4 (#1383) non-exact modes always append their own `%`, so an escaped trailing `\%` stays literal; before, a trailing `%` suppressed the appended wildcard.

```java
var t = DOMAIN_OBJECT_TABLE;
return sql().createQuery(t)
    .where(t.relatedObject().name().eqIf(relatedObjectName))
    .where(t.status().eqIf(status))
    .orderBy(t.createdAt().desc())
    .select(t.fetch(DomainObjectListView.class))
    .fetchPage(page, size);
```

Intentional collection join (use EXISTS instead when only testing membership; a join can duplicate roots):

```java
var t = DOMAIN_OBJECT_TABLE_EX;
return sql().createQuery(t)
    .where(t.labelObjects().id().in(labelObjectIds))
    .select(t.fetch(DomainObjectListView.class))
    .distinct()
    .fetchPage(page, size);
```

Subquery: `sql().createSubQuery(otherTable)` inside predicates (`exists`, `in`, scalar compare).

Global filters (logical delete, tenant `Filter`s) apply inside subqueries, and since 0.12.4 (#1203) also to joins and nested subqueries that appear only in a subquery's `select(...)`. A left-joined filtered target in a scalar-subquery selection then yields `null` (filter in `ON`); an inner join drops the row (filter in `WHERE`). Expect this when upgrading code that read hidden rows through a subquery selection; use the filter's behavior/disable API deliberately rather than a different join type.

## Base Tables (window functions, column reuse)

`createBaseQuery` builds a reusable inner query. Positional `addSelect` exposes `get_1()`, `get_2()`, ...; direct `.select(table).asBaseTable()` preserves the entity table type with direct property access. A typed-tuple mapper gives named columns. Fetchers still work on entity columns.

```java
var store = DOMAIN_OBJECT_TABLE;
BaseTable2<DomainObjectTable, NumericExpression<Integer>> baseTable = sql()
    .createBaseQuery(store)
    .addSelect(store)
    .addSelect(Expression.numeric().sql(
        Integer.class, "dense_rank() over(order by %e desc)", someExpression))
    .asBaseTable();

return sql().createQuery(baseTable)
    .where(baseTable.get_2().le(rankLimit))
    .select(baseTable.get_1().fetch(DomainObjectListView.class))
    .fetchPage(page, size);
```

Base queries support unions and pagination over the union.

Use `asCteBaseTable()` when a CTE is actually useful; check recursive/set-operation API and dialect support. Exported columns propagate from consumers. Do not confuse a base-table symbol with a loaded entity or a writable mutation target.

## Typed Tuple Rule

Use existing `Tuple2..TupleN` for small local projections; use `@TypedTuple` when a named reusable result/base-table contract improves the caller. Do not add a mapper for one scalar.

## Kotlin Note

In Kotlin DSL, `table` supports collection joins without `TableEx`; null-safe operators spelled ``eq?``, ``like?``, etc. return `null` for a null or empty-string operand and `where` ignores it; view type passed as `KClass<V>`. See `jimmer-kotlin`.

```kotlin
sqlClient.createQuery(DomainObject::class) {
    where(table.status `eq?` status)
    where(table.name `ilike?` namePart)
    where += table.labelObjects { id valueIn labelIds }   // implicit subquery (EXISTS), no root duplication
    orderBy(table.createdAt.desc(), table.id.asc())
    select(table.fetch(DomainObjectListView::class))
}.fetchPage(pageIndex, pageSize)
```

## Streaming and pagination checks

Page indexes start at zero. From 1.3.1, ordinary `fetchPage(0, size)` queries
read data first and skip the count if fewer than `size` rows match. A full page
still requires an exact count. Use a stable transaction snapshot when the result
and count must agree across concurrent writes.

Close streams with Java try-with-resources or Kotlin `use`; do not return an open JDBC stream after the service transaction closes. Driver fetch size is a hint, not a bound on total memory for arbitrary shapes. Test early close. Use a unique order tie-breaker for page/slice; handle empty filters deliberately (skipping a null predicate differs from `IS NULL`).

Sources: [query usage/streaming](https://babyfish-ct.github.io/jimmer-doc/docs/query/usage), [LikePattern](https://github.com/sleepkqq/jimmer/blob/main/project/jimmer-sql/src/main/java/org/babyfish/jimmer/sql/ast/impl/LikePattern.java), [base queries](https://babyfish-ct.github.io/jimmer-doc/docs/query/base-query), [implicit subqueries](https://babyfish-ct.github.io/jimmer-doc/docs/query/implicit-subquery).
