package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.KsirionApplication
import com.ksirion.app.domain.dialogue.DialogueEngine
import com.ksirion.app.domain.dialogue.DialogueReply
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.journal.NarrativeBuilder
import kotlinx.coroutines.launch

/**
 * Экран диалога (ТЗ «Пункт 5»): темы, ответы, самостоятельные реплики,
 * настроение и расположение, раскрытие характеристик, сохранение встречи в дневник.
 * Один список на весь экран: реплики, затем доступные темы и действия.
 */
@Composable
fun DialogueScreen(
    app: KsirionApplication,
    character: KsirionCharacter,
    onFinished: () -> Unit
) {
    val engine = remember { DialogueEngine() }
    val scope = rememberCoroutineScope()

    var mood by remember { mutableIntStateOf(0) }
    var relationship by remember { mutableIntStateOf(0) }
    val replies = remember { mutableStateListOf<DialogueReply>() }
    var revealedKeys by remember { mutableStateOf(setOf<String>()) }
    val available = engine.availableTopics(character, mood, relationship)

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${character.firstName} ${character.lastName}, ${character.raceName.lowercase()}", fontSize = 22.sp)
        Text("Настроение: $mood   Расположение: $relationship", fontSize = 13.sp)

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(replies.toList()) { reply ->
                Card {
                    Column(Modifier.padding(10.dp)) {
                        Text("${reply.speaker}: ${reply.text}", fontSize = 14.sp)
                        reply.revealedKey?.let { key ->
                            Text("раскрыто: $key", fontSize = 11.sp)
                        }
                    }
                }
            }

            item { Text("Темы:", fontSize = 16.sp) }

            items(available) { topic ->
                Button(onClick = {
                    val reply = engine.respond(character, topic, mood, relationship)
                    replies.add(reply)
                    mood += reply.moodShift
                    relationship += reply.relationshipShift
                    reply.revealedKey?.let { revealedKeys = revealedKeys + it }
                }) { Text(topic.title) }
            }

            item {
                Button(onClick = {
                    val remark = engine.spontaneousRemark(character, mood)
                    replies.add(remark)
                    mood += remark.moodShift
                    relationship += remark.relationshipShift
                    remark.revealedKey?.let { revealedKeys = revealedKeys + it }
                }) { Text("Подождать (персонаж заговорит сам)") }
            }

            item {
                Button(onClick = {
                    scope.launch {
                        app.errorHandler.persistent("Не удалось сохранить встречу в дневник") {
                            val date = NarrativeBuilder.inGameDate(1, "осени", 741)
                            val narrative = NarrativeBuilder.buildNarrative(character, character.placeDescription, date)
                            app.journalService.saveEncounter(character, narrative, NarrativeBuilder.buildDialogueLog(replies.toList()))
                            true
                        }
                        onFinished()
                    }
                }) { Text("Попрощаться и сохранить встречу") }
            }
        }
    }
}
