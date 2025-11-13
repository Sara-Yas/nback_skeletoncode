package mobappdev.example.nback_cimpl.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.* // Import all core types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException


/**
 * This repository provides a way to interact with the DataStore api,
 * with this API you can save key:value pairs
 *
 * Currently this file contains only one thing: getting the highscore as a flow
 * and writing to the highscore preference.
 * (a flow is like a waterpipe; if you put something different in the start,
 * the end automatically updates as long as the pipe is open)
 *
 * Date: 25-08-2023
 * Version: Skeleton code version 1.0
 * Author: Yeetivity
 *
 */

class UserPreferencesRepository (
    private val dataStore: DataStore<Preferences>
){
    private companion object {
        val HIGHSCORE = intPreferencesKey("highscore")
        // 1. DEFINE KEYS FOR YOUR NEW SETTINGS
        val N_BACK = intPreferencesKey("n_back")
        val NR_OF_EVENTS = intPreferencesKey("nr_of_events")
        val EVENT_INTERVAL = longPreferencesKey("event_interval")
        val GRID_SIZE = intPreferencesKey("grid_size")
        val NR_OF_LETTERS = intPreferencesKey("nr_of_letters")
        const val TAG = "UserPreferencesRepo"
    }
    data class GameSettings(
        val nBack: Int,
        val nrOfEvents: Int,
        val eventInterval: Long,
        val gridSize: Int,
        val nrOfLetters: Int
    )

    val highscore: Flow<Int> = dataStore.data
        .catch {
            if (it is IOException) {
                Log.e(TAG, "Error reading preferences", it)
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { preferences ->
            preferences[HIGHSCORE] ?: 0
        }

    suspend fun saveHighScore(score: Int) {
        dataStore.edit { preferences ->
            preferences[HIGHSCORE] = score
        }
    }

    val gameSettings: Flow<GameSettings> = dataStore.data
        .catch {
            if (it is IOException) {
                Log.e(TAG, "Error reading game settings.", it)
                emit(emptyPreferences())
            } else { throw it }
        }
        .map { preferences ->
            // Provide default values if a setting hasn't been saved yet
            val nBack = preferences[N_BACK] ?: 2
            val nrOfEvents = preferences[NR_OF_EVENTS] ?: 10
            val eventInterval = preferences[EVENT_INTERVAL] ?: 2000L // Default to 2 seconds
            val gridSize = preferences[GRID_SIZE] ?: 3
            val nrOfLetters = preferences[NR_OF_LETTERS] ?: 9
            GameSettings(nBack, nrOfEvents, eventInterval, gridSize, nrOfLetters)
        }

    suspend fun saveGameSettings(nBack: Int, nrOfEvents: Int, eventInterval: Long, gridSize: Int, nrOfLetters: Int) {
        dataStore.edit { preferences ->
            preferences[N_BACK] = nBack
            preferences[NR_OF_EVENTS] = nrOfEvents
            preferences[EVENT_INTERVAL] = eventInterval
            preferences[GRID_SIZE] = gridSize
            preferences[NR_OF_LETTERS] = nrOfLetters

        }
    }
}
