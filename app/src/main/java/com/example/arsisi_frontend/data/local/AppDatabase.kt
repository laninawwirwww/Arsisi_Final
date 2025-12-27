package com.example.arsisi_frontend.data.local
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.arsisi_frontend.data.local.converter.AttachmentListConverter
import com.example.arsisi_frontend.data.local.dao.PrestasiDao
import com.example.arsisi_frontend.data.local.dao.MataKuliahDao
import com.example.arsisi_frontend.data.local.dao.TugasDao
import com.example.arsisi_frontend.data.local.dao.AgendaDao
import com.example.arsisi_frontend.data.local.dao.AkademikDao
import com.example.arsisi_frontend.data.model.Prestasi
import com.example.arsisi_frontend.data.local.entity.MataKuliahEntity
import com.example.arsisi_frontend.data.local.entity.TugasEntity
import com.example.arsisi_frontend.data.local.entity.AgendaEntity
import com.example.arsisi_frontend.data.local.entity.AkademikDocumentEntity
@Database(
    entities = [
        Prestasi::class,
        TugasEntity::class,
        MataKuliahEntity::class,
        AgendaEntity::class,
        AkademikDocumentEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(AttachmentListConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prestasiDao(): PrestasiDao
    abstract fun tugasDao(): TugasDao
    abstract fun mataKuliahDao(): MataKuliahDao
    abstract fun agendaDao(): AgendaDao
    abstract fun akademikDao(): AkademikDao
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private const val DATABASE_NAME = "arsisi_database"
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries()
                    .build()
                INSTANCE = instance
                instance
            }
        }
        fun destroyInstance() {
            INSTANCE = null
        }
    }
}