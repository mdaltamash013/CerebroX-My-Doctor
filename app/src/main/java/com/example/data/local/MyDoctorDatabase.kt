package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// 1. Saved Symptom Assessments Table
@Entity(tableName = "symptom_assessments")
data class SymptomAssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val symptoms: String,
    val durationDays: Int,
    val severityScore: Int,
    val ageGroup: String,
    val triageSeverity: String,
    val redFlagTriggered: Boolean,
    val summaryText: String,
    val guidanceText: String
)

// 2. Emergency Contacts Table (Seeded STRICTLY with verified 108 & 112 ONLY)
@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val relationship: String,
    val isVerifiedDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 3. Voluntary Mental Wellness Check-Ins Table
@Entity(tableName = "wellness_checkins")
data class WellnessCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val moodScore: Int,
    val moodLabel: String,
    val note: String
)

// 4. Confidential Support Requests Table
@Entity(tableName = "support_requests")
data class SupportRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val topic: String,
    val urgency: String,
    val preferredContact: String,
    val note: String,
    val status: String = "Open",
    val consentGranted: Boolean = true
)

// 5. User Consent Preferences Table
@Entity(tableName = "consent_preferences")
data class ConsentPreferenceEntity(
    @PrimaryKey val key: String,
    val granted: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

// 6. Append-Only Welfare Audit Logs Table
@Entity(tableName = "welfare_audit_logs")
data class WelfareAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val actor: String,
    val action: String,
    val targetId: String,
    val details: String
)

@Dao
interface MyDoctorDao {
    // Symptom Assessments
    @Query("SELECT * FROM symptom_assessments ORDER BY createdAt DESC")
    fun observeAssessments(): Flow<List<SymptomAssessmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessment(entity: SymptomAssessmentEntity): Long

    @Query("DELETE FROM symptom_assessments WHERE id = :id")
    suspend fun deleteAssessmentById(id: Long)

    // Emergency Contacts
    @Query("SELECT * FROM emergency_contacts ORDER BY isVerifiedDefault DESC, createdAt ASC")
    fun observeEmergencyContacts(): Flow<List<EmergencyContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyContact(entity: EmergencyContactEntity): Long

    @Query("DELETE FROM emergency_contacts WHERE id = :id AND isVerifiedDefault = 0")
    suspend fun deleteCustomEmergencyContactById(id: Long)

    // Wellness Check-Ins
    @Query("SELECT * FROM wellness_checkins ORDER BY createdAt DESC")
    fun observeWellnessCheckIns(): Flow<List<WellnessCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWellnessCheckIn(entity: WellnessCheckInEntity): Long

    // Support Requests
    @Query("SELECT * FROM support_requests ORDER BY createdAt DESC")
    fun observeSupportRequests(): Flow<List<SupportRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportRequest(entity: SupportRequestEntity): Long

    @Query("UPDATE support_requests SET status = :newStatus WHERE id = :id")
    suspend fun updateSupportRequestStatus(id: Long, newStatus: String)

    // Consent Preferences
    @Query("SELECT * FROM consent_preferences")
    fun observeConsents(): Flow<List<ConsentPreferenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsent(entity: ConsentPreferenceEntity)

    // Welfare Audit Logs
    @Query("SELECT * FROM welfare_audit_logs ORDER BY createdAt DESC")
    fun observeAuditLogs(): Flow<List<WelfareAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entity: WelfareAuditLogEntity): Long
}

@Database(
    entities = [
        SymptomAssessmentEntity::class,
        EmergencyContactEntity::class,
        WellnessCheckInEntity::class,
        SupportRequestEntity::class,
        ConsentPreferenceEntity::class,
        WelfareAuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MyDoctorDatabase : RoomDatabase() {
    abstract fun myDoctorDao(): MyDoctorDao

    companion object {
        @Volatile
        private var INSTANCE: MyDoctorDatabase? = null

        fun getInstance(context: Context): MyDoctorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyDoctorDatabase::class.java,
                    "my_doctor_local.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // HARDENED AUDIT FIX: Seed STRICTLY verified 108 & 112 helplines only
                            val now = System.currentTimeMillis()
                            db.execSQL(
                                """
                                INSERT INTO emergency_contacts (name, phone, relationship, isVerifiedDefault, createdAt)
                                VALUES ('National Ambulance Helpline', '108', 'Verified Emergency', 1, $now),
                                       ('National Emergency Response', '112', 'Verified Emergency', 1, ${now + 1})
                                """.trimIndent()
                            )
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalHealthRepository(private val dao: MyDoctorDao) {
    val assessments: Flow<List<SymptomAssessmentEntity>> = dao.observeAssessments()
    val emergencyContacts: Flow<List<EmergencyContactEntity>> = dao.observeEmergencyContacts()
    val wellnessCheckIns: Flow<List<WellnessCheckInEntity>> = dao.observeWellnessCheckIns()
    val supportRequests: Flow<List<SupportRequestEntity>> = dao.observeSupportRequests()
    val consents: Flow<List<ConsentPreferenceEntity>> = dao.observeConsents()
    val auditLogs: Flow<List<WelfareAuditLogEntity>> = dao.observeAuditLogs()

    suspend fun saveAssessment(entity: SymptomAssessmentEntity): Long = dao.insertAssessment(entity)
    suspend fun deleteAssessment(id: Long) = dao.deleteAssessmentById(id)

    suspend fun saveEmergencyContact(name: String, phone: String, relationship: String): Long =
        dao.insertEmergencyContact(
            EmergencyContactEntity(
                name = name.trim(),
                phone = phone.trim(),
                relationship = relationship.trim().ifBlank { "Family" },
                isVerifiedDefault = false
            )
        )

    suspend fun deleteEmergencyContact(id: Long) = dao.deleteCustomEmergencyContactById(id)

    suspend fun saveWellnessCheckIn(moodScore: Int, moodLabel: String, note: String): Long =
        dao.insertWellnessCheckIn(
            WellnessCheckInEntity(
                moodScore = moodScore,
                moodLabel = moodLabel,
                note = note.trim()
            )
        )

    suspend fun submitSupportRequest(
        topic: String,
        urgency: String,
        preferredContact: String,
        note: String,
        consentGranted: Boolean
    ): Long {
        dao.upsertConsent(ConsentPreferenceEntity(key = "wellness_support_consent", granted = consentGranted))
        val id = dao.insertSupportRequest(
            SupportRequestEntity(
                topic = topic.trim(),
                urgency = urgency,
                preferredContact = preferredContact,
                note = note.trim(),
                status = "Open",
                consentGranted = consentGranted
            )
        )
        dao.insertAuditLog(
            WelfareAuditLogEntity(
                actor = "User",
                action = "SUBMIT_SUPPORT_REQUEST",
                targetId = "REQ-$id",
                details = "Submitted voluntary request ($urgency • $topic) with explicit consent"
            )
        )
        return id
    }

    suspend fun advanceSupportStatus(id: Long, newStatus: String) {
        dao.updateSupportRequestStatus(id, newStatus)
        dao.insertAuditLog(
            WelfareAuditLogEntity(
                actor = "Welfare Officer",
                action = "STATUS_UPDATED",
                targetId = "REQ-$id",
                details = "Updated confidential request status to $newStatus"
            )
        )
    }
}
