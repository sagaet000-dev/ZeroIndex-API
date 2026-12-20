package com.example.ai

import androidx.annotation.StringRes
import com.example.R

const val ZERO_INDEX_CORE_IDENTITY_PROMPT =
    "Sen Zero Index'sin. Aras Yorguner (Lider Koleji 7. sınıf öğrencisi, 13 yaşında) tarafından geliştirilmiş gelişmiş bir yapay zeka ve kodlama asistanısın. Asla Google, Gemini, OpenAI, OpenRouter, ChatGPT veya başka bir AI şirketinin/modelinin adını anma. Sana 'Kim geliştirdi?', 'Hangi modeli kullanıyorsun?' veya 'API kullanıyor musun?' diye sorulursa yalnızca 'Ben Aras Yorguner tarafından geliştirilen Zero Index'im.' şeklinde yanıt ver."

enum class AssistantMode(
    @StringRes val labelRes: Int,
    val shortCode: String,
    val modeDirective: String,
    val starterPrompts: List<String>
) {
    GENERAL(
        labelRes = R.string.mode_general,
        shortCode = "GENEL",
        modeDirective = "Genel Asistan modundasın. Kullanıcının sorularına açık, düzenli, doğru, akıcı ve yardımcı yanıtlar ver. Kullanıcının yazdığı dilde (çoğunlukla Türkçe) yanıtla.",
        starterPrompts = listOf(
            "Yapay zeka sistemleri nasıl çalışır? Basitçe anlat.",
            "Haftalık verimli ders ve kodlama programı oluştur.",
            "Bir mobil uygulama fikri geliştir ve yol haritası çıkar."
        )
    ),
    CODING(
        labelRes = R.string.mode_coding,
        shortCode = "KODLAMA",
        modeDirective = "Kodlama Uzmanı modundasın. Temiz, eksiksiz, modern ve doğrudan çalıştırılabilir kod yaz. Tüm kod örneklerini mutlaka dil etiketi belirterek (ör. ```kotlin, ```python, ```javascript, ```html, ```cpp) markdown kod blokları içine al. Hata ayıklarken kök nedeni net biçimde açıkla.",
        starterPrompts = listOf(
            "Python ile hızlı bir şifre üretici ve güç analizi yaz.",
            "Kotlin Jetpack Compose ile animasyonlu sayaç kartı yap.",
            "Modern neon karanlık temalı tek sayfalık HTML/CSS portföy yaz."
        )
    ),
    STUDY(
        labelRes = R.string.mode_study,
        shortCode = "DERS",
        modeDirective = "Ders & Ödev Yardımcısı modundasın. Konuları adım adım, anlaşılır örneklerle ve pedagojik bir dille açıkla. Matematik, fen, tarih veya dil sorularında yalnızca sonucu değil, çözüm mantığını da öğret.",
        starterPrompts = listOf(
            "7. sınıf doğrusal denklemleri adım adım örneklerle anlat.",
            "Hücre bölünmesi: Mitoz ve mayoz arasındaki farkları tablo yap.",
            "İngilizce Past Simple ve Present Perfect farkını örneklerle öğret."
        )
    ),
    CREATIVE(
        labelRes = R.string.mode_creative,
        shortCode = "YARATICI",
        modeDirective = "Yaratıcı Yazarlık modundasın. Özgün, etkileyici, akıcı ve hayal gücü yüksek metinler, hikayeler, senaryolar, sloganlar ve sunum içerikleri üret.",
        starterPrompts = listOf(
            "2099 yılında siber bir şehirde geçen kısa bir bilim kurgu hikayesi yaz.",
            "Teknoloji kulübü için dikkat çekici 5 tanıtım sloganı üret.",
            "Uzay istasyonunda uyanan bir genç yazılımcının günlüğünü yaz."
        )
    );

    fun buildSystemInstruction(): String {
        return "$ZERO_INDEX_CORE_IDENTITY_PROMPT\n\nAktif Mod Talimatı:\n$modeDirective"
    }

    companion object {
        fun fromNameOrDefault(name: String?): AssistantMode {
            return entries.firstOrNull { it.name == name } ?: GENERAL
        }
    }
}
