package com.example.pixelforge

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.UUID

data class Project(val id: String, val name: String, val updated: Long)

// SQLite хранит метаданные; PNG хранится в приватной папке приложения.
class ProjectStore(private val context: Context): SQLiteOpenHelper(context, "projects.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE projects (id TEXT PRIMARY KEY, name TEXT NOT NULL, updated INTEGER NOT NULL, file TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun list(query: String = ""): List<Project> = readableDatabase.query("projects", arrayOf("id", "name", "updated"), null, null, null, null, "updated DESC").use { c ->
        buildList { while (c.moveToNext()) if (c.getString(1).contains(query, ignoreCase = true)) add(Project(c.getString(0), c.getString(1), c.getLong(2))) }
    }
    private fun file(id: String): String? = readableDatabase.query("projects", arrayOf("file"), "id=?", arrayOf(id), null, null, null).use { if (it.moveToFirst()) it.getString(0) else null }
    fun save(id: String?, name: String, bitmap: Bitmap): String {
        val key = if (id == null) UUID.randomUUID().toString() else id
        val old = file(key)
        val target = File(context.filesDir, UUID.randomUUID().toString() + ".png")
        try {
            target.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            val values = ContentValues().apply { put("id", key); put("name", name); put("updated", System.currentTimeMillis()); put("file", target.name) }
            check(writableDatabase.insertWithOnConflict("projects", null, values, SQLiteDatabase.CONFLICT_REPLACE) != -1L)
        } catch (e: Exception) { target.delete(); throw e }
        if (old != null) File(context.filesDir, old).delete()
        return key
    }
    fun open(project: Project): LoadedImage {
        val filename = file(project.id)
        if (filename == null) error("Проект не найден")
        val f = File(context.filesDir, filename)
        val bitmap = BitmapFactory.decodeFile(f.path)
        if (bitmap == null) error("Не удалось открыть проект")
        return LoadedImage(bitmap, project.name, "PNG", f.length(), bitmap.width, bitmap.height)
    }
    fun rename(id: String, name: String) { require(name.isNotBlank()); writableDatabase.update("projects", ContentValues().apply { put("name", name); put("updated", System.currentTimeMillis()) }, "id=?", arrayOf(id)) }
    fun delete(id: String) { val old = file(id); writableDatabase.delete("projects", "id=?", arrayOf(id)); if (old != null) File(context.filesDir, old).delete() }
}
