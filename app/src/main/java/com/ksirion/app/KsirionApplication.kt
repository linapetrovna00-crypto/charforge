package com.ksirion.app

import android.app.Application
import androidx.room.Room
import com.ksirion.app.core.backup.BackupManager
import com.ksirion.app.core.error.ErrorHandler
import com.ksirion.app.core.settings.AppSettings
import com.ksirion.app.data.db.KsirionDatabase
import com.ksirion.app.domain.journal.JournalService
import com.ksirion.app.domain.travel.TravelEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Точка входа приложения «Ксирион». Создаёт базу, настройки, обработчик
 * ошибок и запускает ежедневный бэкап (ТЗ «Пункт 7»).
 */
class KsirionApplication : Application() {

    lateinit var database: KsirionDatabase
        private set
    lateinit var settings: AppSettings
        private set
    lateinit var errorHandler: ErrorHandler
        private set
    lateinit var backupManager: BackupManager
        private set
    lateinit var journalService: JournalService
        private set
    val travelEngine = TravelEngine()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, KsirionDatabase::class.java, KsirionDatabase.NAME)
            .fallbackToDestructiveMigration()
            .build()
        settings = AppSettings(this)
        errorHandler = ErrorHandler()
        backupManager = BackupManager(this, database, settings)
        journalService = JournalService(
            characterDao = database.characterDao(),
            encounterDao = database.encounterDao(),
            storyDao = database.storyDao()
        )

        // Настройки Груннара влияют на путешествия: частота встреч и тон мира.
        val grunnar = settings.read()
        TravelEngine.encounterFrequency = grunnar.encounterFrequency
        TravelEngine.worldTone = grunnar.worldTone

        appScope.launch {
            runCatching { backupManager.runDailyBackupIfNeeded() }
                .onFailure { errorHandler.handle(com.ksirion.app.core.error.Severity.МЯГКАЯ, "Не удалось сделать ежедневную копию", it) }
        }
    }
}
