package com.nothing.diary.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nothing.diary.ui.theme.NothingBlack
import com.nothing.diary.ui.theme.NothingBorder
import com.nothing.diary.ui.theme.NothingMuted
import com.nothing.diary.ui.theme.NothingRed
import com.nothing.diary.ui.theme.NothingSurface
import com.nothing.diary.ui.theme.NothingWhite

enum class LegalDocType(val title: String) {
    TERMS("УСЛОВИЯ ИСПОЛЬЗОВАНИЯ"),
    PRIVACY("ПОЛИТИКА КОНФИДЕНЦИАЛЬНОСТИ")
}

private data class LegalSection(
    val heading: String,
    val body: String
)

private fun sectionsFor(type: LegalDocType): List<LegalSection> = when (type) {
    LegalDocType.TERMS -> listOf(
        LegalSection(
            heading = "1. СТАТУС ПРИЛОЖЕНИЯ",
            body = "ArhipLab // Diary — неофициальный open-source клиент для электронного дневника «Моя школа» (только Московская область: school.mosreg.ru). Приложение не связано с Министерством просвещения РФ, Министерством образования МО или порталом Госуслуг."
        ),
        LegalSection(
            heading = "2. УЧЁТНАЯ ЗАПИСЬ",
            body = "Доступ к оценкам, расписанию и домашним заданиям выполняется исключительно через вашу собственную учётную запись ЕСИА (Госуслуги). Вы самостоятельно несёте ответственность за сохранность доступа к своему устройству и аккаунту."
        ),
        LegalSection(
            heading = "3. ОТКАЗ ОТ ОТВЕТСТВЕННОСТИ",
            body = "Приложение предоставляется по принципу «как есть» (AS-IS). Разработчик не гарантирует бесперебойную работу при технических работах на портале mosreg.ru, изменении его API или сбоях сети."
        ),
        LegalSection(
            heading = "4. ДОПУСТИМОЕ ИСПОЛЬЗОВАНИЕ",
            body = "Запрещается использовать приложение или его исходный код для попыток несанкционированного доступа к чужим аккаунтам, массового автоматического сбора данных или нарушения работы серверов портала."
        )
    )

    LegalDocType.PRIVACY -> listOf(
        LegalSection(
            heading = "1. СБОР ДАННЫХ",
            body = "Приложение не собирает, не передаёт и не хранит на сторонних серверах ваши логины, пароли, токены, оценки, расписание и иные персональные данные. В приложении нет рекламы, трекеров и сторонней аналитики."
        ),
        LegalSection(
            heading = "2. СЕТЕВЫЕ ЗАПРОСЫ",
            body = "Все сетевые запросы выполняются напрямую с вашего устройства по защищённому протоколу HTTPS исключительно к официальным доменам портала Московской области и ЕСИА (school.mosreg.ru, authedu.mosreg.ru, esia.gosuslugi.ru)."
        ),
        LegalSection(
            heading = "3. ЛОКАЛЬНОЕ ХРАНЕНИЕ",
            body = "Сессионные токены и cookie шифруются локально на устройстве с помощью Android Keystore (EncryptedSharedPreferences). Кэш уроков и оценок хранится только в локальной памяти приложения для оффлайн-просмотра."
        ),
        LegalSection(
            heading = "4. УДАЛЕНИЕ ДАННЫХ",
            body = "При нажатии кнопки «Выход» в приложении (или при его удалении) локальная сессия, cookie WebView и сохранённые данные полностью очищаются с устройства."
        )
    )
}

@Composable
fun LegalDocDialog(
    docType: LegalDocType,
    onDismiss: () -> Unit
) {
    val sections = sectionsFor(docType)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NothingRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = docType.title,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = NothingWhite
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    sections.forEach { section ->
                        Column {
                            Text(
                                text = section.heading,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = NothingWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = section.body,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = NothingMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NothingWhite,
                        contentColor = NothingBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "ПОНЯТНО",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }
}
