package br.com.estudos.app

import android.app.Application
import br.com.estudos.app.data.AppDatabase
import br.com.estudos.app.data.ExtrasRepository
import br.com.estudos.app.data.GrammarRepository
import br.com.estudos.app.data.SignRepository
import br.com.estudos.app.data.StudyRepository
import br.com.estudos.app.data.ThumbCleaner
import br.com.estudos.app.data.TheoryRepository
import br.com.estudos.app.ui.components.BitmapCache
import br.com.estudos.app.ui.settings.LibSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudyApp : Application() {
    lateinit var repository: StudyRepository
        private set
    lateinit var signRepository: SignRepository
        private set
    lateinit var grammarRepository: GrammarRepository
        private set
    lateinit var theoryRepository: TheoryRepository
        private set
    lateinit var extrasRepository: ExtrasRepository
        private set
    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        LibSettings.init(this)
        database = AppDatabase.build(this)
        repository = StudyRepository(database, this)
        signRepository = SignRepository(database, this)
        grammarRepository = GrammarRepository(database, this)
        theoryRepository = TheoryRepository(database, this)
        extrasRepository = ExtrasRepository(database, this)
        // Limpeza segura de miniaturas sem nenhum registro (mais antigas que 1 hora).
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ThumbCleaner.collectOrphans(this@StudyApp, database)
            } catch (e: Exception) {
                // Não impede o app de abrir.
            }
        }
    }

    /**
     * Abre o banco (aplica migrações) e faz a primeira leitura enquanto a tela de abertura aparece.
     * [onProgress] recebe valores de 0 a 1. Qualquer falha é ignorada: o app continua abrindo.
     */
    suspend fun warmUp(onProgress: (Float) -> Unit) {
        withContext(Dispatchers.IO) {
            try {
                onProgress(0.15f)
                database.openHelper.writableDatabase
                onProgress(0.5f)
                database.signDao().getAllSigns()
                onProgress(0.8f)
            } catch (e: Exception) {
                // Não impede o app de abrir.
            }
        }
        onProgress(1f)
    }

    /** O sistema pede memória de volta: reduz ou esvazia o cache de imagens (decodificadas de novo quando precisar). */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // 60 = moderado em segundo plano; 20 = interface oculta; 10 = pouca memória com o app aberto.
        when {
            level >= 60 -> BitmapCache.clear()
            level >= 10 -> BitmapCache.trimToHalf()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        BitmapCache.clear()
    }
}
