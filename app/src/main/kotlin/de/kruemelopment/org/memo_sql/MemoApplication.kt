package de.kruemelopment.org.memo_sql

import android.app.Application
import de.kruemelopment.org.memo_sql.data.repository.MemoRepository
import de.kruemelopment.org.memo_sql.data.repository.PreferencesRepository

class MemoApplication : Application() {
    lateinit var memoRepository: MemoRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        memoRepository = MemoRepository(this)
    }
}
