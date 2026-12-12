package org.babyfish.jimmer.sql.kt.ast.query.impl

import org.babyfish.jimmer.Slice
import org.babyfish.jimmer.sql.ast.impl.query.ConfigurableRootQueryImpl
import org.babyfish.jimmer.sql.ast.impl.query.MutableRootQueryImpl
import org.babyfish.jimmer.sql.ast.query.*
import org.babyfish.jimmer.sql.ast.table.BaseTable
import org.babyfish.jimmer.sql.ast.table.spi.TableLike
import org.babyfish.jimmer.sql.fetcher.Fetcher
import org.babyfish.jimmer.sql.kt.ast.query.KConfigurableRootQuery
import org.babyfish.jimmer.sql.kt.ast.query.KMutableRootQuery
import org.babyfish.jimmer.sql.kt.ast.table.KPropsLike
import org.babyfish.jimmer.sql.kt.ast.table.impl.AbstractKBaseTable
import java.sql.Connection
import java.util.function.BiFunction

internal class KConfigurableRootQueryImpl<P : KPropsLike, R>(
    javaQuery: ConfigurableRootQuery<TableLike<*>, R>
) : KTypedRootQueryImpl<R>(javaQuery),
    KConfigurableRootQuery<P, R> {

    @Suppress("UNCHECKED_CAST")
    override val javaQuery: ConfigurableRootQuery<TableLike<*>, R>
        get() = super.javaQuery as ConfigurableRootQuery<TableLike<*>, R>

    override fun fetchUnlimitedCount(con: Connection?): Long =
        if (con != null) {
            javaQuery.fetchUnlimitedCount(con)
        } else {
            javaQuery.fetchUnlimitedCount()
        }

    override fun exists(con: Connection?): Boolean =
        if (con != null) {
            javaQuery.exists(con)
        } else {
            javaQuery.exists()
        }

    override fun <P : Any> fetchPage(
        pageIndex: Int,
        pageSize: Int,
        con: Connection?,
        pageFactory: PageFactory<R, P>
    ): P = javaQuery.fetchPage(pageIndex, pageSize, con, pageFactory)

    override fun fetchSlice(limit: Int, offset: Int, con: Connection?): Slice<R> =
        javaQuery.fetchSlice(limit, offset, con)

    @Suppress("UNCHECKED_CAST")
    override fun <X> reselect(
        block: KMutableRootQuery<P>.() -> KConfigurableRootQuery<P, X>
    ): KConfigurableRootQuery<P, X> {
        val javaTable = (javaQuery as ConfigurableRootQueryImpl<*, *>).mutableQuery.getTable<TableLike<*>>()
        val javaBlock =
            BiFunction<MutableRootQuery<TableLike<*>>, TableLike<*>, ConfigurableRootQuery<TableLike<*>, X>> { query, _ ->
                val q = if (javaTable is BaseTable) {
                    KMutableRootQueryImpl.ForBaseTableImpl(
                        query as MutableRootQueryImpl<TableLike<*>>,
                        AbstractKBaseTable.nonNull(javaTable)
                    ) as KMutableRootQuery<P>
                } else {
                    KMutableRootQueryImpl.ForEntityImpl<Any>(query as MutableRootQueryImpl<TableLike<*>>) as KMutableRootQuery<P>
                }
                (q.block() as KConfigurableRootQueryImpl<P, X>).javaQuery
            }
        return KConfigurableRootQueryImpl(javaQuery.reselect(javaBlock))
    }

    override fun distinct(): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.distinct())

    override fun limit(limit: Int): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.limit(limit))

    override fun offset(offset: Long): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.offset(offset))

    override fun limit(limit: Int, offset: Long): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.limit(limit, offset))

    override fun withoutSortingAndPaging(): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.withoutSortingAndPaging())

    override fun reverseSorting(): KConfigurableRootQuery<P, R>? =
        javaQuery.reverseSorting()?.let {
            KConfigurableRootQueryImpl(it)
        }

    override fun setReverseSortOptimizationEnabled(
        enabled: Boolean
    ): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.setReverseSortOptimizationEnabled(enabled))

    override fun useObjectCache(enabled: Boolean): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.useObjectCache(enabled))

    override fun useObjectCache(cachedContent: Fetcher<*>): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.useObjectCache(cachedContent))

    override fun forUpdate(forUpdate: Boolean): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.forUpdate(forUpdate))

    override fun forUpdate(lockMode: LockMode, lockWait: LockWait): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.forUpdate(lockMode, lockWait))

    override fun hint(hint: String?): KConfigurableRootQuery<P, R> =
        KConfigurableRootQueryImpl(javaQuery.hint(hint))
}
