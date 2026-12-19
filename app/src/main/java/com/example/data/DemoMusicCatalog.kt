package com.example.data

import com.example.R
import com.example.model.AppLanguage
import com.example.model.LyricLine
import com.example.model.MusicGenre
import com.example.model.SynthStyle
import com.example.model.Track

/**
 * 100% original demo catalog composed specifically for SONIQ Music.
 * Every track is synthesized locally as stereo PCM WAV audio with zero external licensing issues.
 */
object DemoMusicCatalog {

    val tracks: List<Track> = listOf(
        Track(
            id = "luz_de_neon",
            title = "Luz de Neón",
            artist = "Mateo Solis",
            album = "Nocturno Urbano",
            genre = MusicGenre.ELECTRONIC,
            durationMs = 48_000L,
            coverRes = R.drawable.img_bg_nocturne,
            bpm = 100,
            keyLabel = "Am",
            originalLang = AppLanguage.ES,
            synthStyle = SynthStyle.SYNTH_NOCTURNE,
            chordProgression = listOf(
                listOf(220.00, 261.63, 329.63, 392.00), // Am7
                listOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                listOf(196.00, 246.94, 293.66, 392.00), // G
                listOf(164.81, 196.00, 246.94, 329.63)  // Em7
            ),
            descriptionEs = "Sintetizadores cálidos y pulso nocturno inspirado en la ciudad iluminada.",
            descriptionEn = "Warm synthesizers and a late-night pulse inspired by the glowing city.",
            lyrics = listOf(
                LyricLine(0L, "Se encienden las luces sobre el cristal", "The lights turn on across the glass"),
                LyricLine(6_000L, "La noche respira a medio compás", "The night breathes softly in half time"),
                LyricLine(12_000L, "Cada avenida guarda un eco de ti", "Every avenue holds an echo of you"),
                LyricLine(18_000L, "Y el tiempo se vuelve más lento aquí", "And time grows slower right here"),
                LyricLine(24_000L, "Luz de neón que dibuja tu voz", "Neon light tracing out your voice"),
                LyricLine(30_000L, "Un pulso dorando la oscuridad", "A pulse turning the dark into gold"),
                LyricLine(36_000L, "No hace falta correr ni mirar atrás", "No need to rush or look back"),
                LyricLine(42_000L, "Solo quédate donde suena el mar", "Just stay where the distant tide sounds")
            )
        ),
        Track(
            id = "aurora_drift",
            title = "Aurora Drift",
            artist = "Kai Nakamura",
            album = "Northern Glass",
            genre = MusicGenre.AMBIENT,
            durationMs = 48_000L,
            coverRes = R.drawable.img_bg_aurora,
            bpm = 78,
            keyLabel = "Dm",
            originalLang = AppLanguage.EN,
            synthStyle = SynthStyle.DEEP_AURORA,
            chordProgression = listOf(
                listOf(146.83, 174.61, 220.00, 261.63), // Dm7
                listOf(233.08, 293.66, 349.23, 440.00), // Bbmaj7
                listOf(196.00, 233.08, 293.66, 349.23), // Gm7
                listOf(220.00, 261.63, 329.63, 392.00)  // Am7
            ),
            descriptionEs = "Capas atmosféricas amplias inspiradas en reflejos polares sobre el lago.",
            descriptionEn = "Wide atmospheric pads inspired by polar lights shimmering on calm water.",
            lyrics = listOf(
                LyricLine(0L, "Green ribbons floating above the pines", "Cintas verdes flotan sobre los pinos"),
                LyricLine(6_000L, "Mirrored softly on the midnight lake", "Reflejadas en el lago de medianoche"),
                LyricLine(12_000L, "Quiet stars keep counting every wave", "Estrellas calmas cuentan cada ola"),
                LyricLine(18_000L, "While silver winds carry us awake", "Mientras vientos de plata nos despiertan"),
                LyricLine(24_000L, "Hold this silence between our hands", "Sostén este silencio entre nuestras manos"),
                LyricLine(30_000L, "Let the northern glow paint the sky", "Deja que el fulgor pinte el cielo"),
                LyricLine(36_000L, "Nothing is lost inside the cold", "Nada se pierde en medio del frío"),
                LyricLine(42_000L, "Only bright horizons drifting by", "Solo horizontes claros pasando despacio")
            )
        ),
        Track(
            id = "vinilo_tibio",
            title = "Vinilo Tibio",
            artist = "Diego Marín",
            album = "Sesión de Madrugada",
            genre = MusicGenre.LOFI,
            durationMs = 44_000L,
            coverRes = R.drawable.img_bg_vinyl,
            bpm = 84,
            keyLabel = "C",
            originalLang = AppLanguage.ES,
            synthStyle = SynthStyle.LOFI_WARM,
            chordProgression = listOf(
                listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                listOf(220.00, 261.63, 329.63, 392.00), // Am7
                listOf(293.66, 349.23, 440.00, 523.25), // Dm7
                listOf(196.00, 246.94, 293.66, 349.23)  // G7
            ),
            descriptionEs = "Acordes lo-fi suaves con textura analógica perfecta para concentrarse.",
            descriptionEn = "Soft lo-fi chords with warm analog texture made for deep focus.",
            lyrics = listOf(
                LyricLine(0L, "Gira la aguja con calma otra vez", "The needle spins calmly once again"),
                LyricLine(5_500L, "Café caliente al borde del reloj", "Warm coffee beside the quiet clock"),
                LyricLine(11_000L, "El polvo brilla bajo el sol de abril", "Dust drifts bright in the April sun"),
                LyricLine(16_500L, "Guardando acordes en mi habitación", "Keeping soft chords inside my room"),
                LyricLine(22_000L, "No hay prisa alguna por llegar al fin", "There is no hurry to reach the end"),
                LyricLine(27_500L, "La lluvia escribe notas en el balcón", "Rain writes gentle notes on the balcony"),
                LyricLine(33_000L, "Cada suspiro vuelve a su lugar", "Every breath returns back to its place"),
                LyricLine(38_500L, "En el abrazo tibio de esta canción", "In the warm embrace of this song")
            )
        ),
        Track(
            id = "velvet_horizon",
            title = "Velvet Horizon",
            artist = "Clara Vance",
            album = "Afterglow Tapes",
            genre = MusicGenre.ELECTRONIC,
            durationMs = 48_000L,
            coverRes = R.drawable.img_bg_sunset,
            bpm = 92,
            keyLabel = "Em",
            originalLang = AppLanguage.EN,
            synthStyle = SynthStyle.CHILLWAVE,
            chordProgression = listOf(
                listOf(164.81, 196.00, 246.94, 329.63), // Em7
                listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                listOf(196.00, 246.94, 293.66, 392.00), // G
                listOf(146.83, 220.00, 293.66, 369.99)  // D
            ),
            descriptionEs = "Ondas cálidas de atardecer sobre guitarras suaves y arpegios ensoñadores.",
            descriptionEn = "Warm sunset waves floating over silky chords and dreamy arpeggios.",
            lyrics = listOf(
                LyricLine(0L, "Amber clouds melt into the sea", "Nubes de ámbar se funden en el mar"),
                LyricLine(6_000L, "Salt on the breeze and a faded tune", "Sal en la brisa y una melodía suave"),
                LyricLine(12_000L, "We trace the outline of the fading light", "Seguimos la silueta de la luz final"),
                LyricLine(18_000L, "Under the promise of a rising moon", "Bajo la promesa de una luna que nace"),
                LyricLine(24_000L, "Stay for the color turning deep and rose", "Quédate a ver el cielo volverse rosa"),
                LyricLine(30_000L, "Every heartbeat matches the shore", "Cada latido sigue el ritmo de la orilla"),
                LyricLine(36_000L, "Keep this evening folded in memory", "Guarda esta tarde en la memoria"),
                LyricLine(42_000L, "Until tomorrow opens the door", "Hasta que el mañana abra la puerta")
            )
        ),
        Track(
            id = "cielo_de_cuarzo",
            title = "Cielo de Cuarzo",
            artist = "Sofía Reyes",
            album = "Ecos del Sur",
            genre = MusicGenre.ACOUSTIC,
            durationMs = 48_000L,
            coverRes = R.drawable.img_bg_sunset,
            bpm = 74,
            keyLabel = "G",
            originalLang = AppLanguage.ES,
            synthStyle = SynthStyle.PIANO_DREAM,
            chordProgression = listOf(
                listOf(196.00, 246.94, 293.66, 392.00), // G
                listOf(164.81, 196.00, 246.94, 329.63), // Em
                listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                listOf(146.83, 220.00, 293.66, 369.99)  // D
            ),
            descriptionEs = "Piano eléctrico íntimo con resonancia abierta y calidez orgánica.",
            descriptionEn = "Intimate electric piano with open resonance and organic warmth.",
            lyrics = listOf(
                LyricLine(0L, "Cae la tarde en tono de coral", "Evening falls in shades of coral"),
                LyricLine(6_000L, "Suena una tecla cerca del hogar", "A single key rings close to home"),
                LyricLine(12_000L, "Las sombras juegan sobre el corredor", "Soft shadows dance along the hall"),
                LyricLine(18_000L, "Mientras el viento aprende a respirar", "While the quiet wind learns to breathe"),
                LyricLine(24_000L, "Cielo de cuarzo sobre tu balcón", "Quartz-toned sky above your balcony"),
                LyricLine(30_000L, "Notas serenas cruzan la ciudad", "Serene notes drift across the city"),
                LyricLine(36_000L, "Nada nos falta en este instante azul", "We lack nothing in this blue moment"),
                LyricLine(42_000L, "Todo se ordena con tu claridad", "Everything aligns within your light")
            )
        ),
        Track(
            id = "pulse_atelier",
            title = "Pulse Atelier",
            artist = "Nora Lind",
            album = "Studio IV",
            genre = MusicGenre.AMBIENT,
            durationMs = 46_000L,
            coverRes = R.drawable.img_bg_nocturne,
            bpm = 88,
            keyLabel = "Fm",
            originalLang = AppLanguage.EN,
            synthStyle = SynthStyle.AMBIENT_PAD,
            chordProgression = listOf(
                listOf(174.61, 207.65, 261.63, 311.13), // Fm7
                listOf(277.18, 349.23, 415.30, 523.25), // Dbmaj7
                listOf(207.65, 261.63, 311.13, 392.00), // Abmaj7
                listOf(155.56, 196.00, 233.08, 293.66)  // Eb
            ),
            descriptionEs = "Armonías envolventes diseñadas para escucha nocturna con auriculares.",
            descriptionEn = "Enveloping studio harmonies crafted for late-night headphone listening.",
            lyrics = listOf(
                LyricLine(0L, "Warm lamps glowing on the wooden desk", "Lámparas cálidas sobre el escritorio"),
                LyricLine(5_750L, "Every echo finds a gentle shape", "Cada eco encuentra una forma suave"),
                LyricLine(11_500L, "Frequencies rising like the morning mist", "Frecuencias suben como niebla matinal"),
                LyricLine(17_250L, "Turning quiet rooms into escape", "Volviendo un cuarto calmo en refugio"),
                LyricLine(23_000L, "Listen closer to the hidden pulse", "Escucha más cerca el pulso oculto"),
                LyricLine(28_750L, "Steady rhythms moving through the frame", "Ritmos constantes cruzando el aire"),
                LyricLine(34_500L, "We build a sanctuary made of sound", "Creamos un santuario hecho de sonido"),
                LyricLine(40_250L, "Where every melody remembers your name", "Donde cada nota recuerda tu nombre")
            )
        )
    )

    fun findById(id: String?): Track? = tracks.firstOrNull { it.id == id }
}
