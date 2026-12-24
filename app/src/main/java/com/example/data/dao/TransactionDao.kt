package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ContactEntity
import com.example.data.model.GroupEntity
import com.example.data.model.SplitShareEntity
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    // Transactions
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun getTransactionById(id: Long): Flow<TransactionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET isSettled = :isSettled, transactionType = :txType WHERE id = :id")
    suspend fun updateTransactionSettlement(id: Long, isSettled: Boolean, txType: String)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    // Split Shares
    @Query("SELECT * FROM split_shares WHERE transactionId = :txId")
    fun getSplitSharesForTransaction(txId: Long): Flow<List<SplitShareEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplitShares(shares: List<SplitShareEntity>)

    @Update
    suspend fun updateSplitShare(share: SplitShareEntity)

    @Query("UPDATE split_shares SET isSettled = :isSettled WHERE id = :shareId")
    suspend fun updateSplitShareSettled(shareId: Long, isSettled: Boolean)

    @Query("UPDATE split_shares SET isSettled = 1 WHERE participantName = :name")
    suspend fun settleAllSharesForParticipant(name: String)

    @Query("UPDATE split_shares SET isSettled = 1 WHERE participantId = :participantId OR LOWER(participantName) = LOWER(:name)")
    suspend fun settleAllSharesForParticipantByIdOrName(participantId: String, name: String)

    @Query("UPDATE split_shares SET isSettled = 1 WHERE transactionId = :txId")
    suspend fun settleAllSharesForTransaction(txId: Long)

    @Query("UPDATE split_shares SET lastNudgedAt = :timestamp WHERE id = :shareId")
    suspend fun updateSplitShareNudged(shareId: Long, timestamp: Long)

    @Query("DELETE FROM split_shares WHERE transactionId = :txId")
    suspend fun deleteSplitSharesForTransaction(txId: Long)

    @Query("SELECT * FROM split_shares")
    fun getAllSplitShares(): Flow<List<SplitShareEntity>>

    @Query("SELECT * FROM split_shares")
    suspend fun getAllSplitSharesOnce(): List<SplitShareEntity>

    // Contacts
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts ORDER BY name ASC")
    suspend fun getAllContactsOnce(): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<ContactEntity>)

    @Update
    suspend fun updateContact(contact: ContactEntity)

    @Query("DELETE FROM contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: String)

    // Groups
    @Query("SELECT * FROM groups ORDER BY createdAt ASC")
    fun getAllGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY createdAt ASC")
    suspend fun getAllGroupsOnce(): List<GroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<GroupEntity>)

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM split_shares")
    suspend fun clearAllSplitShares()

    @Query("DELETE FROM contacts")
    suspend fun clearAllContacts()

    @Query("DELETE FROM groups")
    suspend fun clearAllGroups()
}
