package com.baimsg.domain
//
//import androidx.paging.LoadType
//import androidx.paging.PagingState
//import androidx.paging.RemoteMediator
//import com.baimsg.data.compoundmodels.EntryWithShow
//import com.baimsg.data.model.PaginatedEntry
//import kotlin.coroutines.cancellation.CancellationException
//
///**
// * A [RemoteMediator] which works on [PaginatedEntry] entities. [fetch] will be called with the
// * next page to load.
// */
//@OptIn(androidx.paging.ExperimentalPagingApi::class)
//internal class PaginatedEntryRemoteMediator<LI, ET>(
//    private val fetch: suspend (page: Int) -> Unit,
//) : RemoteMediator<Int, LI>() where ET : PaginatedEntry, LI : EntryWithShow<ET> {
//    override suspend fun load(
//        loadType: LoadType,
//        state: PagingState<Int, LI>,
//    ): MediatorResult {
//        val nextPage = when (loadType) {
//            LoadType.REFRESH -> 0
//            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
//            LoadType.APPEND -> {
//                val lastItem = state.lastItemOrNull()
//                    ?: return MediatorResult.Success(endOfPaginationReached = true)
//                lastItem.entry.page + 1
//            }
//
//            else -> error("Unknown LoadType: $loadType")
//        }
//        return try {
//            fetch(nextPage)
//            MediatorResult.Success(endOfPaginationReached = false)
//        } catch (ce: CancellationException) {
//            throw ce
//        } catch (t: Throwable) {
//            MediatorResult.Error(t)
//        }
//    }
//}
