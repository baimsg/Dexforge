package com.baimsg.datastore

/**
 * Create by Baimsg on 2025/11/13
 *
 */
public fun interface DataStorePathProducer {
    public fun producePath(fileName: String): String
}
