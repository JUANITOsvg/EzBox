package com.boxco.ezbox.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.boxco.ezbox.data.local.dao.ArticuloDao
import com.boxco.ezbox.data.local.dao.MovimientoDao
import com.boxco.ezbox.data.local.entity.ArticuloEntity
import com.boxco.ezbox.data.local.entity.MovimientoEntity

@Database(
    entities = [ArticuloEntity::class, MovimientoEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articuloDao(): ArticuloDao
    abstract fun movimientoDao(): MovimientoDao

    companion object {
        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "ezbox.db")
                // La versión 1 era el prototipo previo al servidor real (otro esquema de catálogo).
                .fallbackToDestructiveMigrationFrom(1)
                .build()
    }
}
