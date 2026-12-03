package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UrlGuardDao {
  @Query("SELECT * FROM scan_records ORDER BY timestampMillis DESC, id DESC")
  fun getAllScans(): Flow<List<ScanRecordEntity>>

  @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
  fun getScanById(id: Long): Flow<ScanRecordEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScan(record: ScanRecordEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScans(records: List<ScanRecordEntity>)

  @Query("DELETE FROM scan_records WHERE id = :id")
  suspend fun deleteScanById(id: Long)

  @Query("DELETE FROM scan_records")
  suspend fun clearAllScans()

  @Query("SELECT * FROM trusted_domains ORDER BY addedAtMillis DESC")
  fun getAllTrustedDomains(): Flow<List<TrustedDomainEntity>>

  @Query("SELECT * FROM trusted_domains")
  suspend fun getTrustedDomainsSnapshot(): List<TrustedDomainEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrustedDomain(domain: TrustedDomainEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrustedDomains(domains: List<TrustedDomainEntity>)

  @Query("DELETE FROM trusted_domains WHERE domain = :domain")
  suspend fun deleteTrustedDomain(domain: String)
}
