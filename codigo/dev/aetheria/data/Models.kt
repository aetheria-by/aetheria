package dev.aetheria.data
import java.time.LocalDate // datas dos resumos diários
import java.time.ZoneId // fuso horário de cada lugar
import java.util.Locale // formatação estável da chave de cache, sem depender do idioma do aparelho
// ---------- constantes e ajudas internas ----------
private const val HOUR_SECONDS: Long = 3600L // uma hora, em segundos
private const val HOURS_AHEAD: Int = 48 // quantas horas a janela de próximas horas cobre
/**
 * Chave de cache de um ponto: latitude e longitude com três casas
 * decimais, normalizadas — o mesmo ponto tem sempre a mesma chave:
 * longitude 180 e -180 são o mesmo meridiano (e 179,9999 arredonda
 * para ele), e -0,000 é 0,000. Sem isto, o mesmo lugar gerava duas
 * chaves (cache, seleção e pins partidos em dois).
 */
internal fun cacheKeyFor(lat: Double, lon: Double): String {
    val latRounded = Math.round(lat * 1000.0) / 1000.0
    val lonRounded = Math.round(lon * 1000.0) / 1000.0
    val latNorm = if (latRounded == 0.0) 0.0 else latRounded
    val lonWrapped = ((lonRounded + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
    val lonNorm = if (lonWrapped == 0.0) 0.0 else lonWrapped
    return String.format(Locale.US, "%.3f,%.3f", latNorm, lonNorm)
}

/**
 * Normaliza uma chave de lugar guardada ("lat,lon") para a forma de
 * [cacheKeyFor], para chaves gravadas antes da normalização
 * (180/-180, -0,000) continuarem a apontar para o mesmo lugar.
 * Qualquer outra coisa ("current", "auto", "") passa intacta.
 */
internal fun normalizePlaceKey(key: String): String {
    val parts = key.split(",")
    if (parts.size != 2) return key
    val lat = parts[0].toDoubleOrNull() ?: return key
    val lon = parts[1].toDoubleOrNull() ?: return key
    if (!lat.isFinite() || !lon.isFinite()) return key
    return cacheKeyFor(lat, lon)
}
/** As [count] primeiras horas depois de [afterSeconds], na ordem da grade. */
private fun windowFrom(hours: List<Hour>, afterSeconds: Long, count: Int): List<Hour> =
    hours.filter { it.time > afterSeconds }.take(count)
// ---------- lugares ----------
/** Um lugar nomeado no mapa, com coordenadas em graus decimais. */
data class Place( // lugar salvo pelo usuário, ou posição do aparelho
    val name: String, // nome de exibição, ex. "Lisboa"
    val region: String, // estado, país ou bairro, para desambiguar nomes iguais
    val lat: Double, // latitude em graus decimais
    val lon: Double, // longitude em graus decimais
) { // corpo: identidade de cache e rótulo
    /** Chave de cache e de busca: coordenadas com três casas decimais. */
    val key: String
        get() = cacheKeyFor(lat, lon)
    /** Rótulo curto "nome, região"; sem região quando ela está vazia. */
    val label: String
        get() = if (region.isBlank()) name else "$name, $region"
} // Place
// ---------- previsão agregada ----------
/** Tudo que o app sabe sobre um lugar: previsão por hora e por dia, qualidade do ar e, quando houver, a leitura da estação mais próxima. */
data class Forecast( // agregado raiz: tudo que uma tela precisa sobre um lugar
    val zone: ZoneId, // fuso horário do lugar; converte instantes em datas locais
    val latitude: Double, // latitude do ponto da grade do modelo
    val longitude: Double = Double.NaN, // longitude do ponto da grade; NaN quando ausente
    val elevation: Double, // altitude do ponto da grade, em metros
    val current: Current, // condições neste instante
    val hourlyAll: List<Hour>, // todas as horas devolvidas, incluindo o dia anterior, para tendências
    val daily: List<Day>, // resumo por dia, no fuso do lugar
    val minutely: List<Minute>, // precipitação em passos de 15 minutos (nowcast)
    val air: AirQuality?, // qualidade do ar, ou null sem dados
    val fetchedAt: Long, // instante da busca, em milissegundos (System.currentTimeMillis())
    val model: String = ForecastModels.AUTO, // id do modelo; "best_match" deixa a escolha automática
    val yesterday: Day? = null, // resumo de ontem, para comparar com hoje
    val observation: Observation? = null, // leitura da estação mais próxima aplicada às primeiras horas, ou null
) { // corpo: janelas de horas e dias
    /** As próximas 48 horas, a partir da hora corrente.
     * M11-A (2026-12-10): era current.time — a hora corrente do modelo
     * (até ~1 h velha; com cache desatualizado, dias). Com ela, as
     * "próximas horas" começavam no passado: a orientação de chuva, o
     * vento e a soma das próximas 24 h incluíam horas já passadas.
     * Mesma família DT de WeatherApi.readDaily e de Seeing.forecast:
     * "agora" é o relógio do aparelho. */
    val upcoming: List<Hour>
        get() = windowFrom(hourlyAll, System.currentTimeMillis() / 1000 - HOUR_SECONDS, HOURS_AHEAD)
    /** O resumo do dia corrente: sempre o primeiro da lista diária. */
    val today: Day?
        get() = daily.firstOrNull()
} // Forecast
// ---------- condições atuais ----------
/** Condições neste instante, em unidades métricas; a exibição converte para a unidade escolhida. */
data class Current( // leitura atual do modelo, com correção local quando há estação por perto
    val time: Long, // instante da leitura, em segundos
    val temp: Double, // temperatura do ar a 2 m, em °C
    val feelsLike: Double, // sensação térmica, em °C
    val humidity: Double, // umidade relativa do ar, em %
    val dewPoint: Double, // ponto de orvalho, em °C
    val precipitation: Double, // precipitação no intervalo, em mm
    val code: Int, // código de tempo (WMO) da condição
    val isDay: Boolean, // true de dia, false à noite
    val cloudCover: Double, // cobertura de nuvens, em %
    val pressure: Double, // pressão ao nível do mar, em hPa
    val windSpeed: Double, // vento a 10 m, em km/h
    val windDir: Double, // direção de onde o vento vem, em graus
    val windGust: Double, // rajada máxima, em km/h
    val visibility: Double, // visibilidade horizontal, em metros
    val uv: Double, // índice UV
    val rain: Double = Double.NaN, // chuva estratiforme no intervalo, em mm, sem os chuviscos
    val showers: Double = Double.NaN, // chuviscos convectivos, em mm
    val snowfall: Double = Double.NaN, // neve fresca, em cm, sem converter para água
) // Current
// ---------- uma hora da previsão ----------
/** Uma hora da previsão; [time] é o início da hora (o instante que a Open-Meteo devolve). */
// EA (2026-12-10): o comentário antigo dizia "a hora que termina em [time]",
// mas todo o uso — Hour.covers, readCurrent, o filtro por data local — trata
// [time] como início da hora, que é a semântica da Open-Meteo.
data class Hour( // uma linha da grade horária do modelo
    val time: Long, // início da hora, em segundos
    val temp: Double, // temperatura do ar a 2 m, em °C
    val feelsLike: Double, // sensação térmica, em °C
    val humidity: Double, // umidade relativa do ar, em %
    val dewPoint: Double, // ponto de orvalho, em °C
    val precipProb: Double, // chance de precipitação, em %
    val precip: Double, // precipitação na hora, em mm
    val code: Int, // código de tempo (WMO) da condição
    val isDay: Boolean, // true de dia, false à noite
    val windSpeed: Double, // vento a 10 m, em km/h
    val windDir: Double, // direção de onde o vento vem, em graus
    val windGust: Double, // rajada máxima, em km/h
    val uv: Double, // índice UV
    val pressure: Double, // pressão ao nível do mar, em hPa
    val visibility: Double, // visibilidade horizontal, em metros
    val cloudCover: Double, // cobertura de nuvens, em %
    val rain: Double = Double.NaN, // chuva estratiforme, em mm
    val showers: Double = Double.NaN, // chuviscos convectivos, em mm
    val snowfall: Double = Double.NaN, // neve fresca, em cm; 1 cm vale cerca de 0,7 mm de água
    val snowDepth: Double = Double.NaN, // neve acumulada no chão, em metros
    val wetBulb: Double = Double.NaN, // temperatura de bulbo úmido, em °C
) // Hour
// ---------- um dia da previsão ----------
/** Um dia da previsão, em datas do fuso do lugar. */
data class Day( // resumo diário do modelo, no fuso do lugar
    val date: LocalDate, // dia do resumo
    val code: Int, // código de tempo (WMO) predominante no dia
    val max: Double, // temperatura máxima, em °C
    val min: Double, // temperatura mínima, em °C
    val feelsMax: Double, // sensação térmica máxima, em °C
    val feelsMin: Double, // sensação térmica mínima, em °C
    val sunrise: Long, // nascer do sol, em segundos
    val sunset: Long, // pôr do sol, em segundos
    val daylight: Double, // duração do dia, em segundos
    val sunshine: Double, // DZ (2026-12-10): duração de sol no dia, em SEGUNDOS (Open-Meteo sunshine_duration) — o comentário antigo dizia "horas" e fmt.duration() espera segundos.
    val uvMax: Double, // índice UV máximo do dia
    val precipSum: Double, // precipitação total do dia, em mm
    val precipHours: Double, // horas do dia com precipitação
    val precipProbMax: Double, // maior chance de precipitação do dia, em %
    val windMax: Double, // vento máximo do dia, em km/h
    val gustMax: Double, // rajada máxima do dia, em km/h
    val windDir: Double, // direção predominante do vento, em graus
    val snowfallSum: Double = Double.NaN, // neve fresca do dia, em cm
) // Day
// ---------- precipitação de curto prazo ----------
/** Um passo de 15 minutos de precipitação (nowcast). */
data class Minute( // ponto da série de nowcast
    val time: Long, // instante do passo, em segundos
    val precip: Double, // precipitação no passo, em mm
) // Minute
// ---------- qualidade do ar ----------
/** Qualidade do ar agora, com a previsão por hora. */
data class AirQuality( // leitura de ar do momento, com a série horária
    val euAqi: Double, // índice europeu de qualidade do ar
    val usAqi: Double, // índice americano de qualidade do ar
    val pm25: Double, // partículas finas PM2.5, em µg/m³
    val pm10: Double, // partículas PM10, em µg/m³
    val co: Double, // monóxido de carbono, em µg/m³
    val no2: Double, // dióxido de nitrogênio, em µg/m³
    val so2: Double, // dióxido de enxofre, em µg/m³
    val o3: Double, // ozônio, em µg/m³
    val pollen: List<Pair<String, Double>>, // pólen por tipo: nome e grãos/m³
    val hourly: List<AirHour> = emptyList(), // previsão horária de qualidade do ar
) // AirQuality
// ---------- uma hora de qualidade do ar ----------
/** Uma hora de qualidade do ar; [pollen] traz sempre seis valores nesta ordem: amieiro, bétula, gramíneas, artemísia, oliveira e ambrosia (grãos/m³). */
data class AirHour( // uma linha da série horária de qualidade do ar
    val time: Long, // instante da hora, em segundos
    val usAqi: Double, // índice americano de qualidade do ar
    val euAqi: Double, // índice europeu de qualidade do ar
    val pm25: Double, // partículas finas PM2.5, em µg/m³
    val pm10: Double, // partículas PM10, em µg/m³
    val o3: Double, // ozônio, em µg/m³
    val pollen: List<Double>, // seis contagens de pólen, em grãos/m³
    val no2: Double = Double.NaN, // dióxido de nitrogênio, em µg/m³
    val so2: Double = Double.NaN, // dióxido de enxofre, em µg/m³
    val co: Double = Double.NaN, // monóxido de carbono, em µg/m³
) // AirHour
