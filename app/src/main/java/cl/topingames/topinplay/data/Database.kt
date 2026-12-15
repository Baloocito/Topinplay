package cl.topingames.topinplay.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.topingames.topinplay.core.SourceType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val location: String,
    val username: String? = null,
    val secret: String? = null,
) {
    val sourceType: SourceType
        get() = SourceType.valueOf(type)
}

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val url: String,
    val name: String,
    val logo: String?,
    val groupName: String?,
)

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY id DESC")
    fun observeAll(): Flow<List<SourceEntity>>

    @Insert
    suspend fun insert(source: SourceEntity): Long

    @Delete
    suspend fun delete(source: SourceEntity)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE url = :url")
    suspend fun deleteByUrl(url: String)
}

@Database(entities = [SourceEntity::class, FavoriteEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sources ADD COLUMN username TEXT")
                db.execSQL("ALTER TABLE sources ADD COLUMN secret TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS favorites (" +
                        "url TEXT NOT NULL, name TEXT NOT NULL, logo TEXT, groupName TEXT, " +
                        "PRIMARY KEY(url))",
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "topinplay.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
