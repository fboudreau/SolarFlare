package com.solarflare.app.`data`.db

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _sightingDao: Lazy<SightingDao> = lazy {
    SightingDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(1, "c0069593b303708f7658a21c8dc1e70f", "487f3af7a73d0b2e7320387043e32b77") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `sightings` (`localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT, `lat` REAL NOT NULL, `lng` REAL NOT NULL, `timestampMillis` INTEGER NOT NULL, `localImagePath` TEXT NOT NULL, `remoteImageUrl` TEXT, `kpAtCapture` REAL NOT NULL, `synced` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'c0069593b303708f7658a21c8dc1e70f')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `sightings`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsSightings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSightings.put("localId", TableInfo.Column("localId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("remoteId", TableInfo.Column("remoteId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("lat", TableInfo.Column("lat", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("lng", TableInfo.Column("lng", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("timestampMillis", TableInfo.Column("timestampMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("localImagePath", TableInfo.Column("localImagePath", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("remoteImageUrl", TableInfo.Column("remoteImageUrl", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("kpAtCapture", TableInfo.Column("kpAtCapture", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSightings.put("synced", TableInfo.Column("synced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSightings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSightings: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSightings: TableInfo = TableInfo("sightings", _columnsSightings, _foreignKeysSightings, _indicesSightings)
        val _existingSightings: TableInfo = read(connection, "sightings")
        if (!_infoSightings.equals(_existingSightings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |sightings(com.solarflare.app.data.db.SightingEntity).
              | Expected:
              |""".trimMargin() + _infoSightings + """
              |
              | Found:
              |""".trimMargin() + _existingSightings)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "sightings")
  }

  public override fun clearAllTables() {
    super.performClear(false, "sightings")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(SightingDao::class, SightingDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun sightingDao(): SightingDao = _sightingDao.value
}
