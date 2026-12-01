package id.pundi.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PundiDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE goals (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                target_amount INTEGER NOT NULL,
                plan_amount INTEGER NOT NULL,
                plan_frequency TEXT NOT NULL,
                image_path TEXT,
                image_hash TEXT,
                preset_icon TEXT NOT NULL,
                preset_tint TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                completed_at INTEGER,
                is_archived_completed INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE transactions (
                id TEXT PRIMARY KEY NOT NULL,
                goal_id TEXT NOT NULL,
                type TEXT NOT NULL,
                amount INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                date_epoch_day INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                FOREIGN KEY (goal_id) REFERENCES goals(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_goal ON transactions(goal_id)")
        db.execSQL("CREATE INDEX idx_tx_date ON transactions(date_epoch_day)")

        db.execSQL(
            """
            CREATE TABLE reminders (
                id TEXT PRIMARY KEY NOT NULL,
                goal_id TEXT,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                repeat_days TEXT NOT NULL,
                is_enabled INTEGER NOT NULL DEFAULT 1,
                request_code INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                FOREIGN KEY (goal_id) REFERENCES goals(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE goals ADD COLUMN image_hash TEXT")
            db.execSQL("ALTER TABLE goals ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE goals ADD COLUMN deleted_at INTEGER")
            db.execSQL("UPDATE goals SET updated_at = created_at WHERE updated_at = 0")

            db.execSQL("ALTER TABLE transactions ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transactions ADD COLUMN deleted_at INTEGER")
            db.execSQL("UPDATE transactions SET updated_at = created_at WHERE updated_at = 0")

            db.execSQL("ALTER TABLE reminders ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE reminders ADD COLUMN deleted_at INTEGER")
            db.execSQL("UPDATE reminders SET updated_at = created_at WHERE updated_at = 0")
        }
    }

    companion object {
        private const val DB_NAME = "pundi.db"
        private const val DB_VERSION = 2
    }
}
