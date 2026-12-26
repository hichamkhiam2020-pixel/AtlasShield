package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AtlasDao {
    // Custom Profiles
    @Query("SELECT * FROM custom_profiles ORDER BY createdAt DESC")
    fun observeProfiles(): Flow<List<CustomProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: CustomProfileEntity): Long

    @Query("DELETE FROM custom_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)

    // Domain Rules
    @Query("SELECT * FROM domain_rules ORDER BY createdAt DESC")
    fun observeDomainRules(): Flow<List<DomainRuleEntity>>

    @Query("SELECT * FROM domain_rules")
    suspend fun getDomainRulesOnce(): List<DomainRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDomainRule(rule: DomainRuleEntity)

    @Query("DELETE FROM domain_rules WHERE domain = :domain")
    suspend fun deleteRuleByDomain(domain: String)

    @Query("DELETE FROM domain_rules WHERE id = :id")
    suspend fun deleteDomainRule(id: Long)

    // DNS Logs
    @Query("SELECT * FROM dns_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeDnsLogs(): Flow<List<DnsLogEntity>>

    @Insert
    suspend fun insertDnsLog(log: DnsLogEntity)

    @Query("DELETE FROM dns_logs WHERE id NOT IN (SELECT id FROM dns_logs ORDER BY timestamp DESC LIMIT 300)")
    suspend fun trimOldLogs()

    @Query("DELETE FROM dns_logs")
    suspend fun clearAllLogs()
}
