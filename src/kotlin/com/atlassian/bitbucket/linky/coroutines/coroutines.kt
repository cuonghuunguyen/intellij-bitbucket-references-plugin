package com.atlassian.bitbucket.linky.coroutines

import kotlinx.coroutines.experimental.Deferred
import kotlinx.coroutines.experimental.selects.select

/**
 * Waits for the result of multiple suspending functions simultaneously. The caller is suspended until
 * one of the clauses is _selected_ or all clauses _fail_.
 *
 * @param deferredList a list of [clauses][Deferred] to select a result from
 * @param cancelOtherJobsWhenDone a flag whether all [Deferred] from the provided [deferredList] which are
 * still active at the moment of getting the first result should be cancelled

 * @return a [Pair] of a result of the _selected_ clause, if present, and a [List] of the _failed_ clauses
 * gathered at the moment of getting that result. If all clauses _fail_, the result - a [Pair] of `null`
 * and a list of all clauses, - will be returned after the last clause fails.
 */
suspend fun <R, D : Deferred<R>> selectFirstSuccessful(deferredList: List<D>,
                                                       cancelOtherJobsWhenDone: Boolean = true): Pair<R?, List<D>> =
        selectFirstSuccessful(deferredList, listOf())
                .let { (result, otherDeferred, failedDeferred) ->
                    if (cancelOtherJobsWhenDone) otherDeferred.forEach { it.cancel() }
                    result to failedDeferred
                }

/**
 * Waits for the result of multiple suspending functions simultaneously. The caller is suspended until
 * one of the clauses is _selected_ or all clauses _fail_.
 *
 * @param deferredList a list of [clauses][Deferred] to select a result from
 *
 * @return a [Triple] of a result of the _selected_ clause, if present, a [List] of the clauses that were
 * active at the moment of getting that result, and a [List] of the _failed_ clauses gathered at the moment of
 * getting that result. If all clauses _fail_, the result - a [Triple] of `null`, empty list and a list
 * of all clauses, - will be returned after the last clause fails.
 */
suspend fun <R, D : Deferred<R>> selectFirstSuccessfulAndOther(deferredList: List<D>): Triple<R?, List<D>, List<D>> =
        selectFirstSuccessful(deferredList, listOf())


private suspend fun <R, D : Deferred<R>> selectFirstSuccessful(deferredList: List<D>,
                                                               failedDeferredList: List<D>): Triple<R?, List<D>, List<D>> =
        if (deferredList.isEmpty()) {
            Triple(null, deferredList, failedDeferredList)
        } else {
            try {
                select<Triple<R?, List<D>, List<D>>> {
                    deferredList.forEach { deferred ->
                        deferred.onAwait { result -> Triple(result, deferredList - deferred, failedDeferredList) }
                    }
                }
            } catch (e: Exception) {
                val completedExceptionally = deferredList.filter { it.isCompletedExceptionally }
                val notCompletedExceptionally = deferredList - completedExceptionally
                selectFirstSuccessful(notCompletedExceptionally, completedExceptionally + failedDeferredList)
            }
        }
