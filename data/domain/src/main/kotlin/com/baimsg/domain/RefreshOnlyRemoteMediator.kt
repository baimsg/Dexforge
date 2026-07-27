package com.baimsg.domain
//
//import androidx.paging.LoadType
//import androidx.paging.PagingState
//import androidx.paging.RemoteMediator
//import com.baimsg.data.compoundmodels.EntryWithShow
//import com.baimsg.data.model.PaginatedEntry
//import kotlinx.coroutines.CancellationException
//
///**
// * A [RemoteMediator] which works on [PaginatedEntry] entities, but only calls
// * [fetch] for [LoadType.REFRESH] events.
// */
//@OptIn(androidx.paging.ExperimentalPagingApi::class)
//internal class RefreshOnlyRemoteMediator<LI, ET>(
//    private val fetch: suspend () -> Unit,
//) : RemoteMediator<Int, LI>() where ET : PaginatedEntry, LI : EntryWithShow<ET> {
//
//    override suspend fun load(
//        loadType: LoadType,
//        state: PagingState<Int, LI>,
//    ): MediatorResult {
//        if (loadType == LoadType.PREPEND || loadType == LoadType.APPEND) {
//            return MediatorResult.Success(endOfPaginationReached = true)
//        }
//        return try {
//            fetch()
//            MediatorResult.Success(endOfPaginationReached = true)
//        } catch (ce: CancellationException) {
//            throw ce
//        } catch (t: Throwable) {
//            MediatorResult.Error(t)
//        }
//    }
//}
