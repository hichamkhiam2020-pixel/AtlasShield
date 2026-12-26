package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_profiles")
data class CustomProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dnsIp: String,
    val regionLabel: String,
    val isImportedConf: Boolean = false,
    val rawConfig: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "domain_rules")
data class DomainRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val isBlocked: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "dns_logs")
data class DnsLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val isBlocked: Boolean,
    val reason: String,
    val resolverIp: String,
    val latencyMs: Int,
    val timestamp: Long = System.currentTimeMillis(),
)
