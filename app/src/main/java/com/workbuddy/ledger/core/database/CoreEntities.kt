package com.workbuddy.ledger.core.database

import androidx.room.Entity
import kotlinx.serialization.Serializable
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.TransactionType

@Serializable
@Entity(
    tableName = "accounts",
    indices = [Index(value = ["name"], unique = true), Index(value = ["archived"])],
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: AccountType,
    val openingBalanceCents: Long,
    val balanceCents: Long,
    val color: Int,
    val archived: Boolean = false,
    val createdAt: Long,
)

@Serializable
@Entity(
    tableName = "categories",
    indices = [Index(value = ["name", "kind"], unique = true), Index(value = ["archived"])],
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: CategoryKind,
    val icon: String = "label",
    val color: Int = 0xFF527A6C.toInt(),
    val archived: Boolean = false,
)

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["occurredDay"]),
        Index(value = ["accountId", "occurredDay"]),
        Index(value = ["categoryId"]),
        Index(value = ["transferGroupId"]),
        Index(value = ["sourceKey"], unique = true),
        Index(value = ["sourceType", "sourceId"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amountCents: Long,
    val accountId: String,
    val categoryId: String?,
    val occurredDay: Long,
    val note: String,
    val transferGroupId: String? = null,
    val sourceType: String? = null,
    val sourceId: String? = null,
    val sourceKey: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
