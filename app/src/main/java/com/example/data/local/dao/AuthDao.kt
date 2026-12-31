package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AdministratorEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthDao {
    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER'")
    fun observeCustomerCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE userId = :userId LIMIT 1")
    suspend fun getCustomerByUserId(userId: Long): CustomerEntity?

    @Query("SELECT * FROM customers")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: EmployeeEntity)

    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)

    @Query("SELECT * FROM employees WHERE userId = :userId LIMIT 1")
    suspend fun getEmployeeByUserId(userId: Long): EmployeeEntity?

    @Query("SELECT * FROM employees")
    fun observeAllEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE branchId = :branchId")
    suspend fun getEmployeesByBranch(branchId: Long): List<EmployeeEntity>

    @Query("UPDATE employees SET status = :status WHERE userId = :userId")
    suspend fun updateEmployeeStatus(userId: Long, status: String)

    @Query("UPDATE employees SET assignedCounterId = :counterId, branchId = :branchId WHERE userId = :userId")
    suspend fun assignEmployeeCounter(userId: Long, branchId: Long, counterId: Long?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdministrator(admin: AdministratorEntity)

    @Query("SELECT * FROM administrators WHERE userId = :userId LIMIT 1")
    suspend fun getAdminByUserId(userId: Long): AdministratorEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int
}
