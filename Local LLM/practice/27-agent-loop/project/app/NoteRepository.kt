package com.example.notes

class NoteRepository(private val dao: NoteDao, private val api: NoteApi) {
    suspend fun sync() {
        repeat(NetworkConfig.MAX_RETRIES) {
            if (api.upload(dao.changed())) return
        }
    }

    suspend fun emptyBin() = dao.deleteOlderThan(days = 30)
}
