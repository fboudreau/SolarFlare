package com.solarflare.app.`data`.db

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SightingDao_Impl(
  __db: RoomDatabase,
) : SightingDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSightingEntity: EntityInsertAdapter<SightingEntity>

  private val __updateAdapterOfSightingEntity: EntityDeleteOrUpdateAdapter<SightingEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSightingEntity = object : EntityInsertAdapter<SightingEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `sightings` (`localId`,`remoteId`,`lat`,`lng`,`timestampMillis`,`localImagePath`,`remoteImageUrl`,`kpAtCapture`,`synced`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SightingEntity) {
        statement.bindLong(1, entity.localId)
        val _tmpRemoteId: String? = entity.remoteId
        if (_tmpRemoteId == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpRemoteId)
        }
        statement.bindDouble(3, entity.lat)
        statement.bindDouble(4, entity.lng)
        statement.bindLong(5, entity.timestampMillis)
        statement.bindText(6, entity.localImagePath)
        val _tmpRemoteImageUrl: String? = entity.remoteImageUrl
        if (_tmpRemoteImageUrl == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpRemoteImageUrl)
        }
        statement.bindDouble(8, entity.kpAtCapture)
        val _tmp: Int = if (entity.synced) 1 else 0
        statement.bindLong(9, _tmp.toLong())
      }
    }
    this.__updateAdapterOfSightingEntity = object : EntityDeleteOrUpdateAdapter<SightingEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `sightings` SET `localId` = ?,`remoteId` = ?,`lat` = ?,`lng` = ?,`timestampMillis` = ?,`localImagePath` = ?,`remoteImageUrl` = ?,`kpAtCapture` = ?,`synced` = ? WHERE `localId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SightingEntity) {
        statement.bindLong(1, entity.localId)
        val _tmpRemoteId: String? = entity.remoteId
        if (_tmpRemoteId == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpRemoteId)
        }
        statement.bindDouble(3, entity.lat)
        statement.bindDouble(4, entity.lng)
        statement.bindLong(5, entity.timestampMillis)
        statement.bindText(6, entity.localImagePath)
        val _tmpRemoteImageUrl: String? = entity.remoteImageUrl
        if (_tmpRemoteImageUrl == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpRemoteImageUrl)
        }
        statement.bindDouble(8, entity.kpAtCapture)
        val _tmp: Int = if (entity.synced) 1 else 0
        statement.bindLong(9, _tmp.toLong())
        statement.bindLong(10, entity.localId)
      }
    }
  }

  public override suspend fun insert(entity: SightingEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfSightingEntity.insertAndReturnId(_connection, entity)
    _result
  }

  public override suspend fun update(entity: SightingEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfSightingEntity.handle(_connection, entity)
  }

  public override fun observeAll(): Flow<List<SightingEntity>> {
    val _sql: String = "SELECT * FROM sightings ORDER BY timestampMillis DESC"
    return createFlow(__db, false, arrayOf("sightings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfLocalId: Int = getColumnIndexOrThrow(_stmt, "localId")
        val _columnIndexOfRemoteId: Int = getColumnIndexOrThrow(_stmt, "remoteId")
        val _columnIndexOfLat: Int = getColumnIndexOrThrow(_stmt, "lat")
        val _columnIndexOfLng: Int = getColumnIndexOrThrow(_stmt, "lng")
        val _columnIndexOfTimestampMillis: Int = getColumnIndexOrThrow(_stmt, "timestampMillis")
        val _columnIndexOfLocalImagePath: Int = getColumnIndexOrThrow(_stmt, "localImagePath")
        val _columnIndexOfRemoteImageUrl: Int = getColumnIndexOrThrow(_stmt, "remoteImageUrl")
        val _columnIndexOfKpAtCapture: Int = getColumnIndexOrThrow(_stmt, "kpAtCapture")
        val _columnIndexOfSynced: Int = getColumnIndexOrThrow(_stmt, "synced")
        val _result: MutableList<SightingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SightingEntity
          val _tmpLocalId: Long
          _tmpLocalId = _stmt.getLong(_columnIndexOfLocalId)
          val _tmpRemoteId: String?
          if (_stmt.isNull(_columnIndexOfRemoteId)) {
            _tmpRemoteId = null
          } else {
            _tmpRemoteId = _stmt.getText(_columnIndexOfRemoteId)
          }
          val _tmpLat: Double
          _tmpLat = _stmt.getDouble(_columnIndexOfLat)
          val _tmpLng: Double
          _tmpLng = _stmt.getDouble(_columnIndexOfLng)
          val _tmpTimestampMillis: Long
          _tmpTimestampMillis = _stmt.getLong(_columnIndexOfTimestampMillis)
          val _tmpLocalImagePath: String
          _tmpLocalImagePath = _stmt.getText(_columnIndexOfLocalImagePath)
          val _tmpRemoteImageUrl: String?
          if (_stmt.isNull(_columnIndexOfRemoteImageUrl)) {
            _tmpRemoteImageUrl = null
          } else {
            _tmpRemoteImageUrl = _stmt.getText(_columnIndexOfRemoteImageUrl)
          }
          val _tmpKpAtCapture: Double
          _tmpKpAtCapture = _stmt.getDouble(_columnIndexOfKpAtCapture)
          val _tmpSynced: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSynced).toInt()
          _tmpSynced = _tmp != 0
          _item = SightingEntity(_tmpLocalId,_tmpRemoteId,_tmpLat,_tmpLng,_tmpTimestampMillis,_tmpLocalImagePath,_tmpRemoteImageUrl,_tmpKpAtCapture,_tmpSynced)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getUnsynced(): List<SightingEntity> {
    val _sql: String = "SELECT * FROM sightings WHERE synced = 0"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfLocalId: Int = getColumnIndexOrThrow(_stmt, "localId")
        val _columnIndexOfRemoteId: Int = getColumnIndexOrThrow(_stmt, "remoteId")
        val _columnIndexOfLat: Int = getColumnIndexOrThrow(_stmt, "lat")
        val _columnIndexOfLng: Int = getColumnIndexOrThrow(_stmt, "lng")
        val _columnIndexOfTimestampMillis: Int = getColumnIndexOrThrow(_stmt, "timestampMillis")
        val _columnIndexOfLocalImagePath: Int = getColumnIndexOrThrow(_stmt, "localImagePath")
        val _columnIndexOfRemoteImageUrl: Int = getColumnIndexOrThrow(_stmt, "remoteImageUrl")
        val _columnIndexOfKpAtCapture: Int = getColumnIndexOrThrow(_stmt, "kpAtCapture")
        val _columnIndexOfSynced: Int = getColumnIndexOrThrow(_stmt, "synced")
        val _result: MutableList<SightingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SightingEntity
          val _tmpLocalId: Long
          _tmpLocalId = _stmt.getLong(_columnIndexOfLocalId)
          val _tmpRemoteId: String?
          if (_stmt.isNull(_columnIndexOfRemoteId)) {
            _tmpRemoteId = null
          } else {
            _tmpRemoteId = _stmt.getText(_columnIndexOfRemoteId)
          }
          val _tmpLat: Double
          _tmpLat = _stmt.getDouble(_columnIndexOfLat)
          val _tmpLng: Double
          _tmpLng = _stmt.getDouble(_columnIndexOfLng)
          val _tmpTimestampMillis: Long
          _tmpTimestampMillis = _stmt.getLong(_columnIndexOfTimestampMillis)
          val _tmpLocalImagePath: String
          _tmpLocalImagePath = _stmt.getText(_columnIndexOfLocalImagePath)
          val _tmpRemoteImageUrl: String?
          if (_stmt.isNull(_columnIndexOfRemoteImageUrl)) {
            _tmpRemoteImageUrl = null
          } else {
            _tmpRemoteImageUrl = _stmt.getText(_columnIndexOfRemoteImageUrl)
          }
          val _tmpKpAtCapture: Double
          _tmpKpAtCapture = _stmt.getDouble(_columnIndexOfKpAtCapture)
          val _tmpSynced: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSynced).toInt()
          _tmpSynced = _tmp != 0
          _item = SightingEntity(_tmpLocalId,_tmpRemoteId,_tmpLat,_tmpLng,_tmpTimestampMillis,_tmpLocalImagePath,_tmpRemoteImageUrl,_tmpKpAtCapture,_tmpSynced)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
