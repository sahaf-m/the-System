package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.ServiceCounterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BranchServiceDao {
    @Query("SELECT * FROM branches ORDER BY name ASC")
    fun observeAllBranches(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    suspend fun getBranchById(id: Long): BranchEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBranch(branch: BranchEntity): Long

    @Update
    suspend fun updateBranch(branch: BranchEntity)

    @Query("SELECT COUNT(*) FROM branches")
    suspend fun countBranches(): Int

    @Query("SELECT * FROM banking_services ORDER BY name ASC")
    fun observeAllServices(): Flow<List<BankingServiceEntity>>

    @Query("SELECT * FROM banking_services WHERE id = :id LIMIT 1")
    suspend fun getServiceById(id: Long): BankingServiceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertService(service: BankingServiceEntity): Long

    @Update
    suspend fun updateService(service: BankingServiceEntity)

    @Query("SELECT * FROM service_counters ORDER BY branchId ASC, counterNumber ASC")
    fun observeAllCounters(): Flow<List<ServiceCounterEntity>>

    @Query("SELECT * FROM service_counters WHERE branchId = :branchId ORDER BY counterNumber ASC")
    suspend fun getCountersByBranch(branchId: Long): List<ServiceCounterEntity>

    @Query("SELECT * FROM service_counters WHERE id = :counterId LIMIT 1")
    suspend fun getCounterById(counterId: Long): ServiceCounterEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCounter(counter: ServiceCounterEntity): Long

    @Update
    suspend fun updateCounter(counter: ServiceCounterEntity)

    @Query("UPDATE service_counters SET status = :status WHERE id = :counterId")
    suspend fun updateCounterStatus(counterId: Long, status: String)

    @Query("SELECT * FROM priority_policies ORDER BY weightScore DESC")
    fun observePriorityPolicies(): Flow<List<PriorityPolicyEntity>>

    @Query("SELECT * FROM priority_policies")
    suspend fun getAllPriorityPolicies(): List<PriorityPolicyEntity>

    @Query("SELECT * FROM priority_policies WHERE priorityType = :type LIMIT 1")
    suspend fun getPriorityPolicy(type: String): PriorityPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriorityPolicy(policy: PriorityPolicyEntity)
}
