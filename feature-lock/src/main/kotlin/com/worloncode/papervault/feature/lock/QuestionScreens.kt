package com.worloncode.papervault.feature.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.VaultField
import com.worloncode.papervault.core.ui.VaultSheet
import com.worloncode.papervault.core.ui.Warning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A09, with A14 as its list of questions. */
@Composable
internal fun NewQuestion(store: LockStore, onBack: () -> Unit, onSaved: () -> Unit) {
    val questions = stringArrayResource(R.array.lock_questions)
    val names = stringArrayResource(R.array.lock_question_names)
    val custom = questions.size
    val scope = rememberCoroutineScope()
    // The choice and the owner's own question may be saved; the answer never.
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    var own by rememberSaveable { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var picking by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val question = if (chosen == custom) own else questions[chosen]
    Page(stringResource(R.string.lock_question_title), onBack = onBack) {
        Text(stringResource(R.string.lock_question_text), style = Vault.type.body, color = Vault.colors.inkSoft)
        if (failed) Warning(stringResource(R.string.lock_question_not_saved))
        GlassSurface(RowShape, Modifier.fillMaxWidth().pressable { picking = true }) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text(stringResource(R.string.lock_question), style = Vault.type.caption, color = Vault.colors.inkSoft)
                Text((if (chosen == custom) names[custom] else questions[chosen]) + "  ▾", style = Vault.type.body, color = Vault.colors.ink)
            }
        }
        if (chosen == custom) VaultField(stringResource(R.string.lock_your_question), own, { own = it })
        SecretField(stringResource(R.string.lock_answer), answer) { answer = it }
        val ready = question.isNotBlank() && answer.trim().length >= 2 && !busy
        PrimaryButton(stringResource(R.string.lock_save_question), enabled = ready) {
            busy = true
            scope.launch {
                val saved = withContext(Dispatchers.Default) { store.setQuestion(question, answer) }
                busy = false
                failed = !saved
                if (saved) onSaved()
            }
        }
    }
    if (picking) {
        var pick by remember { mutableIntStateOf(chosen) }
        VaultSheet(stringResource(R.string.lock_select_question), { picking = false }) {
            names.forEachIndexed { i, name ->
                Row(
                    Modifier.fillMaxWidth().pressable { pick = i },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(pick == i, { pick = i })
                    Text(name, style = Vault.type.body, color = Vault.colors.ink)
                }
            }
            PrimaryButton(stringResource(R.string.lock_ok)) {
                chosen = pick
                picking = false
            }
        }
    }
}

/** C16: the answer to the saved question. */
@Composable
internal fun AnswerDialog(store: LockStore, onCancel: () -> Unit, onRight: () -> Unit) {
    val scope = rememberCoroutineScope()
    var answer by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Check?>(null) }
    var busy by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    val wait = waitLeft(store.answerTries, round)
    val question = remember { store.question() }
    LockDialog(stringResource(R.string.lock_verify_title), onCancel) {
        val problem = when {
            question == null || result == Check.Unreadable -> stringResource(R.string.lock_answer_lost)
            wait > 0 -> stringResource(R.string.lock_wait_title) + ". " + stringResource(R.string.lock_wait_text, duration(wait))
            else -> (result as? Check.Wrong)?.let { pluralStringResource(R.plurals.lock_wrong_answer, it.triesLeft, it.triesLeft) }
        }
        if (question != null) Text(question, style = Vault.type.body, color = Vault.colors.inkSoft)
        if (problem != null) Warning(problem)
        if (question != null && wait == 0L) SecretField(stringResource(R.string.lock_answer), answer) { answer = it }
        SecondaryButton(stringResource(R.string.lock_cancel), onClick = onCancel)
        PrimaryButton(stringResource(R.string.lock_verify), enabled = !busy && wait == 0L && question != null && answer.isNotBlank()) {
            busy = true
            scope.launch {
                val checked = withContext(Dispatchers.Default) { store.checkAnswer(answer) }
                busy = false
                result = checked
                answer = ""
                round++
                if (checked == Check.Right) onRight()
            }
        }
    }
}
