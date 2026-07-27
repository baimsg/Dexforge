package com.baimsg.type

/**
 * Create by Baimsg on 2023/5/19
 *
 **/
public enum class SortOrder {
    Ascending,
    Descending;

    public operator fun not(): SortOrder = when (this) {
        Ascending -> Descending
        Descending -> Ascending
    }
}
