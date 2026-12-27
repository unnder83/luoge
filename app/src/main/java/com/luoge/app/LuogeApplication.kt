package com.luoge.app

import android.app.Application
import com.luoge.app.data.AppPreferences
import com.luoge.app.data.LuogeRepository
import com.luoge.app.data.local.LuogeDatabase

class LuogeApplication : Application() {
    val database: LuogeDatabase by lazy { LuogeDatabase.create(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val repository: LuogeRepository by lazy { LuogeRepository(database, preferences) }
}
