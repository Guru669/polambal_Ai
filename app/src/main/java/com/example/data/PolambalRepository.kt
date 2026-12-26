package com.example.data

import kotlinx.coroutines.flow.Flow

class PolambalRepository(private val polambalDao: PolambalDao) {

    // User Management API
    suspend fun getUserByUsername(username: String): UserEntity? =
        polambalDao.getUserByUsername(username)

    fun getAllUsers(): Flow<List<UserEntity>> =
        polambalDao.getAllUsersFlow()

    suspend fun insertUser(user: UserEntity) {
        polambalDao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) {
        polambalDao.updateUser(user)
    }

    suspend fun deleteUser(username: String) {
        polambalDao.deleteUser(username)
    }

    // Partitioned Chat History API
    fun getChatHistory(username: String, characterId: String): Flow<List<ChatMessageEntity>> =
        polambalDao.getChatHistoryFlow(username, characterId)

    suspend fun addChatMessage(username: String, characterId: String, isUser: Boolean, content: String) {
        val msg = ChatMessageEntity(
            username = username,
            characterId = characterId,
            isUser = isUser,
            content = content
        )
        polambalDao.insertChatMessage(msg)
    }

    suspend fun clearChatHistory(username: String, characterId: String) {
        polambalDao.clearChatHistory(username, characterId)
    }

    // Partitioned Shredder API
    fun getAllShreddedFrustrations(username: String): Flow<List<ShreddedFrustrationEntity>> =
        polambalDao.getAllShreddedFrustrationsFlow(username)

    suspend fun addShreddedFrustration(username: String, frustrationText: String, characterWitnessId: String, characterComment: String) {
        val shredded = ShreddedFrustrationEntity(
            username = username,
            frustrationText = frustrationText,
            characterWitnessId = characterWitnessId,
            characterComment = characterComment
        )
        polambalDao.insertShreddedFrustration(shredded)
    }

    suspend fun deleteShreddedById(id: Int) {
        polambalDao.deleteShreddedFrustrationById(id)
    }

    suspend fun clearAllShredded(username: String) {
        polambalDao.clearAllShredded(username)
    }
}
