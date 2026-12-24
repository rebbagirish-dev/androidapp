package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class SavedVault(
    val roomId: String,
    val alias: String,
    val roomName: String = roomId
) {
    companion object {
        fun parseList(jsonStr: String): List<SavedVault> {
            if (jsonStr.isBlank()) return emptyList()
            return try {
                val array = JSONArray(jsonStr)
                val list = mutableListOf<SavedVault>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        SavedVault(
                            roomId = obj.getString("roomId"),
                            alias = obj.getString("alias"),
                            roomName = obj.optString("roomName", obj.getString("roomId"))
                        )
                    )
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        }

        fun toJson(list: List<SavedVault>): String {
            val array = JSONArray()
            list.forEach { item ->
                val obj = JSONObject().apply {
                    put("roomId", item.roomId)
                    put("alias", item.alias)
                    put("roomName", item.roomName)
                }
                array.put(obj)
            }
            return array.toString()
        }
    }
}
