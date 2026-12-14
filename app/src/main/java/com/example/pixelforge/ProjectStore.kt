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

// SQLite хранит данные проектов, а изображения лежат в отдельных PNG-файлах.
class ProjectStore(private val context: Context) :
    SQLiteOpenHelper(context, "projects.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE projects (" +
                "id TEXT PRIMARY KEY, " +
                "name TEXT NOT NULL, " +
                "updated INTEGER NOT NULL, " +
                "file TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // Получаем список проектов и ищем совпадения по названию.
    fun list(query: String = ""): List<Project> {
        val projects = mutableListOf<Project>()
        val cursor = readableDatabase.query(
            "projects", arrayOf("id", "name", "updated"),
            null, null, null, null, "updated DESC"
        )
        cursor.use {
            while (cursor.moveToNext()) {
                val name = cursor.getString(1)
                if (name.contains(query, ignoreCase = true)) {
                    val id = cursor.getString(0)
                    val updated = cursor.getLong(2)
                    projects.add(Project(id, name, updated))
                }
            }
        }
        return projects
    }

    // Находим имя файла изображения по идентификатору проекта.
    private fun file(id: String): String? {
        val cursor = readableDatabase.query(
            "projects", arrayOf("file"),
            "id=?", arrayOf(id), null, null, null
        )
        cursor.use {
            if (cursor.moveToFirst()) {
                return cursor.getString(0)
            }
        }
        return null
    }

    // Создаём или обновляем проект и сохраняем его изображение.
    fun save(id: String?, name: String, bitmap: Bitmap): String {
        val key = if (id == null) UUID.randomUUID().toString() else id
        val old = file(key)
        val target = File(context.filesDir, UUID.randomUUID().toString() + ".png")

        try {
            target.outputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            }
            val values = ContentValues()
            values.put("id", key)
            values.put("name", name)
            values.put("updated", System.currentTimeMillis())
            values.put("file", target.name)

            val result = writableDatabase.insertWithOnConflict(
                "projects", null, values, SQLiteDatabase.CONFLICT_REPLACE
            )
            check(result != -1L)
        } catch (e: Exception) {
            target.delete()
            throw e
        }

        if (old != null) {
            File(context.filesDir, old).delete()
        }
        return key
    }

    // Открываем ранее сохранённое изображение.
    fun open(project: Project): LoadedImage {
        val filename = file(project.id)
        if (filename == null) error("Проект не найден")
        val f = File(context.filesDir, filename)
        val bitmap = BitmapFactory.decodeFile(f.path)
        if (bitmap == null) error("Не удалось открыть проект")

        return LoadedImage(
            bitmap, project.name, "PNG", f.length(),
            bitmap.width, bitmap.height
        )
    }

    fun rename(id: String, name: String) {
        require(name.isNotBlank())
        val values = ContentValues()
        values.put("name", name)
        values.put("updated", System.currentTimeMillis())
        writableDatabase.update("projects", values, "id=?", arrayOf(id))
    }

    // Удаляем запись из базы и соответствующий PNG-файл.
    fun delete(id: String) {
        val old = file(id)
        writableDatabase.delete("projects", "id=?", arrayOf(id))
        if (old != null) {
            File(context.filesDir, old).delete()
        }
    }
}
