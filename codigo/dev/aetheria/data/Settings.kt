package dev.aetheria.data
// ---------- tema e unidades ----------
// Cada enum grava o nome da entrada nas preferências: o nome é o formato
// salvo, por isso nenhuma entrada pode ser renomeada, removida ou reordenada.
/** Como o tema claro/escuro é escolhido. */
enum class ThemeMode { // o nome da entrada é o valor gravado nas preferências
    SYSTEM, // segue o tema do sistema
    LIGHT, // sempre claro
    DARK; // sempre escuro
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [SYSTEM]. */
        fun fromStored(raw: String?): ThemeMode = entries.firstOrNull { it.name == raw } ?: SYSTEM
    } // companion
} // ThemeMode
/** Efeito de vidro das superfícies: opaco, translúcido ou fosco com desfoque real do céu animado. */
enum class GlassMode { // o nome da entrada é o valor gravado nas preferências
    STANDARD, // superfícies opacas
    TRANSLUCENT, // superfícies translúcidas
    FROSTED, // vidro fosco com desfoque real e véu leitoso
    BLUR; // desfoque real do fundo, sem véu leitoso
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; FROSTED (Fosco, removido 2026-12-13) migra para BLUR, o mais próximo; desconhecidos caem para [TRANSLUCENT]. */
        fun fromStored(raw: String?): GlassMode =
            if (raw == FROSTED.name) BLUR else entries.firstOrNull { it.name == raw } ?: TRANSLUCENT
    } // companion
} // GlassMode
/** Quantidade de desfoque dos visuais Desfoque e Fosco. */
enum class BlurLevel(val radiusDp: Float) {
    DEFAULT(20f),
    LESS(6f),
    MEDIUM(12f),
    MAXIMUM(24f);
    val stored: String get() = name
    companion object {
        fun fromStored(raw: String?): BlurLevel = entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}
/** Arredondamento dos cards; DEFAULT é o Muito. */
enum class CardRounding(val radiusDp: Float) {
    DEFAULT(36f),
    SMALL(12f),
    MEDIUM(24f),
    LARGE(36f);
    val stored: String get() = name
    companion object {
        fun fromStored(raw: String?): CardRounding = entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}
/** Unidade de temperatura. */
enum class TempUnit { // o nome da entrada é o valor gravado nas preferências
    C, // graus Celsius
    F; // graus Fahrenheit
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [C]. */
        fun fromStored(raw: String?): TempUnit = entries.firstOrNull { it.name == raw } ?: C
    } // companion
} // TempUnit
/** Unidade de velocidade do vento. */
enum class WindUnit { // o nome da entrada é o valor gravado nas preferências
    KMH, // quilômetros por hora
    MS, // metros por segundo
    MPH, // milhas por hora
    KN; // nós
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [KMH]. */
        fun fromStored(raw: String?): WindUnit = entries.firstOrNull { it.name == raw } ?: KMH
    } // companion
} // WindUnit
/** Unidade de precipitação. */
enum class PrecipUnit { // o nome da entrada é o valor gravado nas preferências
    MM, // milímetros
    IN; // polegadas
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [MM]. */
        fun fromStored(raw: String?): PrecipUnit = entries.firstOrNull { it.name == raw } ?: MM
    } // companion
} // PrecipUnit
/** Unidade de pressão atmosférica. */
enum class PressureUnit { // o nome da entrada é o valor gravado nas preferências
    HPA, // hectopascais
    INHG, // polegadas de mercúrio
    MMHG; // milímetros de mercúrio
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [HPA]. */
        fun fromStored(raw: String?): PressureUnit = entries.firstOrNull { it.name == raw } ?: HPA
    } // companion
} // PressureUnit
/** Unidade de distância. */
enum class DistanceUnit { // o nome da entrada é o valor gravado nas preferências
    KM, // quilômetros
    MI; // milhas
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [KM]. */
        fun fromStored(raw: String?): DistanceUnit = entries.firstOrNull { it.name == raw } ?: KM
    } // companion
} // DistanceUnit
/** Estilo de fundo dos cartões. */
enum class CardStyle { // o nome da entrada é o valor gravado nas preferências
    FILLED, // fundo preenchido
    OUTLINED, // só a borda
    NONE; // sem fundo nem borda
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [FILLED]. */
        fun fromStored(raw: String?): CardStyle = entries.firstOrNull { it.name == raw } ?: FILLED
    } // companion
} // CardStyle
// ---------- cores e tipografia ----------
/** De onde vêm as cores do app. */
enum class ColorSource { // origem do esquema de cores
    /** Cores que acompanham o tempo lá fora, do âmbar ao azul da noite. */
    WEATHER, // segue o céu do momento
    /** Cores extraídas do papel de parede (Android 12 ou mais recente). */
    MATERIAL_YOU; // vem do papel de parede
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [MATERIAL_YOU]. O nome removido CUSTOM (a antiga origem "Personalizada") migra explicitamente para [MATERIAL_YOU] (Plano de fundo) — ver Prefs.loadSettings. */
        fun fromStored(raw: String?): ColorSource = entries.firstOrNull { it.name == raw } ?: WEATHER
    } // companion
} // ColorSource
/** Intensidade da paleta gerada a partir de uma semente de cor. */
enum class PaletteStyle { // força da paleta gerada
    BALANCED, // tons contidos e equilibrados
    VIBRANT, // tons fortes e saturados
    EXPRESSIVE; // tons dramáticos, com mais contraste
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [EXPRESSIVE]. */
        fun fromStored(raw: String?): PaletteStyle = entries.firstOrNull { it.name == raw } ?: EXPRESSIVE
    } // companion
} // PaletteStyle
/** Desenho da fonte de exibição; três opções com formas distintas. */
enum class FontStyle { // família tipográfica da interface
    DEFAULT, // fonte padrão do app, variável em largura, peso e arredondamento
    GROTESK, // desenho geométrico e reto
    DYSLEXIC; // desenho pensado para facilitar a leitura
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [DEFAULT]. */
        fun fromStored(raw: String?): FontStyle = entries.firstOrNull { it.name == raw } ?: DEFAULT
    } // companion
} // FontStyle
/** Formato dos cantos da fonte. */
enum class FontEdges { // cantos da tipografia
    SHARP, // cantos retos
    ROUNDED; // cantos arredondados
    /** Texto exato gravado nas preferências; o nome da entrada é o formato salvo e não pode mudar. */
    val stored: String get() = name
    companion object { // leitura tolerante de valores gravados
        /** Lê um nome gravado; nomes desconhecidos voltam para [ROUNDED]. */
        fun fromStored(raw: String?): FontEdges = entries.firstOrNull { it.name == raw } ?: ROUNDED
    } // companion
} // FontEdges
// EB (2026-12-10): HourlyStyle removido — sem interface e sem leitura
// no app; só ocupava as preferências (ver Prefs: a chave antiga é descartada).
// EB (2026-12-13): HomeCard/DetailTile removidos — os campos de layout
// cardOrder/hiddenCards/tileOrder/hiddenTiles não tinham nenhum
// consumidor no app (a ordem real vive em homeCardOrder/navOrder*/
// sectionOrder*); só ocupavam as preferências (ver Prefs: as chaves
// antigas são descartadas).
// ---------- preferências ----------
// Prefs lê e grava cada campo por uma chave própria; os nomes e a ordem dos
// parâmetros, assim como os valores padrão, fazem parte do formato salvo.
/** Preferências do usuário, com os valores padrão de uma instalação nova. */
data class Settings( // preferências; Prefs lê e grava cada campo por chave própria
    // ---- aparência ----
    val theme: ThemeMode = ThemeMode.SYSTEM, // tema claro/escuro; SYSTEM acompanha o sistema
    val oled: Boolean = true, // pretos puros em telas OLED
    val colorSource: ColorSource = ColorSource.WEATHER, // Tempo por padrão: cromo neutro, céu colorido; Plano de fundo tinge por escolha
    val paletteStyle: PaletteStyle = PaletteStyle.EXPRESSIVE, // intensidade da paleta gerada
    val fontStyle: FontStyle = FontStyle.DEFAULT, // desenho da fonte de exibição
    val fontEdges: FontEdges = FontEdges.ROUNDED, // cantos da fonte: retos ou arredondados
    val cardStyle: CardStyle = CardStyle.FILLED, // cartões preenchidos, contornados ou sem fundo
    val monoIcons: Boolean = false, // ícones de uma só cor
    val backgroundImages: Boolean = false, // imagens de fundo atrás da interface; desligado usa o fundo animado de estrelas
    // ---- efeitos de clima ----
    val animations: Boolean = true, // animações de chuva, neve e afins
    val pauseOnBatterySaver: Boolean = true, // pausa as animações com a economia de bateria
    val haptics: Boolean = true, // vibração ao tocar
    // ---- layout ----
    // EB (2026-12-10): "hourlyStyle" e "dailyDays" removidos — sem
    // interface e sem leitura no app; só ocupavam as preferências.
    val navOrderMoon: List<String> = emptyList(), // ordem das linhas da Lua, por nome de tela; vazio usa o padrão
    val navOrderSun: List<String> = emptyList(), // ordem das linhas do Sol, por nome de tela; vazio usa o padrão
    val homeCardOrder: List<String> = emptyList(), // ordem dos cartões do início, por chave; vazio usa o padrão
    val glassMode: GlassMode = GlassMode.TRANSLUCENT, // efeito de vidro das superfícies; TRANSLUCENT é o padrão de novas instalações, quem já escolheu mantém a escolha; quem tinha o vidro antigo desligado ("liquid_glass"=false) migra para STANDARD, não para TRANSLUCENT (ver Prefs.loadSettings)
    val translucencyLevel: Float = 0.5f, // intensidade do vidro: 0 = mais sólido, 1 = mais transparente; 0.5 mantém o aspecto de antes em todos os modos
    val blurLevel: BlurLevel = BlurLevel.DEFAULT, // quantidade de desfoque (Desfoque e Fosco)
    val cardRounding: CardRounding = CardRounding.DEFAULT, // arredondamento dos cards; Padrão (o Muito) numa instalação nova — quem já gravou uma escolha mantém-na
    val sectionOrderMoon: List<String> = emptyList(), // ordem das seções da Lua, por chave; vazio usa o padrão
    val sectionOrderSun: List<String> = emptyList(), // ordem das seções do Sol, por chave; vazio usa o padrão
    // ---- unidades ----
    val tempUnit: TempUnit = TempUnit.C, // unidade de temperatura
    val windUnit: WindUnit = WindUnit.KMH, // unidade de vento
    val precipUnit: PrecipUnit = PrecipUnit.MM, // unidade de precipitação
    val pressureUnit: PressureUnit = PressureUnit.HPA, // unidade de pressão
    val distanceUnit: DistanceUnit = DistanceUnit.KM, // unidade de distância
    val use24h: Boolean = true, // relógio de 24 horas
    // ---- dados ----
    val forecastModel: String = "best_match", // id do modelo de previsão; "best_match" deixa a escolha automática
    val localCorrection: Boolean = true, // aproxima as próximas horas da estação mais próxima (METAR)
    // EB (2026-12-10): "showDataSource" removido — o interruptor em Dados
    // prometia mostrar modelo e estação no fim da previsão, mas nenhum
    // código lia o valor; a chave antiga é descartada em Prefs.
    // ---- diversos ----
    val autoUpdate: Boolean = true, // verifica sozinho se há nova versão do app ao abrir; desligado, só verifica quando o usuário pedir
    val welcomeSeen: Boolean = false, // já viu a tela de boas-vindas (uma vez só, na instalação ou na primeira abertura após atualizar)
) { // corpo: atalhos derivados e migração de valores antigos
    /** Verdadeiro quando o tema claro/escuro segue o sistema. */
    val followsSystemTheme: Boolean
        get() = theme == ThemeMode.SYSTEM
    /** Verdadeiro quando o usuário fixou o tema escuro. */
    val isDarkDefault: Boolean
        get() = theme == ThemeMode.DARK
    /** Verdadeiro quando a temperatura é exibida em Fahrenheit. */
    val showsFahrenheit: Boolean
        get() = tempUnit == TempUnit.F
    /** Cópia com o layout de volta ao padrão; aparência, unidades e dados não mudam. */
    fun withDefaults(): Settings = copy(
        navOrderMoon = emptyList(),
        navOrderSun = emptyList(),
        homeCardOrder = emptyList(),
        sectionOrderMoon = emptyList(),
        sectionOrderSun = emptyList(),
    ) // só o layout volta ao padrão
} // Settings
// ---------- migração de valores antigos ----------
/** Converte o valor antigo "reading_font": só OPEN_DYSLEXIC vira DYSLEXIC; o resto devolve null para o chamador usar o estilo gravado. */
fun legacyReadingFontToStyle(stored: String?): FontStyle? = if (stored == "OPEN_DYSLEXIC") FontStyle.DYSLEXIC else null
