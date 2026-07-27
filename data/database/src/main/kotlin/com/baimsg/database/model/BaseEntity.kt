package com.baimsg.database.model

/**
 * Create by Baimsg on 2023/11/29
 *
 * 基本实体
 *
 **/
public interface BaseEntity {

    public fun getIdentifier(): String
}

public interface Entity : BaseEntity {
    public   val params: String
}

/**
 * 分页实体
 */
public interface PaginatedEntity : Entity {
    public val page: Int
}