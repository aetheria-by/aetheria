@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings as AndroidSettings
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.aetheria.R
import dev.aetheria.data.Astro
import dev.aetheria.data.DeepSky
import dev.aetheria.data.Forecast
import dev.aetheria.data.Insights
import dev.aetheria.data.PlanetAppearance
import dev.aetheria.data.PlanetMoons
import dev.aetheria.data.Planets
import dev.aetheria.data.Prefs
import dev.aetheria.data.SkyChart
import dev.aetheria.data.StarAppearance
import dev.aetheria.ui.components.glassBorderOr
import dev.aetheria.ui.components.glassBorderStroke
import dev.aetheria.ui.components.glassOr
import dev.aetheria.ui.components.glassSurfaceColor
import dev.aetheria.ui.components.liquidGlassActive
import java.time.Instant
import java.util.IdentityHashMap
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Visão de realidade aumentada do céu (13.8.141).
 *
 * A câmera traseira ocupa a tela inteira ([PreviewView] em tela cheia,
 * sem barras nem margens, com `FILL_CENTER` para preencher sem
 * letterbox) e o catálogo da carta do céu é desenhado por cima: as
 * estrelas não vêm da câmera — vêm de [buildChartModel], o mesmo modelo
 * da carta — posicionadas pela orientação do aparelho (vetor de rotação,
 * com fallback para acelerômetro + magnetômetro).
 *
 * Estrelas suplementares (N1, 2026-12-10): o catálogo da carta só tem
 * 103 estrelas, por isso a RA soma [AR_EXTRA_STARS] — 1 518 estrelas
 * até mag 5,0 que não estão no catálogo da carta — desenhadas
 * como pontinhos sem rótulo e tocáveis, com a mesma ficha de detalhe
 * das outras estrelas. Não entram na carta nem na busca: só a RA as
 * mostra.
 *
 * Luas dos planetas (2026-12-10): as luas principais de
 * [PlanetMoons.forPlanet] entram como marcadores a mais, no mesmo
 * desenho da carta ([ChartKind.PLANET_MOON], pontinho cinzento sem
 * rótulo, tocável, com a ficha de detalhe da lua). A separação
 * angular é real (raio da órbita ÷ distância Terra–planeta), mas o
 * ângulo à volta do planeta é ilustrativo ([PlanetMoons.angleDeg]) —
 * o app não carrega efemérides por lua, como na carta — e a
 * separação real (minutos de arco) cairia debaixo do marcador do
 * planeta, por isso as luas são afastadas dele em espaço de ecrã
 * ([separateArMoonsFromPlanets]), como a carta faz com
 * `separateMoonFromPlanet`: o ponto desenhado não é a posição
 * verdadeira da lua, só um marcador à volta do planeta. Só aparecem
 * quando o planeta está visível na vista, e seguem-no porque o
 * vetor de cada lua é recalculado com o planeta em `arObjects`.
 * Mercúrio e Vénus não têm luas; a Lua da Terra já é um objeto do
 * modelo ([ChartKind.MOON]), não entra aqui.
 *
 * Reaproveitamento: o catálogo e os detalhes são os da carta. O modelo
 * é construído com campo de visão largo (150°) centrado na direção para
 * onde a câmera aponta, só para obter o conjunto de objetos; cada
 * objeto é então reprojetado aqui com o campo de visão da câmera
 * (anisotrópico, ver [AR_FOV_LONG_DEG]), porque a carta projeta com um
 * único FOV quadrado e a tela cheia precisa de horizontal e vertical
 * separados. Tocar num objeto abre os detalhes dele POR CIMA da câmera
 * (o mesmo DetailView da carta, numa folha por cima da prévia); voltar
 * fecha o detalhe e volta para a câmera, nunca para a carta.
 *
 * Limitações conhecidas: a precisão depende dos sensores do aparelho
 * (sem calibração de bússola o norte pode desviar); sem giroscópio a
 * suavidade cai; o campo de visão nominal do sensor (65°/48°) é
 * aproximado — o corte da prévia em si já é corrigido em runtime (ver
 * [arPreviewVisibleFractions]): o FOV efetivo na tela é o nominal
 * apertado pela fração visível do eixo cortado pelo FILL_CENTER.
 */

private const val AR_MODEL_FOV_DEG = 150.0
/** Campo de visão nominal da câmera traseira (graus): 65° no eixo
 * maior, 48° no menor — típico de um celular (~26 mm equiv.), para o
 * fluxo 4:3 que o CameraX escolhe por padrão (ver
 * [arPreviewVisibleFractions]). É o FOV do fluxo, não o da tela: a
 * prévia é cortada pelo FILL_CENTER para encher a tela, e a projeção
 * aperta estes valores pela fração visível de cada eixo. */
private const val AR_FOV_LONG_DEG = 65.0
private const val AR_FOV_SHORT_DEG = 48.0
/** A direção da câmera tem de mudar isto para o modelo ser reconstruído. */
private const val AR_RECENTER_DEG = 8.0
/** Distância máxima de toque, igual à da carta. */
private const val AR_TAP_RADIUS_PX = 56f
/** Dois marcadores contam como o mesmo ponto na tela dentro disto: a
 * constelação e a sua estrela-âncora têm o mesmo RA/Dec, por isso
 * projetam-se no mesmo pixel, enquanto a outra estrela do catálogo mais
 * próxima está a 2,02° (Sigma Scorpii de Antares, ~47 px em retrato) —
 * 4 px nunca as confunde. */
private const val AR_SAME_DOT_PX = 4f

/** Limite de magnitude das estrelas DESENHADAS na RA (N1, 2026-12-10):
 * mag ≤ 5,0, sem rótulo — só o pontinho. O limite da carta para o FOV
 * da câmera (labelMagLimit(65°) + 0,5 = 3,0) deixava a RA quase
 * vazia: o catálogo da carta só tem 103 estrelas, e na janela da
 * câmera (65° × ~30° em retrato, ~5% do céu) cabiam ~4 delas. Com o
 * catálogo suplementar ([AR_EXTRA_STARS]) a RA desenha tudo até 5,0 —
 * cerca de 75 estrelas na janela em retrato — e o limite passa a ser
 * o da RA, não o da carta. As estrelas mais fracas que isto não
 * entram: o catálogo suplementar também pára nos 5,0. */
private const val AR_STAR_DRAW_MAG = 5.0
/** Raio da vizinhança do modelo em que as estrelas suplementares são
 * calculadas (graus): o modelo da carta cobre ±77° do centro (FOV de
 * 150° com a margem de 1,15), e a câmera só mostra ±33° dele — 80°
 * deixa folga para o recentro de 8° sem recalcular a cada quadro. */
private const val AR_EXTRA_STAR_MAX_DIST_DEG = 80.0
/** Anel das luas à volta do planeta na RA, em px a zoom 1 (escala
 * com a pinça, como o marcador do planeta): o anel interno fica
 * fora do brilho do planeta (8,1 px) mais o brilho da lua (3,6 px),
 * e o vão de 30 px espalha as luas por vários anéis, em vez de as
 * amontoar num só — a posição de cada lua no anel vem de
 * [PlanetMoons.chartMinRadiusNorm] (0,30 interna a 0,70 externa),
 * a mesma escala logarítmica por órbita que a carta usa. Ver
 * [separateArMoonsFromPlanets]. */
private const val AR_MOON_RING_INNER_PX = 14f
private const val AR_MOON_RING_SPAN_PX = 30f

/**
 * Uma estrela suplementar só da RA: os campos que a ficha de detalhe
 * mostra (ver [SkyChart.Star]); temperatura e raio ficam sempre nulos
 * (o catálogo não os traz com confiança) e a ficha mostra "–".
 */
private data class ArStarDef(
    val raDeg: Double,
    val decDeg: Double,
    val mag: Double,
    val name: String,
    val constellation: String,
    val spectralType: String?,
    val distanceLy: Double?,
    val luminositySolar: Double?,
)

/**
 * Estrelas suplementares só da RA (N1, 2026-12-10): 1 518 estrelas
 * até mag 5,0 que NÃO estão no catálogo da carta (103 estrelas) —
 * são elas que enchem a janela da câmera, que só mostra ~5% do céu.
 *
 * Fonte: Yale Bright Star Catalogue, 5.ª edição (domínio público;
 * a versão em JSON de brettonw/YaleBrightStarCatalog, MIT, com
 * RA/Dec J2000 já consolidados), lido através da compilação HYG v3.8
 * (astronexus/HYG-Database), que traz as mesmas posições J2000 e
 * acrescenta distância, tipo espectral e constelação. Os valores
 * aqui são os factos do catálogo — posição, magnitude, tipo
 * espectral, distância — os mesmos que o catálogo da carta já
 * usa (ver [SkyChart]); nada de novo precisa de crédito.
 *
 * Verificação (2026-12-10, antes de gerar): as 1 527 posições
 * conferem com o BSC5 original (maior desvio 0,0042°, nenhuma acima
 * de 0,02°); a magnitude é a do HYG (luz combinada nas duplas —
 * é o que o olho vê — por isso difere do Vmag do BSC5 em 43
 * estrelas, até 2,77 mag na Ízar, uma dupla). Excluídas as 103
 * estrelas do catálogo da carta (por nome próprio, por designação
 * de Bayer e por proximidade < 0,1°), para nenhum ponto aparecer
 * duas vezes; e 3 estrelas sem nenhuma designação ficaram de fora
 * (são as companheiras B de duplas do catálogo, a 0,001–0,003°
 * da estrela principal — o mesmo pixel).
 *
 * Correção (rodada 3, 2026-12-10): a lista gerada tinha 1 527, mas
 * 9 pontos duplicados passaram — a exclusão por proximidade não
 * apanhou a companheira B de Porrima (γ Virginis, a 0,0074° da
 * estrela da carta) nem as segundas componentes de 8 duplas que
 * o HYG traz em duas linhas na mesma posição (a menos de 0,05°,
 * menos de 2 px na tela — o mesmo pixel em qualquer zoom, porque
 * o marcador cresce com a pinça na mesma proporção da separação):
 * ξ Scorpii (Graffias), ξ Ursae Majoris (Alula Australis),
 * γ Coronae Australis (HR 7227), β² Scorpii (Acrab),
 * θ² Serpentis (Alya), β² Tucanae, HR 6554 e θ² Orionis.
 * As 9 foram removidas e ficam 1 518; em cada par ficou a mais
 * brilhante (a primária). Os pares seguintes mais próximos
 * (ε¹/ε² Lyrae a 0,058°, e os restantes acima de 0,07°) são
 * estrelas distintas e ficam.
 *
 * Nomes: nome próprio (IAU) quando há; senão a designação de
 * Bayer com o nome da constelação em genitivo ("α Centauri"),
 * senão o número de Flamsteed ("61 Cygni"), senão HR/HD/HIP.
 * A constelação é o nome latino em nominativo, como no catálogo
 * da carta. As distâncias vêm da paralaxe (pc × 3,26156) e as
 * luminosidades do HYG; nulas quando o catálogo não as traz.
 *
 * Só a RA usa esta lista: não entra na carta, na busca nem nas
 * figuras de constelação. As estrelas são desenhadas como
 * pontinhos sem rótulo (ver [AR_STAR_DRAW_MAG]) e são tocáveis,
 * com a mesma ficha de detalhe das outras estrelas.
 */
private val AR_EXTRA_STARS = listOf(
    ArStarDef(346.0455, 50.0521, 4.64, "3 Andromedae", "Andromeda", "K0III", 176.7, 35.6),
    ArStarDef(32.1218, 37.8591, 4.78, "58 Andromedae", "Andromeda", "A5IV-V", 191.4, 36.7),
    ArStarDef(33.3055, 44.2317, 4.84, "60 Andromedae", "Andromeda", "K4III", 530.3, 266.9),
    ArStarDef(36.4059, 50.2786, 4.73, "65 Andromedae", "Andromeda", "K4III", 369.4, 143.2),
    ArStarDef(348.1374, 49.4062, 4.53, "7 Andromedae", "Andromeda", "F0V", 80.2, 8.12),
    ArStarDef(349.436, 49.0153, 4.82, "8 Andromedae", "Andromeda", "M2III", 563.3, 306.8),
    ArStarDef(20.5851, 45.5288, 4.87, "Adhil", "Andromeda", "K0III-IV", 214.4, 42.4),
    ArStarDef(25.4457, 42.6134, 4.96, "HR 483", "Andromeda", "G2V", 41.5, 1.47),
    ArStarDef(24.4981, 48.6282, 3.59, "Nembus", "Andromeda", "K3III", 177.2, 94.2),
    ArStarDef(24.1995, 41.4055, 4.1, "Titawin", "Andromeda", "F8V", 44.0, 3.63),
    ArStarDef(9.8319, 30.861, 3.27, "δ Andromedae", "Andromeda", "K3III", 105.5, 44.9),
    ArStarDef(9.639, 29.3118, 4.34, "ε Andromedae", "Andromeda", "G5III", 163.8, 40.4),
    ArStarDef(11.8347, 24.2672, 4.08, "ζ Andromedae", "Andromeda", "K1II", 189.2, 68.4),
    ArStarDef(14.3017, 23.4176, 4.4, "η Andromedae", "Andromeda", "G8III-IV", 229.7, 75.1),
    ArStarDef(4.2729, 38.6816, 4.61, "θ Andromedae", "Andromeda", "A2V", 308.9, 111.9),
    ArStarDef(354.5342, 43.2681, 4.29, "ι Andromedae", "Andromeda", "B8V", 499.5, 392.6),
    ArStarDef(355.102, 44.3339, 4.15, "κ Andromedae", "Andromeda", "B9IVn", 168.4, 50.8),
    ArStarDef(354.3908, 46.4582, 3.81, "λ Andromedae", "Andromeda", "G8III-IV", 86.1, 18.2),
    ArStarDef(14.1883, 38.4993, 3.86, "μ Andromedae", "Andromeda", "A5V", 129.7, 39.4),
    ArStarDef(12.4535, 41.0789, 4.53, "ν Andromedae", "Andromeda", "B5V SB", 617.7, 481.7),
    ArStarDef(345.4803, 42.326, 3.62, "ο Andromedae", "Andromeda", "B6pv SB", 686.6, 1377.0),
    ArStarDef(9.2202, 33.7193, 4.34, "π Andromedae", "Andromeda", "B5V", 598.5, 538.5),
    ArStarDef(4.5819, 36.7852, 4.51, "σ Andromedae", "Andromeda", "A2V", 134.8, 23.4),
    ArStarDef(25.1451, 40.577, 4.96, "τ Andromedae", "Andromeda", "B8III", 712.1, 430.9),
    ArStarDef(17.3755, 47.2418, 4.26, "φ Andromedae", "Andromeda", "B7III", 716.8, 831.8),
    ArStarDef(356.5085, 46.4203, 4.97, "ψ Andromedae", "Andromeda", "G5Ib", 1003.6, 848.0),
    ArStarDef(21.9137, 45.4067, 4.83, "ω Andromedae", "Andromeda", "F5IV", 93.3, 8.34),
    ArStarDef(156.7879, -31.0678, 4.28, "α Antliae", "Antlia", "K4III", 366.1, 213.0),
    ArStarDef(142.3113, -35.9513, 4.51, "ε Antliae", "Antlia", "K3III", 710.6, 649.2),
    ArStarDef(146.0504, -27.7695, 4.78, "θ Antliae", "Antlia", "A7V+", 339.4, 115.5),
    ArStarDef(164.1793, -37.1378, 4.6, "ι Antliae", "Antlia", "K0III", 190.1, 42.7),
    ArStarDef(221.9655, -79.0448, 3.83, "α Apodis", "Apus", "K5III", 446.8, 480.0),
    ArStarDef(250.7719, -77.5174, 4.23, "β Apodis", "Apus", "K0III", 157.0, 41.0),
    ArStarDef(248.3641, -78.8971, 3.86, "γ Apodis", "Apus", "K0IV SB", 156.3, 57.1),
    ArStarDef(245.0868, -78.6957, 4.68, "δ¹ Apodis", "Apus", "M5III", 762.0, 638.6),
    ArStarDef(260.498, -67.7707, 4.76, "ζ Apodis", "Apus", "K1III", 297.3, 90.3),
    ArStarDef(214.5582, -81.0078, 4.89, "η Apodis", "Apus", "A2m", 138.1, 17.3),
    ArStarDef(353.3193, -20.9145, 4.7, "101 Aquarii", "Aquarius", "A0V", 293.6, 93.0),
    ArStarDef(355.4409, -17.8165, 4.82, "104 Aquarii", "Aquarius", "G2Ib/II", 838.4, 679.2),
    ArStarDef(311.9343, -5.0277, 4.43, "3 Aquarii", "Aquarius", "M3IIIvar", 585.6, 474.7),
    ArStarDef(340.8968, -18.8304, 4.68, "66 Aquarii", "Aquarius", "K3III", 433.1, 206.3),
    ArStarDef(346.6702, -23.7431, 4.48, "86 Aquarii", "Aquarius", "G8III", 216.3, 61.8),
    ArStarDef(347.3616, -21.1724, 3.68, "88 Aquarii", "Aquarius", "K1III", 270.7, 202.3),
    ArStarDef(347.4787, -22.4576, 4.71, "89 Aquarii", "Aquarius", "A3IV:", 504.1, 271.6),
    ArStarDef(350.7426, -20.1006, 3.96, "98 Aquarii", "Aquarius", "K0III", 163.4, 57.0),
    ArStarDef(351.5116, -20.642, 4.38, "99 Aquarii", "Aquarius", "K4III", 283.4, 116.4),
    ArStarDef(311.919, -9.4958, 3.78, "Albali", "Aquarius", "A1V", 207.7, 108.7),
    ArStarDef(334.2085, -7.7833, 4.17, "Ancha", "Aquarius", "G8III-IV", 187.4, 61.8),
    ArStarDef(324.438, -7.8542, 4.68, "Bunda", "Aquarius", "A7V", 178.6, 35.1),
    ArStarDef(335.4141, -1.3873, 3.86, "Sadachbia", "Aquarius", "A0V", 163.7, 62.7),
    ArStarDef(331.446, -0.3199, 2.95, "Sadalmelik", "Aquarius", "G2Ib", 523.5, 1483.0),
    ArStarDef(322.8897, -5.5712, 2.9, "Sadalsuud", "Aquarius", "G0Ib", 537.3, 1635.0),
    ArStarDef(343.6626, -15.8208, 3.27, "Skat", "Aquarius", "A3V", 160.6, 103.8),
    ArStarDef(337.208, -0.02, 3.65, "ζ¹ Aquarii", "Aquarius", "F3III-IV", 91.9, 24.0),
    ArStarDef(338.8391, -0.1175, 4.04, "η Aquarii", "Aquarius", "B9IV-Vn", 167.9, 55.9),
    ArStarDef(331.6093, -13.8697, 4.29, "ι Aquarii", "Aquarius", "B8V", 175.2, 48.3),
    ArStarDef(343.1536, -7.5796, 3.73, "λ Aquarii", "Aquarius", "M2IIIvar", 385.1, 391.2),
    ArStarDef(313.1635, -8.9833, 4.73, "μ Aquarii", "Aquarius", "A3m", 157.3, 26.0),
    ArStarDef(317.3985, -11.3717, 4.5, "ν Aquarii", "Aquarius", "G8III", 159.3, 32.9),
    ArStarDef(330.8285, -2.1554, 4.74, "ο Aquarii", "Aquarius", "B7IVe", 435.5, 197.3),
    ArStarDef(336.3193, 1.3774, 4.8, "π Aquarii", "Aquarius", "B1Ve", 782.1, 602.0),
    ArStarDef(337.6617, -10.6779, 4.82, "σ Aquarii", "Aquarius", "A0IVs", 289.7, 81.1),
    ArStarDef(342.3979, -13.5926, 4.05, "τ² Aquarii", "Aquarius", "K5III", 317.6, 198.1),
    ArStarDef(348.5807, -6.049, 4.22, "φ Aquarii", "Aquarius", "M2III", 202.1, 68.5),
    ArStarDef(349.2123, -7.7265, 4.93, "χ Aquarii", "Aquarius", "M3III", 613.1, 328.1),
    ArStarDef(349.4759, -9.1825, 4.41, "ψ² Aquarii", "Aquarius", "B5Vn", 401.7, 227.4),
    ArStarDef(349.7403, -9.6107, 4.99, "ψ³ Aquarii", "Aquarius", "A0V", 261.6, 56.5),
    ArStarDef(348.9729, -9.0877, 4.24, "ψ¹ Aquarii", "Aquarius", "K0III", 149.8, 37.0),
    ArStarDef(355.6806, -14.5449, 4.49, "ω² Aquarii", "Aquarius", "B9V", 148.5, 28.9),
    ArStarDef(354.9461, -14.2222, 4.97, "ω¹ Aquarii", "Aquarius", "A7IV", 142.2, 17.0),
    ArStarDef(285.4201, -5.7391, 4.02, "12 Aquilae", "Aquila", "K1IIIvar", 143.9, 41.8),
    ArStarDef(290.1371, -5.4158, 4.98, "26 Aquilae", "Aquila", "G8III-IV", 154.2, 19.8),
    ArStarDef(307.4125, -2.8855, 4.91, "69 Aquilae", "Aquila", "K2III", 199.9, 35.5),
    ArStarDef(309.1818, -2.55, 4.91, "70 Aquilae", "Aquila", "K5II", 1299.4, 1502.0),
    ArStarDef(309.5845, -1.1051, 4.31, "71 Aquilae", "Aquila", "G8III SB", 337.3, 175.9),
    ArStarDef(298.562, 8.4615, 4.71, "Libertas", "Aquila", "K0III", 183.5, 36.0),
    ArStarDef(286.3525, 13.8635, 2.99, "Okab", "Aquila", "A0Vn", 83.0, 35.9),
    ArStarDef(291.3746, 3.1148, 3.36, "δ Aquilae", "Aquila", "F0IV", 50.6, 9.51),
    ArStarDef(284.9057, 15.0683, 4.02, "ε Aquilae", "Aquila", "K2III", 154.9, 48.5),
    ArStarDef(298.1182, 1.0057, 3.87, "η Aquilae", "Aquila", "F6Ibv SB", 1382.0, 4426.0),
    ArStarDef(302.8262, -0.8215, 3.24, "θ Aquilae", "Aquila", "B9.5III", 286.4, 339.5),
    ArStarDef(294.1803, -1.2866, 4.36, "ι Aquilae", "Aquila", "B5III", 391.1, 225.7),
    ArStarDef(294.2227, -7.0275, 4.93, "κ Aquilae", "Aquila", "B0.5III", 1681.2, 2468.0),
    ArStarDef(286.5623, -4.8826, 3.43, "λ Aquilae", "Aquila", "B9Vn", 123.7, 53.2),
    ArStarDef(293.5223, 7.3789, 4.45, "μ Aquilae", "Aquila", "K3III", 107.6, 15.7),
    ArStarDef(291.6295, 0.3386, 4.64, "ν Aquilae", "Aquila", "F2Ib", 2836.1, 9179.0),
    ArStarDef(303.5692, 15.1976, 4.94, "ρ Aquilae", "Aquila", "A2V", 150.0, 19.5),
    ArStarDef(262.9604, -49.8761, 2.84, "α Arae", "Ara", "B2Vne", 267.3, 427.8),
    ArStarDef(261.325, -55.5299, 2.84, "β Arae", "Ara", "K3Ib-II", 645.9, 2498.0),
    ArStarDef(261.3486, -56.3777, 3.31, "γ Arae", "Ara", "B1Ib", 1113.2, 4813.0),
    ArStarDef(262.7748, -60.6838, 3.6, "δ Arae", "Ara", "B8V", 197.9, 116.4),
    ArStarDef(254.896, -53.1604, 4.06, "ε¹ Arae", "Ara", "K4III", 360.8, 253.3),
    ArStarDef(254.6551, -55.9901, 3.12, "ζ Arae", "Ara", "K5III", 486.1, 1092.0),
    ArStarDef(252.4464, -59.0414, 3.77, "η Arae", "Ara", "K5III", 299.2, 227.6),
    ArStarDef(271.6578, -50.0915, 3.65, "θ Arae", "Ara", "B2Ib", 813.4, 1878.0),
    ArStarDef(265.0991, -49.4156, 4.76, "λ Arae", "Ara", "F3IV", 70.0, 5.0),
    ArStarDef(263.915, -46.5057, 4.56, "σ Arae", "Ara", "A0V", 378.4, 175.7),
    ArStarDef(32.3555, 25.9399, 4.98, "14 Arietis", "Aries", "F2III", 288.6, 69.5),
    ArStarDef(40.863, 27.7071, 4.65, "35 Arietis", "Aries", "B3V", 343.0, 132.9),
    ArStarDef(42.4959, 27.2605, 3.61, "Bharani", "Aries", "B8Vn", 165.6, 80.8),
    ArStarDef(47.9073, 19.7267, 4.35, "Botein", "Aries", "K2IIIvar", 169.7, 42.9),
    ArStarDef(50.0848, 29.0485, 4.47, "HR 999", "Aries", "K2II-III", 542.7, 393.0),
    ArStarDef(41.9772, 29.2471, 4.52, "Lilii Borea", "Aries", "K1III", 171.6, 37.5),
    ArStarDef(28.3825, 19.2939, 3.88, "Mesarthim", "Aries", "A1p Si", 164.1, 61.8),
    ArStarDef(28.66, 20.808, 2.64, "Sheratan", "Aries", "A5V", 58.7, 24.8),
    ArStarDef(44.803, 21.3404, 4.63, "ε Arietis", "Aries", "A2Vs", 332.5, 127.3),
    ArStarDef(48.7254, 21.0444, 4.87, "ζ Arietis", "Aries", "A1V", 262.2, 63.4),
    ArStarDef(29.4822, 23.5961, 4.79, "λ Arietis", "Aries", "F0V", 128.8, 16.5),
    ArStarDef(79.544, 33.3716, 4.54, "16 Aurigae", "Auriga", "K3III", 232.3, 67.5),
    ArStarDef(73.1583, 36.7032, 4.79, "2 Aurigae", "Auriga", "K3III", 601.8, 359.7),
    ArStarDef(107.9138, 39.3205, 4.91, "63 Aurigae", "Auriga", "K4II-III", 485.4, 209.5),
    ArStarDef(76.6693, 51.5977, 4.98, "9 Aurigae", "Auriga", "F0V", 85.7, 6.13),
    ArStarDef(75.4922, 43.8233, 3.03, "Almaaz", "Auriga", "F0Ia", 2131.7, 22845.0),
    ArStarDef(76.6287, 41.2345, 3.18, "Haedus", "Auriga", "B3V", 243.4, 259.2),
    ArStarDef(74.2484, 33.1661, 2.69, "Hassaleh", "Auriga", "K3IIvar", 493.4, 1673.0),
    ArStarDef(89.9303, 37.2126, 2.65, "Mahasim", "Auriga", "A0p Si", 165.6, 195.5),
    ArStarDef(89.8822, 44.9474, 1.9, "Menkalinan", "Auriga", "A2V", 81.1, 93.6),
    ArStarDef(75.6195, 41.0758, 3.69, "Saclateni", "Auriga", "K4II comp", 785.9, 1690.0),
    ArStarDef(89.8817, 54.2847, 3.72, "δ Aurigae", "Auriga", "K0III", 126.0, 42.3),
    ArStarDef(93.8446, 29.4981, 4.32, "κ Aurigae", "Auriga", "G8IIIvar", 177.0, 48.0),
    ArStarDef(79.7849, 40.0991, 4.69, "λ Aurigae", "Auriga", "G0V", 41.2, 1.85),
    ArStarDef(78.3572, 38.4845, 4.82, "μ Aurigae", "Auriga", "A4m", 153.0, 22.6),
    ArStarDef(87.8725, 39.1485, 3.97, "ν Aurigae", "Auriga", "K0III", 230.3, 112.2),
    ArStarDef(88.7116, 55.7069, 4.96, "ξ Aurigae", "Auriga", "A2V", 238.2, 48.2),
    ArStarDef(89.9838, 45.9367, 4.3, "π Aurigae", "Auriga", "M3IIvar", 751.5, 881.5),
    ArStarDef(87.2935, 39.1811, 4.51, "τ Aurigae", "Auriga", "G8III", 206.8, 55.0),
    ArStarDef(87.7601, 37.3056, 4.72, "υ Aurigae", "Auriga", "M1III", 522.7, 289.5),
    ArStarDef(83.182, 32.192, 4.71, "χ Aurigae", "Auriga", "B5Iab", null, null),
    ArStarDef(99.8326, 42.4889, 4.8, "ψ² Aurigae", "Auriga", "K3III", 416.0, 170.3),
    ArStarDef(96.2246, 49.2879, 4.92, "ψ¹ Aurigae", "Auriga", "K5Iabvar", null, null),
    ArStarDef(102.6915, 41.7812, 4.99, "ψ⁷ Aurigae", "Auriga", "K3III", 378.8, 118.6),
    ArStarDef(74.8142, 37.8902, 4.93, "ω Aurigae", "Auriga", "A1V", 170.5, 25.4),
    ArStarDef(212.5997, 25.0917, 4.82, "12 Boötis", "Boötes", "F9IVw", 122.1, 14.4),
    ArStarDef(214.9385, 16.3069, 4.84, "20 Boötis", "Boötes", "K3III", 187.0, 33.2),
    ArStarDef(220.4115, 8.1618, 4.86, "31 Boötis", "Boötes", "G8IIIvar", 537.3, 268.9),
    ArStarDef(220.8557, 26.5279, 4.8, "34 Boötis", "Boötes", "M3III", 704.4, 488.4),
    ArStarDef(225.9476, 47.6541, 4.83, "44 Boötis", "Boötes", "G2V + G2V", 40.8, 1.59),
    ArStarDef(226.8252, 24.8692, 4.93, "45 Boötis", "Boötes", "F5V", 63.8, 3.55),
    ArStarDef(207.4285, 21.2641, 4.92, "6 Boötis", "Boötes", "K4III", 401.2, 141.9),
    ArStarDef(231.1227, 37.3772, 4.31, "Alkalurops", "Boötes", "F0V", 113.1, 19.8),
    ArStarDef(214.4993, 35.5095, 4.8, "HR 5361", "Boötes", "K1III", 233.5, 53.7),
    ArStarDef(215.8446, 8.4466, 4.86, "HR 5385", "Boötes", "A0V", 215.0, 43.1),
    ArStarDef(220.1815, 16.4183, 4.49, "HR 5475", "Boötes", "B9p MnHg", 305.7, 122.3),
    ArStarDef(232.9458, 40.8993, 4.98, "HR 5774", "Boötes", "A5V", 388.3, 125.8),
    ArStarDef(221.2468, 27.0742, 2.35, "Izar", "Boötes", "A0", 202.6, 385.8),
    ArStarDef(208.6712, 18.3977, 2.68, "Muphrid", "Boötes", "G0IV", 37.2, 9.59),
    ArStarDef(225.4865, 40.3906, 3.49, "Nekkar", "Boötes", "G8III", 225.2, 166.9),
    ArStarDef(218.0195, 38.3083, 3.04, "Seginus", "Boötes", "A7IIIvar", 86.8, 37.5),
    ArStarDef(214.0961, 46.0883, 4.18, "Xuange", "Boötes", "A0sh", 99.0, 17.1),
    ArStarDef(228.8756, 33.3148, 3.46, "δ Boötis", "Boötes", "G8III", 121.8, 50.2),
    ArStarDef(220.2873, 13.7283, 3.78, "ζ Boötis", "Boötes", "A3IVn", 175.7, 77.8),
    ArStarDef(216.2995, 51.8507, 4.04, "θ Boötis", "Boötes", "F7V", 47.4, 4.45),
    ArStarDef(214.0416, 51.3672, 4.75, "ι Boötis", "Boötes", "A9V", 94.8, 9.26),
    ArStarDef(213.3708, 51.79, 4.53, "κ² Boötis", "Boötes", "A8IV", 163.4, 33.7),
    ArStarDef(222.8474, 19.1005, 4.54, "ξ Boötis", "Boötes", "G8V + K4V", 21.9, 0.6),
    ArStarDef(221.3103, 16.9643, 4.6, "ο Boötis", "Boötes", "K0III", 243.0, 69.9),
    ArStarDef(217.9575, 30.3714, 3.57, "ρ Boötis", "Boötes", "K3III", 160.1, 78.3),
    ArStarDef(218.67, 29.7451, 4.47, "σ Boötis", "Boötes", "F3Vwvar", 51.6, 3.56),
    ArStarDef(206.8157, 17.4569, 4.5, "τ Boötis", "Boötes", "F7V", 50.9, 3.37),
    ArStarDef(207.3693, 15.7979, 4.05, "υ Boötis", "Boötes", "K5IIIvar", 263.5, 136.3),
    ArStarDef(226.1115, 26.9476, 4.52, "ψ Boötis", "Boötes", "K2III", 246.0, 77.1),
    ArStarDef(225.5271, 25.0081, 4.8, "ω Boötis", "Boötes", "K4III", 371.5, 135.9),
    ArStarDef(70.1406, -41.8638, 4.44, "α Caeli", "Caelum", "F2V", 65.8, 5.93),
    ArStarDef(76.1016, -35.483, 4.55, "γ¹ Caeli", "Caelum", "K2III", 181.3, 40.7),
    ArStarDef(74.3217, 53.7521, 4.43, "7 Camelopardalis", "Camelopardalis", "A1V", 371.9, 191.4),
    ArStarDef(52.2672, 59.9403, 4.21, "HR 1035", "Camelopardalis", "B9Ia", 1941.4, 6386.0),
    ArStarDef(52.4781, 58.8787, 4.55, "HR 1040", "Camelopardalis", "A0Ia SB:", 2508.9, 7798.0),
    ArStarDef(56.5097, 63.345, 4.78, "HR 1129", "Camelopardalis", "A3V", 991.4, 985.4),
    ArStarDef(57.3804, 65.526, 4.39, "HR 1155", "Camelopardalis", "M1III", 795.5, 908.7),
    ArStarDef(59.356, 63.0723, 4.95, "HR 1204", "Camelopardalis", "B9.5V", 360.8, 111.6),
    ArStarDef(59.2845, 61.1089, 4.99, "HR 1205", "Camelopardalis", "K3I-II", 1462.6, 1767.0),
    ArStarDef(61.1132, 59.1555, 5.0, "HR 1242", "Camelopardalis", "F0II", 2038.5, 3401.0),
    ArStarDef(94.7116, 69.3198, 4.76, "HR 2209", "Camelopardalis", "A0Vn", 175.0, 31.3),
    ArStarDef(105.0162, 76.9774, 4.55, "HR 2527", "Camelopardalis", "K4III", 183.7, 41.8),
    ArStarDef(112.7687, 82.4115, 4.92, "HR 2742", "Camelopardalis", "M4IIIa", 499.5, 219.8),
    ArStarDef(49.9969, 65.6523, 4.74, "HR 985", "Camelopardalis", "B2.5Vne", 762.0, 604.2),
    ArStarDef(73.5125, 66.3427, 4.26, "α Camelopardalis", "Camelopardalis", "O9.5Ia SB:", null, null),
    ArStarDef(75.8545, 60.4422, 4.03, "β Camelopardalis", "Camelopardalis", "G0Ib", 872.1, 1522.0),
    ArStarDef(57.5895, 71.3323, 4.59, "γ Camelopardalis", "Camelopardalis", "A2IVn", 358.8, 153.7),
    ArStarDef(134.6218, 11.8577, 4.26, "Acubens", "Cancer", "A5m", 188.3, 57.4),
    ArStarDef(131.1712, 18.1543, 3.94, "Asellus Australis", "Cancer", "K0III", 130.6, 37.1),
    ArStarDef(130.8215, 21.4685, 4.66, "Asellus Borealis", "Cancer", "A1IV", 181.2, 36.8),
    ArStarDef(124.1288, 9.1855, 3.53, "Tarf", "Cancer", "K4III", 303.4, 291.9),
    ArStarDef(123.053, 17.6478, 4.67, "Tegmine", "Cancer", "G0V", 81.8, 7.43),
    ArStarDef(131.6743, 28.7599, 4.03, "ι Cancri", "Cancer", "G8Iab:", 331.1, 219.4),
    ArStarDef(199.3857, 40.5726, 4.72, "20 Canum Venaticorum", "Canes Venatici", "F3III", 264.3, 74.0),
    ArStarDef(203.6137, 49.016, 4.68, "24 Canum Venaticorum", "Canes Venatici", "A5V", 180.3, 35.7),
    ArStarDef(204.3652, 36.2949, 4.82, "25 Canum Venaticorum", "Canes Venatici", "A7III", 198.6, 38.1),
    ArStarDef(186.0062, 51.5623, 4.76, "5 Canum Venaticorum", "Canes Venatici", "G7III", 386.4, 152.5),
    ArStarDef(188.4362, 41.3575, 4.24, "Chara", "Canes Venatici", "G0V", 27.5, 1.25),
    ArStarDef(194.0071, 38.3184, 2.89, "Cor Caroli", "Canes Venatici", "A0spe", 114.8, 75.4),
    ArStarDef(198.429, 40.1529, 4.94, "HR 4997", "Canes Venatici", "K0III", 459.4, 182.6),
    ArStarDef(203.6991, 37.1824, 4.91, "HR 5110", "Canes Venatici", "F2IV SB", 148.9, 19.7),
    ArStarDef(207.9478, 34.4442, 4.76, "HR 5219", "Canes Venatici", "K5III", 600.7, 368.5),
    ArStarDef(103.3871, -20.2243, 4.82, "15 Canis Majoris", "Canis Major", "B1Ib", 1217.0, 1431.0),
    ArStarDef(108.5634, -26.3525, 4.42, "27 Canis Majoris", "Canis Major", "B3III", 1734.9, 4203.0),
    ArStarDef(109.6682, -24.5587, 4.88, "29 Canis Majoris", "Canis Major", "O7f", 1907.3, 3327.0),
    ArStarDef(93.937, -13.7184, 5.0, "HR 2244", "Canis Major", "B9V", 407.7, 136.1),
    ArStarDef(97.964, -23.4184, 4.34, "HR 2387", "Canis Major", "B1III", 1382.0, 2871.0),
    ArStarDef(98.7641, -22.9648, 4.54, "HR 2414", "Canis Major", "A0III", 441.3, 243.7),
    ArStarDef(99.171, -19.2559, 3.95, "HR 2429", "Canis Major", "K1III+", 64.4, 8.94),
    ArStarDef(99.4726, -18.2375, 4.42, "HR 2443", "Canis Major", "K0II/III", 421.4, 248.0),
    ArStarDef(99.8197, -14.1458, 4.82, "HR 2450", "Canis Major", "K2III", 988.4, 943.6),
    ArStarDef(109.1535, -23.3156, 4.83, "HR 2764", "Canis Major", "K4III", 1418.1, 1925.0),
    ArStarDef(109.1458, -27.8812, 4.66, "HR 2766", "Canis Major", "M2III", 405.2, 183.8),
    ArStarDef(110.5564, -19.0166, 4.94, "HR 2812", "Canis Major", "B5II/III", 481.1, 200.3),
    ArStarDef(105.9396, -15.6333, 4.11, "Muliphein", "Canis Major", "B8II", 441.9, 363.1),
    ArStarDef(105.4298, -27.9348, 3.49, "Nganurganity", "Canis Major", "K4III", 1120.8, 4134.0),
    ArStarDef(103.5475, -12.0386, 4.08, "θ Canis Majoris", "Canis Major", "K4III", 260.7, 129.9),
    ArStarDef(104.0343, -17.0542, 4.36, "ι Canis Majoris", "Canis Major", "B3Ib/II", 2508.9, 9290.0),
    ArStarDef(102.4602, -32.5085, 3.5, "κ Canis Majoris", "Canis Major", "B1.5IVne", 658.9, 1415.0),
    ArStarDef(97.0425, -32.5801, 4.47, "λ Canis Majoris", "Canis Major", "B4V", 423.6, 239.4),
    ArStarDef(104.0277, -14.0434, 5.0, "μ Canis Majoris", "Canis Major", "B9.5V", 1244.9, 1268.0),
    ArStarDef(105.7561, -23.8333, 3.02, "ο² Canis Majoris", "Canis Major", "B3Ia", 2764.0, 38761.0),
    ArStarDef(103.5331, -24.1842, 3.89, "ο¹ Canis Majoris", "Canis Major", "K3Iab", null, null),
    ArStarDef(103.906, -20.1365, 4.66, "π Canis Majoris", "Canis Major", "F2IV/V", 96.5, 10.4),
    ArStarDef(109.677, -24.9544, 4.37, "τ Canis Majoris", "Canis Major", "O9Ib", 2992.3, 13098.0),
    ArStarDef(108.7027, -26.7727, 4.01, "ω Canis Majoris", "Canis Major", "B2IV/Ve", 911.1, 1692.0),
    ArStarDef(112.4491, 12.0066, 4.55, "6 Canis Minoris", "Canis Minor", "K2III", 572.2, 405.9),
    ArStarDef(111.7877, 8.2893, 2.89, "Gomeisa", "Canis Minor", "B8Vvar", 161.7, 149.4),
    ArStarDef(120.5664, 2.3346, 4.39, "HR 3145", "Canis Minor", "K2III", 254.0, 92.6),
    ArStarDef(112.0408, 8.9255, 4.33, "γ Canis Minoris", "Canis Minor", "K3III SB", 318.2, 153.6),
    ArStarDef(111.4121, 9.2761, 4.99, "ε Canis Minoris", "Canis Minor", "G8III", 1042.0, 897.0),
    ArStarDef(316.782, -25.0059, 4.49, "24 Capricorni", "Capricornus", "K5/M0III", 456.2, 272.4),
    ArStarDef(322.1808, -21.8072, 4.5, "36 Capricorni", "Capricornus", "K0III", 171.1, 38.0),
    ArStarDef(304.5136, -12.5449, 3.58, "Algedi", "Capricornus", "G6/G8III", 105.8, 33.9),
    ArStarDef(305.1659, -12.7591, 4.77, "Alshat", "Capricornus", "B9IV", 253.2, 64.9),
    ArStarDef(305.2528, -14.7814, 3.05, "Dabih", "Capricornus", "A5:n", 326.8, 526.7),
    ArStarDef(326.7602, -16.1273, 2.85, "Deneb Algedi", "Capricornus", "A5mF2 (IV)", 38.7, 8.89),
    ArStarDef(325.0227, -16.6623, 3.69, "Nashira", "Capricornus", "A7III:mp", 157.0, 67.5),
    ArStarDef(304.4119, -12.5082, 4.3, "α¹ Capricorni", "Capricornus", "G3Ib", 569.2, 505.4),
    ArStarDef(324.2701, -19.466, 4.51, "ε Capricorni", "Capricornus", "B3V:p", 1055.5, 1432.0),
    ArStarDef(321.6668, -22.4113, 3.77, "ζ Capricorni", "Capricornus", "G4Ibp", 385.5, 377.7),
    ArStarDef(316.1013, -19.855, 4.82, "η Capricorni", "Capricornus", "A5V", 161.5, 25.2),
    ArStarDef(316.4868, -17.2329, 4.08, "θ Capricorni", "Capricornus", "A1V", 162.2, 50.3),
    ArStarDef(320.5616, -16.8345, 4.28, "ι Capricorni", "Capricornus", "G8III", 196.7, 61.5),
    ArStarDef(325.6646, -18.8663, 4.72, "κ Capricorni", "Capricornus", "G8III", 294.1, 91.6),
    ArStarDef(307.2151, -17.8137, 4.77, "ρ Capricorni", "Capricornus", "F3V", 98.7, 9.86),
    ArStarDef(311.5239, -25.2709, 4.13, "ψ Capricorni", "Capricornus", "F5V", 47.9, 4.18),
    ArStarDef(312.9554, -26.9191, 4.12, "ω Capricorni", "Capricornus", "K4III", 842.8, 1307.0),
    ArStarDef(139.2726, -59.2752, 2.21, "Aspidiske", "Carina", "A8Ib", 765.6, 6269.0),
    ArStarDef(125.6285, -59.5095, 1.86, "Avior", "Carina", "K3III+B2V", 605.1, 5405.0),
    ArStarDef(98.7441, -52.9756, 4.35, "HR 2435", "Carina", "B9III", 1364.7, 2775.0),
    ArStarDef(102.4638, -53.6224, 4.41, "HR 2554", "Carina", "G6II", 544.5, 418.0),
    ArStarDef(113.9155, -52.5338, 4.93, "HR 2934", "Carina", "K3III", 392.5, 134.5),
    ArStarDef(120.0832, -63.5675, 4.81, "HR 3159", "Carina", "B3V", 499.5, 243.2),
    ArStarDef(122.2532, -61.3024, 4.74, "HR 3220", "Carina", "F5V", 65.2, 4.42),
    ArStarDef(128.832, -58.0092, 4.84, "HR 3414", "Carina", "K0III", 222.0, 46.8),
    ArStarDef(130.1543, -59.761, 4.31, "HR 3457", "Carina", "B1.5III", 1443.2, 3218.0),
    ArStarDef(131.6773, -56.7698, 4.5, "HR 3498", "Carina", "B3Vne", 605.1, 475.1),
    ArStarDef(133.7619, -60.6446, 3.84, "HR 3571", "Carina", "B8III", 319.8, 243.7),
    ArStarDef(134.2434, -59.2293, 4.93, "HR 3582", "Carina", "B2IV-V", 673.9, 396.6),
    ArStarDef(136.4099, -70.5385, 4.66, "HR 3642", "Carina", "B2IVe", 967.8, 1049.0),
    ArStarDef(136.2868, -72.6027, 4.47, "HR 3643", "Carina", "F6II-III", 400.7, 214.2),
    ArStarDef(137.7421, -58.9669, 3.43, "HR 3659", "Carina", "B2IV", 446.8, 693.7),
    ArStarDef(137.8198, -62.317, 3.96, "HR 3663", "Carina", "B3IV", 542.7, 628.6),
    ArStarDef(139.0504, -57.5415, 4.34, "HR 3696", "Carina", "M1III", 488.3, 358.4),
    ArStarDef(140.2368, -62.4046, 4.79, "HR 3728", "Carina", "G6III", 233.6, 54.3),
    ArStarDef(143.6111, -59.2298, 4.08, "HR 3825", "Carina", "B5II", 1325.8, 3357.0),
    ArStarDef(144.8376, -61.3281, 4.51, "HR 3856", "Carina", "B9V", 225.7, 65.5),
    ArStarDef(146.3118, -62.5079, 3.69, "HR 3884", "Carina", "G5Iab/Ib", 1560.6, 6662.0),
    ArStarDef(154.2708, -61.3323, 3.39, "HR 4050", "Carina", "K3II", 657.6, 1560.0),
    ArStarDef(155.7424, -66.9015, 4.97, "HR 4089", "Carina", "B8V", 401.7, 135.8),
    ArStarDef(156.0989, -74.0316, 3.99, "HR 4102", "Carina", "F2IV", 52.9, 5.81),
    ArStarDef(156.852, -57.6388, 4.65, "HR 4110", "Carina", "A6Ia", null, null),
    ArStarDef(156.9697, -58.7394, 3.81, "HR 4114", "Carina", "F2II", 1342.2, 4414.0),
    ArStarDef(157.5837, -71.9928, 4.72, "HR 4138", "Carina", "A2III", 260.5, 71.9),
    ArStarDef(158.0061, -61.6853, 3.3, "HR 4140", "Carina", "B4Vne", 483.2, 914.5),
    ArStarDef(157.7586, -73.2215, 4.94, "HR 4142", "Carina", "K4/K5III", 1032.1, 922.1),
    ArStarDef(158.8971, -57.5576, 4.45, "HR 4159", "Carina", "K3/K4II", 1177.5, 1885.0),
    ArStarDef(159.6875, -59.183, 4.69, "HR 4177", "Carina", "K4/K5III:", 2346.4, 5998.0),
    ArStarDef(160.5589, -64.4664, 4.76, "HR 4196", "Carina", "B3V", 453.6, 210.1),
    ArStarDef(160.8846, -60.5666, 4.58, "HR 4200", "Carina", "K3Ib", 1140.4, 1567.0),
    ArStarDef(161.0289, -63.9611, 4.8, "HR 4205", "Carina", "B5Vn", 491.9, 238.1),
    ArStarDef(161.7135, -64.3835, 4.87, "HR 4222", "Carina", "B3IV", 480.3, 213.0),
    ArStarDef(163.3734, -58.8532, 3.78, "HR 4257", "Carina", "K0III-IV", 95.0, 22.7),
    ArStarDef(166.6352, -62.4241, 4.62, "HR 4325", "Carina", "G8III", 398.2, 184.3),
    ArStarDef(167.1475, -58.975, 3.93, "HR 4337", "Carina", "G0Ia0", null, null),
    ArStarDef(168.1501, -60.3176, 4.59, "HR 4352", "Carina", "A6Ia", null, null),
    ArStarDef(138.3006, -69.7172, 1.67, "Miaplacidus", "Carina", "A2IV", 113.2, 225.3),
    ArStarDef(160.7392, -64.3945, 2.74, "θ Carinae", "Carina", "B0Vp", 455.5, 1361.0),
    ArStarDef(146.7755, -65.072, 2.92, "υ Carinae", "Carina", "A9", 1436.8, 11482.0),
    ArStarDef(119.1947, -52.9824, 3.46, "χ Carinae", "Carina", "B3IVp", 454.9, 699.5),
    ArStarDef(153.4344, -70.0379, 3.29, "ω Carinae", "Carina", "B8III", 341.9, 462.2),
    ArStarDef(346.6534, 59.4198, 4.84, "1 Cassiopeiae", "Cassiopeia", "B0.5IV", 1128.6, 1209.0),
    ArStarDef(351.2094, 62.2828, 4.96, "4 Cassiopeiae", "Cassiopeia", "M1III", 785.9, 524.8),
    ArStarDef(30.4897, 70.907, 4.49, "48 Cassiopeiae", "Cassiopeia", "A3IV", 115.0, 17.3),
    ArStarDef(30.859, 72.4213, 3.95, "50 Cassiopeiae", "Cassiopeia", "A2V", 157.1, 53.2),
    ArStarDef(12.2739, 57.8152, 3.46, "Achird", "Cassiopeia", "G0V SB", 19.4, 1.28),
    ArStarDef(14.1665, 59.1811, 4.62, "Castula", "Cassiopeia", "G8III-IV", 199.9, 46.4),
    ArStarDef(9.2428, 53.8969, 3.69, "Fulu", "Cassiopeia", "B2IV", 593.0, 962.1),
    ArStarDef(13.2677, 61.124, 4.8, "HR 244", "Cassiopeia", "F8V", 61.1, 3.68),
    ArStarDef(352.508, 58.5489, 4.89, "HR 8926", "Cassiopeia", "B3IV", 621.2, 349.6),
    ArStarDef(47.9844, 74.3937, 4.85, "HR 932", "Cassiopeia", "A2Vnn", 165.4, 25.7),
    ArStarDef(17.7753, 55.1499, 4.34, "θ Cassiopeiae", "Cassiopeia", "A7Vvar", 133.6, 26.8),
    ArStarDef(37.2666, 67.4025, 4.46, "ι Cassiopeiae", "Cassiopeia", "A5p Sr", 132.9, 23.8),
    ArStarDef(8.25, 62.9318, 4.17, "κ Cassiopeiae", "Cassiopeia", "B1Ia", null, null),
    ArStarDef(7.9431, 54.5223, 4.74, "λ Cassiopeiae", "Cassiopeia", "B8Vn", 377.5, 148.2),
    ArStarDef(12.2084, 50.9682, 4.9, "ν Cassiopeiae", "Cassiopeia", "B9III", 411.8, 152.2),
    ArStarDef(10.5162, 50.5125, 4.8, "ξ Cassiopeiae", "Cassiopeia", "B2.5V", 1430.5, 2014.0),
    ArStarDef(11.1813, 48.2844, 4.48, "ο Cassiopeiae", "Cassiopeia", "B5III", 702.9, 652.8),
    ArStarDef(10.867, 47.0245, 4.95, "π Cassiopeiae", "Cassiopeia", "A5V", 175.1, 26.3),
    ArStarDef(358.596, 57.4994, 4.51, "ρ Cassiopeiae", "Cassiopeia", "F8Iavar", null, null),
    ArStarDef(359.7522, 55.7549, 4.88, "σ Cassiopeiae", "Cassiopeia", "B1V", null, null),
    ArStarDef(356.7643, 58.652, 4.88, "τ Cassiopeiae", "Cassiopeia", "K1III", 173.9, 27.7),
    ArStarDef(13.7507, 58.9727, 4.83, "υ¹ Cassiopeiae", "Cassiopeia", "K2III", 328.5, 103.3),
    ArStarDef(20.0205, 58.2316, 4.95, "φ Cassiopeiae", "Cassiopeia", "F0Ia", null, null),
    ArStarDef(23.4829, 59.232, 4.68, "χ Cassiopeiae", "Cassiopeia", "K0III", 208.1, 47.6),
    ArStarDef(21.4831, 68.13, 4.72, "ψ Cassiopeiae", "Cassiopeia", "K0III", 195.1, 40.3),
    ArStarDef(29.0001, 68.6852, 4.97, "ω Cassiopeiae", "Cassiopeia", "B8III", 701.4, 414.2),
    ArStarDef(206.4221, -33.0437, 4.23, "1 Centauri", "Centaurus", "F3V", 63.3, 6.66),
    ArStarDef(207.3614, -34.4508, 4.19, "2 Centauri", "Centaurus", "M5III", 183.0, 57.8),
    ArStarDef(207.9567, -32.9941, 4.32, "3 Centauri", "Centaurus", "B5", 343.7, 181.0),
    ArStarDef(208.3023, -31.9276, 4.75, "4 Centauri", "Centaurus", "B4IV", 637.0, 418.4),
    ArStarDef(170.8029, -36.1648, 5.0, "HR 4396", "Centaurus", "K4III", 1055.5, 912.0),
    ArStarDef(173.6903, -54.2641, 4.62, "HR 4460", "Centaurus", "B9V", 426.3, 211.3),
    ArStarDef(175.2235, -62.0901, 4.93, "HR 4499", "Centaurus", "G3Ib", 888.7, 689.9),
    ArStarDef(175.88, -62.4894, 5.0, "HR 4511", "Centaurus", "F9Ia", null, null),
    ArStarDef(176.6285, -61.1784, 4.11, "HR 4522", "Centaurus", "G0II", 389.7, 282.1),
    ArStarDef(176.6306, -40.5004, 4.89, "HR 4523", "Centaurus", "G3/G5V", 30.1, 0.82),
    ArStarDef(177.4212, -63.7885, 4.3, "HR 4537", "Centaurus", "B3V", 595.2, 552.6),
    ArStarDef(177.7863, -45.1735, 4.47, "HR 4546", "Centaurus", "K4III", 433.1, 250.3),
    ArStarDef(182.0218, -50.6613, 4.46, "HR 4618", "Centaurus", "B2IIIne", 438.4, 258.7),
    ArStarDef(186.6324, -51.4506, 4.82, "HR 4732", "Centaurus", "B3Vn", 448.0, 193.9),
    ArStarDef(189.9689, -39.9873, 4.63, "HR 4817", "Centaurus", "B8II/III", 364.8, 153.2),
    ArStarDef(190.6479, -48.8131, 4.66, "HR 4831", "Centaurus", "K0III", 190.6, 40.7),
    ArStarDef(192.6715, -33.9993, 4.9, "HR 4874", "Centaurus", "B9V", 400.2, 143.7),
    ArStarDef(193.2789, -48.9433, 4.33, "HR 4888", "Centaurus", "K3/K4III", 294.4, 131.5),
    ArStarDef(193.3591, -40.1789, 4.25, "HR 4889", "Centaurus", "A4IV", 148.6, 36.1),
    ArStarDef(195.8888, -49.5273, 4.83, "HR 4933", "Centaurus", "A0V", 220.5, 46.6),
    ArStarDef(196.5696, -48.4633, 4.71, "HR 4940", "Centaurus", "B5V", 390.1, 162.8),
    ArStarDef(196.7277, -49.9062, 4.27, "HR 4942", "Centaurus", "B1.5V", 467.3, 350.3),
    ArStarDef(198.0734, -59.9206, 4.58, "HR 4975", "Centaurus", "B8V", 378.8, 173.0),
    ArStarDef(198.0135, -37.803, 4.85, "HR 4979", "Centaurus", "G3V", 67.4, 4.27),
    ArStarDef(198.5637, -59.1032, 4.9, "HR 4989", "Centaurus", "F7IV", 59.4, 3.16),
    ArStarDef(200.6582, -60.9884, 4.52, "HR 5035", "Centaurus", "B3V", 354.5, 160.1),
    ArStarDef(201.0019, -64.5357, 4.52, "HR 5041", "Centaurus", "G5III-IV", 260.3, 86.3),
    ArStarDef(202.7611, -39.4073, 3.9, "HR 5089", "Centaurus", "G8II/III", 906.0, 1850.0),
    ArStarDef(205.4366, -54.5594, 4.99, "HR 5141", "Centaurus", "B8Vn+", 271.3, 60.8),
    ArStarDef(206.6641, -51.4328, 4.64, "HR 5172", "Centaurus", "G8/K0III", 262.6, 78.6),
    ArStarDef(209.4121, -63.6867, 4.71, "HR 5241", "Centaurus", "K4III", 209.6, 47.0),
    ArStarDef(212.4786, -53.4389, 4.74, "HR 5297", "Centaurus", "G8III", 182.4, 34.6),
    ArStarDef(215.0814, -56.3865, 4.3, "HR 5358", "Centaurus", "B6Ib", 1226.2, 2346.0),
    ArStarDef(215.6546, -58.4591, 4.76, "HR 5371", "Centaurus", "G8/K1 + F/G", 383.3, 150.0),
    ArStarDef(215.7593, -39.5118, 4.41, "HR 5378", "Centaurus", "B2V", 457.4, 295.1),
    ArStarDef(220.49, -37.7935, 4.01, "HR 5471", "Centaurus", "B2.5V", 339.0, 234.2),
    ArStarDef(220.9144, -35.1737, 4.06, "HR 5485", "Centaurus", "K3III", 209.5, 85.4),
    ArStarDef(221.2467, -35.1918, 4.92, "HR 5489", "Centaurus", "A0V", 214.3, 40.5),
    ArStarDef(182.0897, -50.7224, 2.58, "δ Centauri", "Centaurus", "B2IVne", 415.0, 1310.0),
    ArStarDef(204.9719, -53.4664, 2.29, "ε Centauri", "Centaurus", "B1III", 427.5, 1815.0),
    ArStarDef(208.885, -47.2884, 2.55, "ζ Centauri", "Centaurus", "B2.5IV", 381.9, 1141.0),
    ArStarDef(218.8768, -42.1578, 2.33, "η Centauri", "Centaurus", "B1Vn + A", 305.7, 894.5),
    ArStarDef(200.1494, -36.7123, 2.75, "ι Centauri", "Centaurus", "A2V", 58.8, 22.5),
    ArStarDef(224.7904, -42.1042, 3.13, "κ Centauri", "Centaurus", "B2IV", 383.3, 673.0),
    ArStarDef(173.9454, -63.0198, 3.11, "λ Centauri", "Centaurus", "B9II:", 419.8, 822.6),
    ArStarDef(207.4041, -42.4737, 3.47, "μ Centauri", "Centaurus", "B2IV-Ve", 505.7, 856.6),
    ArStarDef(207.3762, -41.6877, 3.41, "ν Centauri", "Centaurus", "B2IV", 436.6, 674.8),
    ArStarDef(170.2518, -54.491, 3.9, "π Centauri", "Centaurus", "B5Vn", 357.6, 288.4),
    ArStarDef(182.913, -52.3685, 3.97, "ρ Centauri", "Centaurus", "B3V", 378.8, 303.4),
    ArStarDef(187.01, -50.2306, 3.91, "σ Centauri", "Centaurus", "B3V", 411.8, 378.8),
    ArStarDef(189.4259, -48.5413, 3.85, "τ Centauri", "Centaurus", "A2V", 131.2, 40.7),
    ArStarDef(210.4312, -45.6034, 4.34, "υ² Centauri", "Centaurus", "F6II", 1269.1, 2421.0),
    ArStarDef(209.6698, -44.8036, 3.87, "υ¹ Centauri", "Centaurus", "B2IV-V", 427.5, 423.4),
    ArStarDef(209.5678, -42.1008, 3.83, "φ Centauri", "Centaurus", "B2IV", 525.2, 663.7),
    ArStarDef(211.5115, -41.1796, 4.36, "χ Centauri", "Centaurus", "B2V", 510.4, 384.4),
    ArStarDef(215.1393, -37.8853, 4.05, "ψ Centauri", "Centaurus", "A0IV", 258.9, 131.6),
    ArStarDef(325.4798, 71.3114, 4.55, "11 Cephei", "Cepheus", "K0III", 182.4, 41.2),
    ArStarDef(332.4516, 72.3412, 4.79, "24 Cephei", "Cepheus", "G8III", 394.4, 154.5),
    ArStarDef(324.4801, 62.0819, 4.76, "9 Cephei", "Cepheus", "B2Ib", null, null),
    ArStarDef(319.6445, 62.5856, 2.45, "Alderamin", "Cepheus", "A7IV-V", 49.0, 20.6),
    ArStarDef(322.1649, 70.5607, 3.23, "Alfirk", "Cepheus", "B2IIIv SB", 685.2, 1962.0),
    ArStarDef(354.8373, 77.6323, 3.21, "Errai", "Cepheus", "K1IV", 46.0, 9.0),
    ArStarDef(17.1842, 86.2571, 4.24, "HR 285", "Cepheus", "K2II-III", 280.2, 129.4),
    ArStarDef(311.3382, 57.5797, 4.52, "HR 7955", "Cepheus", "F8IV-V", 89.0, 10.1),
    ArStarDef(341.8707, 83.1538, 4.77, "HR 8702", "Cepheus", "K3III", 313.3, 99.4),
    ArStarDef(343.6018, 84.3462, 4.7, "HR 8748", "Cepheus", "K4III", 355.7, 136.5),
    ArStarDef(330.947, 64.628, 4.26, "Kurhah", "Cepheus", "Am", 96.5, 15.1),
    ArStarDef(337.2927, 58.4152, 4.07, "δ Cephei", "Cepheus", "G2Ibvar", 865.1, 1443.0),
    ArStarDef(333.7582, 57.0436, 4.18, "ε Cephei", "Cepheus", "F0IV", 85.4, 12.7),
    ArStarDef(332.7136, 58.2013, 3.39, "ζ Cephei", "Cepheus", "K1Ibv SB", 836.3, 2523.0),
    ArStarDef(311.3222, 61.8388, 3.41, "η Cephei", "Cepheus", "K0IV", 46.5, 7.66),
    ArStarDef(307.3952, 62.9941, 4.21, "θ Cephei", "Cepheus", "A7III", 136.5, 31.6),
    ArStarDef(342.4203, 66.2004, 3.5, "ι Cephei", "Cepheus", "K0III", 115.3, 43.3),
    ArStarDef(302.2222, 77.7114, 4.38, "κ Cephei", "Cepheus", "B9III", 314.8, 143.6),
    ArStarDef(325.8769, 58.78, 4.23, "μ Cephei", "Cepheus", "M2Ia", null, null),
    ArStarDef(326.3622, 61.1208, 4.25, "ν Cephei", "Cepheus", "A2Iavar", null, null),
    ArStarDef(349.656, 68.1114, 4.75, "ο Cephei", "Cepheus", "K0III", 203.1, 42.5),
    ArStarDef(346.9743, 75.3875, 4.41, "π Cephei", "Cepheus", "G2III", 246.7, 85.8),
    ArStarDef(0.935, -17.336, 4.55, "2 Ceti", "Cetus", "B9IVn", 272.3, 91.9),
    ArStarDef(13.2521, -1.1443, 4.78, "20 Ceti", "Cetus", "M0III", 586.6, 345.1),
    ArStarDef(1.1255, -10.5095, 4.99, "3 Ceti", "Cetus", "K3Ibvar", 2090.7, 3611.0),
    ArStarDef(21.4051, -14.5988, 4.9, "46 Ceti", "Cetus", "K2III", 287.6, 74.3),
    ArStarDef(29.1675, -22.5268, 4.92, "56 Ceti", "Cetus", "K3III", 353.0, 109.8),
    ArStarDef(2.8161, -15.468, 4.89, "6 Ceti", "Cetus", "F5V", 61.1, 3.39),
    ArStarDef(3.6601, -18.9329, 4.44, "7 Ceti", "Cetus", "M1III", 447.4, 274.4),
    ArStarDef(27.8651, -10.335, 3.74, "Baten Kaitos", "Cetus", "K2III", 235.0, 144.3),
    ArStarDef(10.8973, -17.9866, 2.04, "Diphda", "Cetus", "K0III", 96.3, 116.1),
    ArStarDef(25.6813, -3.6902, 4.98, "HR 500", "Cetus", "K3II-III", 1190.4, 1181.0),
    ArStarDef(33.25, 8.8467, 4.36, "HR 649", "Cetus", "G8II:", 383.3, 216.8),
    ArStarDef(37.0398, 8.4601, 4.3, "HR 718", "Cetus", "B9III", 193.1, 58.2),
    ArStarDef(40.8252, 3.2358, 3.47, "Kaffaljidhma", "Cetus", "A3V", 79.6, 21.2),
    ArStarDef(45.5699, 4.0897, 2.54, "Menkar", "Cetus", "M2III", 249.2, 489.8),
    ArStarDef(39.8707, 0.3285, 4.08, "δ Ceti", "Cetus", "B2IV", 649.7, 806.1),
    ArStarDef(39.891, -11.8722, 4.83, "ε Ceti", "Cetus", "F5V", 70.1, 4.7),
    ArStarDef(17.1475, -10.1823, 3.46, "η Ceti", "Cetus", "K2III", 123.9, 52.0),
    ArStarDef(21.0058, -8.1833, 3.6, "θ Ceti", "Cetus", "K0III", 113.8, 38.5),
    ArStarDef(4.857, -8.8239, 3.56, "ι Ceti", "Cetus", "K2III", 274.5, 232.5),
    ArStarDef(49.8404, 3.3702, 4.84, "κ¹ Ceti", "Cetus", "G5Vvar", 29.8, 0.84),
    ArStarDef(44.9288, 8.9074, 4.71, "λ Ceti", "Cetus", "B6III", 576.2, 355.1),
    ArStarDef(41.2356, 10.1141, 4.27, "μ Ceti", "Cetus", "F1III-IV", 84.1, 11.3),
    ArStarDef(38.9686, 5.5932, 4.87, "ν Ceti", "Cetus", "G8III", 340.1, 106.8),
    ArStarDef(41.0306, -13.8587, 4.24, "π Ceti", "Cetus", "B7IV", 393.0, 254.7),
    ArStarDef(36.4875, -12.2905, 4.88, "ρ Ceti", "Cetus", "A0V", 456.2, 190.2),
    ArStarDef(38.0218, -15.2447, 4.74, "σ Ceti", "Cetus", "F5V", 87.1, 7.88),
    ArStarDef(26.0172, -15.9375, 3.49, "τ Ceti", "Cetus", "G8V", 11.9, 0.47),
    ArStarDef(30.0013, -21.0778, 3.99, "υ Ceti", "Cetus", "K5/M0III", 292.8, 178.0),
    ArStarDef(11.0475, -10.6096, 4.77, "φ¹ Ceti", "Cetus", "K0IIIvar", 233.6, 55.3),
    ArStarDef(27.3963, -10.6864, 4.66, "χ Ceti", "Cetus", "F3III", 75.6, 6.4),
    ArStarDef(124.6305, -76.9197, 4.05, "α Chamaeleontis", "Chamaeleon", "F5III", 63.8, 7.99),
    ArStarDef(184.5872, -79.3122, 4.24, "β Chamaeleontis", "Chamaeleon", "B5Vn", 298.4, 146.8),
    ArStarDef(158.8675, -78.6078, 4.11, "γ Chamaeleontis", "Chamaeleon", "M0III", 417.6, 324.2),
    ArStarDef(161.4463, -80.5402, 4.45, "δ² Chamaeleontis", "Chamaeleon", "B2.5IV", 350.7, 167.2),
    ArStarDef(179.9069, -78.2218, 4.88, "ε Chamaeleontis", "Chamaeleon", "B9Vn", 361.6, 119.6),
    ArStarDef(125.1617, -77.4845, 4.34, "θ Chamaeleontis", "Chamaeleon", "K0III-IV", 155.3, 36.3),
    ArStarDef(220.6274, -64.9751, 3.18, "α Circini", "Circinus", "F1Vp", 54.0, 12.8),
    ArStarDef(229.3788, -58.8012, 4.07, "β Circini", "Circinus", "A3V", 99.7, 19.1),
    ArStarDef(230.8444, -59.3208, 4.48, "γ Circini", "Circinus", "B5III + F8", 448.6, 266.0),
    ArStarDef(229.412, -63.6105, 4.85, "ε Circini", "Circinus", "K2.5III", 407.7, 156.3),
    ArStarDef(91.8818, -37.2529, 5.0, "Elkurud", "Columba", "B8:IV", 721.6, 426.2),
    ArStarDef(84.9123, -34.0741, 2.65, "Phact", "Columba", "B7IV", 261.3, 487.1),
    ArStarDef(87.7399, -35.7683, 3.12, "Wazn", "Columba", "K1.5III", 87.2, 35.2),
    ArStarDef(89.3842, -35.2833, 4.36, "γ Columbae", "Columba", "B2.5IV", 869.7, 1117.0),
    ArStarDef(95.5285, -33.4364, 3.85, "δ Columbae", "Columba", "G7II", 234.0, 129.3),
    ArStarDef(82.8031, -35.4705, 3.86, "ε Columbae", "Columba", "K1II/III", 263.2, 162.2),
    ArStarDef(89.7867, -42.8151, 3.96, "η Columbae", "Columba", "K0III", 472.0, 475.6),
    ArStarDef(94.1381, -35.1405, 4.37, "κ Columbae", "Columba", "G8II", 182.5, 48.7),
    ArStarDef(88.2787, -33.8014, 4.88, "λ Columbae", "Columba", "B5V", 334.5, 102.3),
    ArStarDef(88.8746, -37.1207, 4.97, "ξ Columbae", "Columba", "K1IIICN", 332.8, 93.2),
    ArStarDef(79.3712, -34.8952, 4.81, "ο Columbae", "Columba", "K0/K1III/IV", 105.8, 10.9),
    ArStarDef(185.1793, 17.7929, 4.72, "11 Comae Berenices", "Coma Berenices", "G8III", 289.9, 89.0),
    ArStarDef(185.6263, 25.8462, 4.78, "12 Comae Berenices", "Coma Berenices", "F8:p", 294.6, 87.0),
    ArStarDef(186.6003, 27.2682, 4.92, "14 Comae Berenices", "Coma Berenices", "F0p", 275.9, 67.1),
    ArStarDef(186.7471, 26.8257, 4.98, "16 Comae Berenices", "Coma Berenices", "A4V", 277.8, 64.4),
    ArStarDef(188.7129, 22.6293, 4.8, "23 Comae Berenices", "Coma Berenices", "A0IV", 310.0, 94.6),
    ArStarDef(192.9247, 27.5407, 4.93, "31 Comae Berenices", "Coma Berenices", "G0III", 290.7, 73.8),
    ArStarDef(193.3239, 21.2449, 4.89, "35 Comae Berenices", "Coma Berenices", "G8III", 283.1, 72.6),
    ArStarDef(194.731, 17.4094, 4.76, "36 Comae Berenices", "Coma Berenices", "M0III", 324.2, 107.3),
    ArStarDef(195.0686, 30.785, 4.88, "37 Comae Berenices", "Coma Berenices", "K1IIIp", 660.2, 398.5),
    ArStarDef(196.7947, 27.6247, 4.8, "41 Comae Berenices", "Coma Berenices", "K5III", 331.5, 108.1),
    ArStarDef(184.0856, 23.9454, 4.93, "7 Comae Berenices", "Coma Berenices", "K0III", 249.4, 54.3),
    ArStarDef(197.497, 17.5294, 4.32, "Diadem", "Coma Berenices", "F5V", 58.1, 5.18),
    ArStarDef(184.1256, 33.0615, 4.99, "HR 4668", "Coma Berenices", "K1III", 316.3, 82.7),
    ArStarDef(197.9686, 27.8782, 4.23, "β Comae Berenices", "Coma Berenices", "G0V", 29.8, 1.48),
    ArStarDef(186.7345, 28.2684, 4.35, "γ Comae Berenices", "Coma Berenices", "K2IIICN+", 167.3, 41.7),
    ArStarDef(271.7079, -43.4252, 4.92, "HR 6749", "Corona Australis", "A5V", 136.5, 16.4),
    ArStarDef(287.368, -37.9045, 4.11, "Meridiana", "Corona Australis", "A0/A1V", 125.3, 29.2),
    ArStarDef(287.5073, -39.3408, 4.1, "β Coronae Australis", "Corona Australis", "K0II/IIICN", 474.1, 421.5),
    ArStarDef(286.6046, -37.0634, 4.23, "γ Coronae Australis (HR 7226)", "Corona Australis", "F7IV-V", 56.4, 5.3),
    ArStarDef(287.0873, -40.4967, 4.57, "δ Coronae Australis", "Corona Australis", "K1III", 178.5, 38.8),
    ArStarDef(284.6808, -37.1074, 4.83, "ε Coronae Australis", "Corona Australis", "F3IV/V", 98.4, 9.28),
    ArStarDef(285.7786, -42.0951, 4.74, "ζ Coronae Australis", "Corona Australis", "A0Vn", 193.1, 38.8),
    ArStarDef(278.3757, -42.3125, 4.62, "θ Coronae Australis", "Corona Australis", "G5III", 557.5, 361.1),
    ArStarDef(233.6719, 26.7147, 2.22, "Alphecca", "Corona Borealis", "A0V", 75.0, 59.7),
    ArStarDef(231.9573, 29.1057, 3.66, "Nusakan", "Corona Borealis", "F0p", 111.8, 35.2),
    ArStarDef(235.6857, 26.2956, 3.81, "γ Coronae Borealis", "Corona Borealis", "A1Vs", 146.1, 52.3),
    ArStarDef(237.3986, 26.0684, 4.59, "δ Coronae Borealis", "Corona Borealis", "G5III-IV", 170.0, 34.5),
    ArStarDef(239.3969, 26.8779, 4.14, "ε Coronae Borealis", "Corona Borealis", "K3III", 221.4, 88.6),
    ArStarDef(234.8445, 36.6358, 4.64, "ζ¹ Coronae Borealis", "Corona Borealis", "B7V+", 473.4, 255.6),
    ArStarDef(230.8012, 30.2878, 4.99, "η Coronae Borealis", "Corona Borealis", "G2V", 58.3, 2.81),
    ArStarDef(233.2324, 31.3591, 4.14, "θ Coronae Borealis", "Corona Borealis", "B6Vnn", 375.3, 254.7),
    ArStarDef(240.3607, 29.8511, 4.98, "ι Coronae Borealis", "Corona Borealis", "A0p", 311.8, 81.1),
    ArStarDef(237.8081, 35.6574, 4.79, "κ Coronae Borealis", "Corona Borealis", "K0III-IV", 99.5, 9.83),
    ArStarDef(245.5243, 30.892, 4.86, "ξ Coronae Borealis", "Corona Borealis", "K0III", 183.4, 31.3),
    ArStarDef(242.2429, 36.4909, 4.73, "τ Coronae Borealis", "Corona Borealis", "K0III-IV", 116.7, 14.3),
    ArStarDef(182.1034, -24.7289, 4.02, "Alchiba", "Corvus", "F0IV/V", 48.7, 4.79),
    ArStarDef(187.4661, -16.5154, 2.94, "Algorab", "Corvus", "B9.5V", 86.9, 41.2),
    ArStarDef(183.9516, -17.5419, 2.58, "Gienah", "Corvus", "B8III", 153.6, 179.5),
    ArStarDef(188.5968, -23.3968, 2.65, "Kraz", "Corvus", "G5II", 145.7, 151.4),
    ArStarDef(182.5312, -22.6198, 3.02, "ε Corvi", "Corvus", "K2III", 317.9, 512.4),
    ArStarDef(188.0176, -16.196, 4.3, "η Corvi", "Corvus", "F2V", 59.6, 5.55),
    ArStarDef(164.9437, -18.2988, 4.08, "Alkes", "Crater", "K1III", 159.2, 48.4),
    ArStarDef(167.9145, -22.8258, 4.46, "β Crateris", "Crater", "A1V", 340.1, 155.7),
    ArStarDef(171.2205, -17.684, 4.06, "γ Crateris", "Crater", "A9V", 82.3, 13.2),
    ArStarDef(169.8352, -14.7785, 3.56, "δ Crateris", "Crater", "K0III", 185.7, 106.4),
    ArStarDef(171.1525, -10.8593, 4.81, "ε Crateris", "Crater", "K5III", 376.2, 138.0),
    ArStarDef(176.1907, -18.3507, 4.71, "ζ Crateris", "Crater", "G8III", 353.0, 133.3),
    ArStarDef(174.1705, -9.8022, 4.7, "θ Crateris", "Crater", "B9.5Vn", 280.4, 84.9),
    ArStarDef(190.4858, -59.6858, 4.91, "HR 4823", "Crux", "B6IV", 956.5, 813.6),
    ArStarDef(191.5947, -56.4888, 4.62, "HR 4848", "Crux", "B3V", 384.6, 171.9),
    ArStarDef(193.6485, -57.1779, 4.03, "HR 4898", "Crux", "B2IV-V", 414.4, 343.6),
    ArStarDef(184.6095, -64.0031, 4.06, "ζ Crucis", "Crux", "B2.5V", 357.6, 248.9),
    ArStarDef(181.7203, -64.6137, 4.14, "η Crucis", "Crux", "F2III", 64.4, 7.5),
    ArStarDef(181.0801, -63.1657, 4.72, "θ² Crucis", "Crux", "B2IV", 853.8, 772.7),
    ArStarDef(180.7567, -63.3129, 4.32, "θ¹ Crucis", "Crux", "Am", 235.0, 84.6),
    ArStarDef(191.4083, -60.9813, 4.69, "ι Crucis", "Crux", "K1III", 120.0, 15.7),
    ArStarDef(193.6633, -59.1467, 4.62, "λ Crucis", "Crux", "B4Vn", 383.7, 171.1),
    ArStarDef(296.0691, 37.3544, 4.89, "15 Cygni", "Cygnus", "G8III", 289.1, 75.7),
    ArStarDef(296.6067, 33.7276, 5.0, "17 Cygni", "Cygnus", "F5", 69.2, 3.93),
    ArStarDef(291.0316, 29.6213, 4.99, "2 Cygni", "Cygnus", "B3IV", 842.8, 586.7),
    ArStarDef(298.9657, 38.4867, 4.95, "22 Cygni", "Cygnus", "B5IV", 1443.2, 1785.0),
    ArStarDef(302.3567, 36.8396, 4.93, "28 Cygni", "Cygnus", "B2.5V", 1035.4, 935.8),
    ArStarDef(303.6334, 36.8063, 4.93, "29 Cygni", "Cygnus", "A2V", 139.3, 16.9),
    ArStarDef(303.3252, 46.8157, 4.8, "30 Cygni", "Cygnus", "A5IIIn", 610.8, 367.1),
    ArStarDef(303.4079, 46.7413, 3.8, "31 Cygni", "Cygnus", "K2II+", 883.9, 1932.0),
    ArStarDef(303.868, 47.7142, 3.96, "32 Cygni", "Cygnus", "K3Ib-II comp", 1058.9, 2392.0),
    ArStarDef(303.3493, 56.5677, 4.28, "33 Cygni", "Cygnus", "A3IV-Vn", 159.3, 40.3),
    ArStarDef(304.4467, 38.0329, 4.77, "34 Cygni", "Cygnus", "B2pe", null, null),
    ArStarDef(305.9651, 32.1902, 4.43, "39 Cygni", "Cygnus", "K3III", 249.9, 86.5),
    ArStarDef(307.3489, 30.3686, 4.01, "41 Cygni", "Cygnus", "F5II", 769.2, 1206.0),
    ArStarDef(308.4758, 35.2509, 4.61, "47 Cygni", "Cygnus", "K2Ib comp", 2764.0, 8962.0),
    ArStarDef(311.4156, 30.7197, 4.22, "52 Cygni", "Cygnus", "K0III", 201.1, 67.9),
    ArStarDef(312.2346, 46.1141, 4.81, "55 Cygni", "Cygnus", "B3Ia", 2329.7, 5292.0),
    ArStarDef(313.3115, 44.3873, 4.8, "57 Cygni", "Cygnus", "B5V", 525.2, 271.6),
    ArStarDef(314.9565, 47.521, 4.74, "59 Cygni", "Cygnus", "B1ne", 1418.1, 2091.0),
    ArStarDef(316.6504, 47.6484, 4.56, "63 Cygni", "Cygnus", "K4II", 1032.1, 1309.0),
    ArStarDef(323.6939, 38.5341, 4.87, "72 Cygni", "Cygnus", "K1III", 231.5, 49.4),
    ArStarDef(292.943, 34.453, 4.74, "8 Cygni", "Cygnus", "B3IV", 860.6, 770.5),
    ArStarDef(325.5236, 51.1896, 4.69, "Azelfafage", "Cygnus", "B3IV", 1725.7, 3245.0),
    ArStarDef(298.9808, 58.846, 4.98, "HR 7633", "Cygnus", "K5II-III", 916.2, 700.2),
    ArStarDef(311.7948, 34.3741, 4.93, "HR 7956", "Cygnus", "K3IIIvar", 445.0, 172.8),
    ArStarDef(326.0357, 28.7426, 4.49, "HR 8309", "Cygnus", "F6V", 72.5, 6.89),
    ArStarDef(326.6984, 49.3096, 4.23, "HR 8335", "Cygnus", "B3III", 1105.6, 2034.0),
    ArStarDef(318.2341, 30.2269, 3.21, "ζ Cygni", "Cygnus", "G8II SB", 143.1, 87.2),
    ArStarDef(299.0766, 35.0834, 3.89, "η Cygni", "Cygnus", "K0IIIvar", 134.9, 41.5),
    ArStarDef(294.1106, 50.2211, 4.49, "θ Cygni", "Cygnus", "F4V", 59.8, 4.68),
    ArStarDef(292.4265, 51.7298, 3.76, "ι² Cygni", "Cygnus", "A5Vn", 121.3, 37.8),
    ArStarDef(289.2756, 53.3685, 3.8, "κ Cygni", "Cygnus", "K0III", 124.2, 38.1),
    ArStarDef(311.8522, 36.4907, 4.53, "λ Cygni", "Cygnus", "B6IV", 769.2, 746.8),
    ArStarDef(314.2934, 41.1671, 3.94, "ν Cygni", "Cygnus", "A1Vn", 374.5, 304.8),
    ArStarDef(316.2328, 43.9279, 3.72, "ξ Cygni", "Cygnus", "K5Ibv SB", 842.8, 1890.0),
    ArStarDef(323.4952, 45.5918, 3.98, "ρ Cygni", "Cygnus", "G8III", 123.6, 32.0),
    ArStarDef(319.354, 39.3947, 4.22, "σ Cygni", "Cygnus", "B9Iab", 2886.3, 13996.0),
    ArStarDef(318.6978, 38.0453, 3.74, "τ Cygni", "Cygnus", "F1IV", 66.3, 11.5),
    ArStarDef(319.4795, 34.8969, 4.41, "υ Cygni", "Cygnus", "B2Vne", 642.0, 581.3),
    ArStarDef(294.8442, 30.1533, 4.68, "φ Cygni", "Cygnus", "G8III-IV", 266.2, 77.9),
    ArStarDef(298.9075, 52.4389, 4.91, "ψ Cygni", "Cygnus", "A4Vn", 281.4, 70.5),
    ArStarDef(307.5147, 48.9516, 4.94, "ω¹ Cygni", "Cygnus", "B2.5IV", 908.5, 714.5),
    ArStarDef(308.3032, 11.3033, 4.03, "Aldulfin", "Delphinus", "B6III", 330.5, 218.4),
    ArStarDef(309.3872, 14.5951, 3.64, "Rotanev", "Delphinus", "F5IV", 100.9, 29.2),
    ArStarDef(309.9095, 15.9121, 3.77, "Sualocin", "Delphinus", "B9V", 253.8, 163.7),
    ArStarDef(311.6646, 16.1243, 4.27, "γ² Delphini", "Delphinus", "K1IV", 126.3, 25.6),
    ArStarDef(310.8647, 15.0746, 4.43, "δ Delphini", "Delphinus", "A7IIIp d Del", 223.2, 69.0),
    ArStarDef(308.8272, 14.6742, 4.64, "ζ Delphini", "Delphinus", "A3V", 220.1, 55.3),
    ArStarDef(88.5249, -63.0896, 4.65, "HR 2102", "Dorado", "K1III/IV", 85.6, 8.28),
    ArStarDef(68.499, -55.045, 3.3, "α Doradus", "Dorado", "A0V:", 168.6, 111.5),
    ArStarDef(83.4063, -62.4898, 3.76, "β Doradus", "Dorado", "F6Ia", 1006.7, 2599.0),
    ArStarDef(64.0065, -51.4866, 4.26, "γ Doradus", "Dorado", "F4III", 66.7, 7.21),
    ArStarDef(86.1933, -65.7355, 4.34, "δ Doradus", "Dorado", "A7V", 149.6, 33.7),
    ArStarDef(76.3778, -57.4727, 4.71, "ζ Doradus", "Dorado", "F7V", 38.0, 1.54),
    ArStarDef(78.4393, -67.1853, 4.81, "θ Doradus", "Dorado", "K2III", 491.2, 235.3),
    ArStarDef(207.8581, 64.7233, 4.58, "10 Draconis", "Draco", "M3III", 371.5, 166.4),
    ArStarDef(246.996, 68.7681, 4.94, "15 Draconis", "Draco", "A0III", 486.8, 205.1),
    ArStarDef(250.2297, 64.589, 4.84, "18 Draconis", "Draco", "K1p", 736.2, 514.3),
    ArStarDef(254.0062, 65.1348, 4.88, "19 Draconis", "Draco", "F6Vvar", 49.8, 2.26),
    ArStarDef(273.4732, 64.3973, 4.99, "36 Draconis", "Draco", "F5V", 74.8, 4.62),
    ArStarDef(275.9776, 58.8007, 4.98, "39 Draconis", "Draco", "A3V", 184.2, 28.3),
    ArStarDef(278.1438, 57.0456, 4.77, "45 Draconis", "Draco", "F7Ib", 2117.9, 4537.0),
    ArStarDef(288.4798, 57.7051, 5.0, "54 Draconis", "Draco", "K2III", 165.2, 22.3),
    ArStarDef(188.6835, 70.0218, 4.95, "6 Draconis", "Draco", "K2III", 601.8, 310.5),
    ArStarDef(257.1967, 65.7147, 3.17, "Aldhibah", "Draco", "B6III", 328.5, 476.4),
    ArStarDef(293.0872, 69.6612, 4.67, "Alsafi", "Draco", "K0V", 18.8, 0.39),
    ArStarDef(288.1384, 67.6615, 3.07, "Altais", "Draco", "G9III", 97.4, 46.0),
    ArStarDef(245.9979, 61.5142, 2.73, "Athebyne", "Draco", "G8III", 92.1, 56.2),
    ArStarDef(265.4847, 72.1488, 4.57, "Dziban", "Draco", "F5IV-V", 74.5, 6.75),
    ArStarDef(231.2324, 58.9661, 3.29, "Edasich", "Draco", "K2III", 101.2, 40.5),
    ArStarDef(269.1516, 51.4889, 2.24, "Eltanin", "Draco", "K5III", 154.3, 247.5),
    ArStarDef(276.496, 65.5635, 4.82, "Fafnir", "Draco", "K2III", 314.8, 95.8),
    ArStarDef(172.8511, 69.3311, 3.82, "Giausar", "Draco", "M0IIIvar", 333.2, 269.4),
    ArStarDef(268.382, 56.8726, 3.73, "Grumium", "Draco", "K2III", 112.5, 33.4),
    ArStarDef(144.2723, 81.3264, 4.28, "HR 3751", "Draco", "K3III", 994.4, 1572.0),
    ArStarDef(158.7732, 75.7129, 4.86, "HR 4126", "Draco", "K0III", 247.3, 57.0),
    ArStarDef(239.4479, 54.7498, 4.96, "HR 5960", "Draco", "F0IV", 109.5, 10.2),
    ArStarDef(251.3242, 56.7819, 4.84, "HR 6237", "Draco", "F2V", 85.2, 6.88),
    ArStarDef(263.0665, 55.173, 4.86, "HR 6555", "Draco", "Am", 99.4, 9.21),
    ArStarDef(283.3064, 50.7082, 4.92, "HR 7137", "Draco", "G8III", 456.2, 183.3),
    ArStarDef(262.6082, 52.3014, 2.79, "Rastaban", "Draco", "G2II", 380.1, 906.1),
    ArStarDef(211.0975, 64.3758, 3.67, "Thuban", "Draco", "A0III SB", 303.1, 256.1),
    ArStarDef(297.0428, 70.2679, 3.84, "ε Draconis", "Draco", "G8III", 148.0, 52.2),
    ArStarDef(240.473, 58.5653, 4.01, "θ Draconis", "Draco", "F8IV-V", 68.6, 9.59),
    ArStarDef(188.3709, 69.7882, 3.85, "κ Draconis", "Draco", "B6IIIp", 490.5, 568.1),
    ArStarDef(256.3339, 54.47, 4.91, "μ Draconis", "Draco", "F5", 89.5, 7.13),
    ArStarDef(282.8002, 59.3884, 4.63, "ο Draconis", "Draco", "K0II-III SB", 341.9, 134.5),
    ArStarDef(290.167, 65.7145, 4.6, "π Draconis", "Draco", "A2IIIs", 228.9, 62.0),
    ArStarDef(300.7044, 67.8736, 4.51, "ρ Draconis", "Draco", "K3III", 428.6, 236.2),
    ArStarDef(288.8884, 73.3555, 4.45, "τ Draconis", "Draco", "K3III", 146.4, 29.1),
    ArStarDef(283.5992, 71.2972, 4.82, "υ Draconis", "Draco", "K0III", 344.0, 114.4),
    ArStarDef(275.1893, 71.3378, 4.22, "φ Draconis", "Draco", "A0p (Si)", 302.8, 154.0),
    ArStarDef(275.261, 72.7328, 3.55, "χ Draconis", "Draco", "F7Vvar", 26.3, 2.15),
    ArStarDef(264.2379, 68.758, 4.77, "ω Draconis", "Draco", "F5V", 75.6, 5.78),
    ArStarDef(318.956, 5.2478, 3.92, "Kitalpha", "Equuleus", "G0III+", 190.3, 80.2),
    ArStarDef(317.5854, 10.1316, 4.7, "γ Equulei", "Equuleus", "F0p", 118.4, 15.1),
    ArStarDef(318.6201, 10.007, 4.47, "δ Equulei", "Equuleus", "F5V+", 60.3, 4.85),
    ArStarDef(49.5921, -22.5111, 4.86, "15 Eridani", "Eridanus", "K0III", 255.4, 60.8),
    ArStarDef(52.6544, -5.0751, 4.74, "17 Eridani", "Eridanus", "B9Vs", 404.2, 170.0),
    ArStarDef(58.5729, -2.9547, 4.46, "32 Eridani", "Eridanus", "G8III", 313.0, 131.9),
    ArStarDef(63.5987, -10.2563, 4.87, "39 Eridani", "Eridanus", "K3III", 242.3, 54.2),
    ArStarDef(67.9694, -0.044, 4.91, "45 Eridani", "Eridanus", "K3II-III", 656.2, 383.0),
    ArStarDef(70.1105, -19.6715, 4.32, "54 Eridani", "Eridanus", "M3/M4III", 368.5, 208.0),
    ArStarDef(74.9822, -12.5374, 4.78, "64 Eridani", "Eridanus", "F0V", 290.2, 84.4),
    ArStarDef(49.9792, -43.0698, 4.26, "82 G. Eri", "Eridanus", "G8V", 19.7, 0.63),
    ArStarDef(44.5653, -40.3047, 2.88, "Acamar", "Eridanus", "A4III+", 161.2, 150.0),
    ArStarDef(42.7597, -21.004, 4.76, "Angetenar", "Eridanus", "K0III", 186.9, 35.7),
    ArStarDef(44.1069, -8.8981, 3.89, "Azha", "Eridanus", "K1III-IV", 136.5, 42.4),
    ArStarDef(66.0092, -34.0168, 3.97, "Beemim", "Eridanus", "K4III", 296.2, 185.5),
    ArStarDef(62.9664, -6.8376, 4.04, "Beid", "Eridanus", "F2II-III", 121.7, 29.3),
    ArStarDef(76.9624, -5.0864, 2.78, "Cursa", "Eridanus", "A3IIIvar", 89.4, 50.5),
    ArStarDef(54.2737, -40.2745, 4.57, "HR 1106", "Eridanus", "K0III", 230.8, 64.8),
    ArStarDef(55.7086, -37.3135, 4.59, "HR 1143", "Eridanus", "K2IIICN", 184.3, 40.6),
    ArStarDef(57.1494, -37.6202, 4.3, "HR 1189", "Eridanus", "A+", 165.5, 42.7),
    ArStarDef(57.3636, -36.2002, 4.17, "HR 1195", "Eridanus", "G8III", 209.9, 77.5),
    ArStarDef(69.7231, -12.1231, 4.99, "HR 1483", "Eridanus", "A0V", 232.6, 44.7),
    ArStarDef(39.9499, -42.8917, 4.74, "HR 789", "Eridanus", "A2V", 116.4, 14.1),
    ArStarDef(63.8181, -7.6529, 4.43, "Keid", "Eridanus", "K1V", 16.3, 0.37),
    ArStarDef(53.2327, -9.4583, 3.72, "Ran", "Eridanus", "K2V", 10.5, 0.29),
    ArStarDef(55.8121, -9.7634, 3.52, "Rana", "Eridanus", "K0IV", 29.5, 2.78),
    ArStarDef(69.5451, -14.304, 3.86, "Sceptrum", "Eridanus", "K1III", 109.9, 28.2),
    ArStarDef(68.8877, -30.5623, 3.81, "Theemin", "Eridanus", "G8III", 213.9, 112.1),
    ArStarDef(59.5074, -13.5085, 2.97, "Zaurak", "Eridanus", "M1IIIb Ca-1", 203.3, 219.6),
    ArStarDef(48.9584, -8.8197, 4.8, "Zibal", "Eridanus", "A5m", 109.7, 11.9),
    ArStarDef(40.1667, -39.8554, 4.11, "ι Eridani", "Eridanus", "K0III", 150.6, 42.2),
    ArStarDef(36.7463, -47.7038, 4.24, "κ Eridani", "Eridanus", "B5IV", 508.0, 425.4),
    ArStarDef(77.2866, -8.7541, 4.25, "λ Eridani", "Eridanus", "B2IVn", 811.3, 1075.0),
    ArStarDef(71.3756, -3.2547, 4.01, "μ Eridani", "Eridanus", "B5IV", 521.8, 555.1),
    ArStarDef(69.0798, -3.3525, 3.93, "ν Eridani", "Eridanus", "B2III SB", 675.3, 1000.0),
    ArStarDef(56.5356, -12.1016, 4.43, "π Eridani", "Eridanus", "M1III", 481.1, 320.3),
    ArStarDef(45.5979, -23.6245, 4.08, "τ³ Eridani", "Eridanus", "A4V", 88.6, 15.0),
    ArStarDef(41.2757, -18.5726, 4.47, "τ¹ Eridani", "Eridanus", "F5/F6V", 46.4, 2.87),
    ArStarDef(49.8792, -21.7579, 3.7, "τ⁴ Eridani", "Eridanus", "M3/M4III", 304.5, 251.4),
    ArStarDef(53.447, -21.6329, 4.26, "τ⁵ Eridani", "Eridanus", "B9V", 293.3, 139.2),
    ArStarDef(56.7121, -23.2497, 4.22, "τ⁶ Eridani", "Eridanus", "F3/F5V", 57.5, 5.55),
    ArStarDef(58.4279, -24.6122, 4.64, "τ⁸ Eridani", "Eridanus", "B5V", 377.1, 162.2),
    ArStarDef(59.9812, -24.0162, 4.62, "τ⁹ Eridani", "Eridanus", "Ap Si", 327.5, 124.6),
    ArStarDef(68.3773, -29.7665, 4.49, "υ¹ Eridani", "Eridanus", "K0III", 127.1, 21.1),
    ArStarDef(64.4736, -33.7983, 3.55, "υ⁴ Eridani", "Eridanus", "B9V", 177.9, 98.5),
    ArStarDef(34.1273, -51.5122, 3.56, "φ Eridani", "Eridanus", "B8IV-V", 153.7, 72.8),
    ArStarDef(28.9885, -51.6089, 3.69, "χ Eridani", "Eridanus", "G5IV", 58.2, 9.27),
    ArStarDef(75.3598, -7.174, 4.8, "ψ Eridani", "Eridanus", "B3V", 739.6, 538.5),
    ArStarDef(73.2236, -5.4527, 4.36, "ω Eridani", "Eridanus", "A9IV", 235.0, 81.5),
    ArStarDef(48.0187, -28.9876, 3.8, "Dalim", "Fornax", "F8V", 46.4, 5.33),
    ArStarDef(42.2725, -32.4059, 4.45, "β Fornacis", "Fornax", "G8III", 172.7, 40.5),
    ArStarDef(55.5621, -31.9384, 4.99, "δ Fornacis", "Fornax", "B5III", 847.2, 593.2),
    ArStarDef(31.1227, -29.2968, 4.68, "ν Fornacis", "Fornax", "B9.5p (Si)", 371.1, 151.4),
    ArStarDef(38.4613, -28.2323, 4.96, "ω Fornacis", "Fornax", "B9V", 483.9, 199.0),
    ArStarDef(91.0301, 23.2633, 4.16, "1 Geminorum", "Gemini", "G7III", 155.1, 42.7),
    ArStarDef(100.9971, 13.228, 4.49, "30 Geminorum", "Gemini", "K1III", 288.9, 109.3),
    ArStarDef(103.661, 13.1778, 4.73, "38 Geminorum", "Gemini", "F0Vp", 83.6, 7.34),
    ArStarDef(116.531, 18.51, 4.89, "81 Geminorum", "Gemini", "K5III", 339.4, 104.3),
    ArStarDef(101.3224, 12.8956, 3.35, "Alzirr", "Gemini", "F5IV", 58.7, 12.9),
    ArStarDef(114.7914, 34.5843, 4.89, "Jishui", "Gemini", "F3III", 166.3, 25.1),
    ArStarDef(106.0272, 20.5703, 4.01, "Mekbuda", "Gemini", "G3Ibv SB", 1376.2, 3858.0),
    ArStarDef(93.7194, 22.5068, 3.31, "Propus", "Gemini", "M3III", 384.6, 574.4),
    ArStarDef(103.1972, 33.9613, 3.6, "θ Geminorum", "Gemini", "A3III", 189.1, 106.3),
    ArStarDef(111.4317, 27.7981, 3.78, "ι Geminorum", "Gemini", "G9III+", 120.4, 36.5),
    ArStarDef(116.1119, 24.398, 3.57, "κ Geminorum", "Gemini", "G8III", 141.4, 61.1),
    ArStarDef(109.5232, 16.5404, 3.58, "λ Geminorum", "Gemini", "A3V", 100.9, 30.8),
    ArStarDef(97.2408, 20.2121, 4.13, "ν Geminorum", "Gemini", "B6III", 544.5, 541.0),
    ArStarDef(112.2779, 31.7845, 4.16, "ρ Geminorum", "Gemini", "F0V", 58.9, 6.15),
    ArStarDef(115.828, 28.8835, 4.23, "σ Geminorum", "Gemini", "K1III SB", 125.1, 26.0),
    ArStarDef(107.7849, 30.2452, 4.41, "τ Geminorum", "Gemini", "K2III", 321.0, 145.3),
    ArStarDef(113.9806, 26.8957, 4.06, "υ Geminorum", "Gemini", "K5III", 270.9, 142.8),
    ArStarDef(118.3742, 26.7658, 4.97, "φ Geminorum", "Gemini", "A3V", 222.5, 41.6),
    ArStarDef(120.8795, 27.7943, 4.94, "χ Geminorum", "Gemini", "K2III", 256.2, 56.8),
    ArStarDef(328.4821, -37.3649, 3.0, "Aldhanab", "Grus", "B8III", 211.1, 230.1),
    ArStarDef(332.0581, -46.961, 1.73, "Alnair", "Grus", "B7IV", 101.0, 169.8),
    ArStarDef(333.9038, -41.3467, 4.79, "HR 8486", "Grus", "G8III+", 274.8, 75.0),
    ArStarDef(340.6667, -46.8846, 2.07, "Tiaki", "Grus", "M5III", 177.0, 380.9),
    ArStarDef(337.4393, -43.7492, 4.12, "δ² Gruis", "Grus", "M4.5IIIa", 330.1, 200.6),
    ArStarDef(337.3174, -43.4956, 3.97, "δ¹ Gruis", "Grus", "G6/G8III", 309.4, 202.5),
    ArStarDef(342.1386, -51.3169, 3.49, "ε Gruis", "Grus", "A3V", 128.9, 54.7),
    ArStarDef(345.2202, -52.7541, 4.11, "ζ Gruis", "Grus", "G8III", 108.9, 22.0),
    ArStarDef(341.4078, -53.5001, 4.84, "η Gruis", "Grus", "K2IIICNIV", 415.0, 163.4),
    ArStarDef(346.7198, -43.5204, 4.28, "θ Gruis", "Grus", "F5me", 131.9, 27.6),
    ArStarDef(347.5896, -45.2467, 3.88, "ι Gruis", "Grus", "K0III SB", 183.2, 77.1),
    ArStarDef(331.5287, -39.5434, 4.47, "λ Gruis", "Grus", "M0III", 242.1, 78.2),
    ArStarDef(340.8749, -41.4143, 4.84, "ρ Gruis", "Grus", "K0III", 230.3, 50.4),
    ArStarDef(272.1895, 20.8146, 4.37, "102 Herculis", "Hercules", "B2IV", 916.2, 1228.0),
    ArStarDef(272.9757, 31.4053, 4.96, "104 Herculis", "Hercules", "M3III", 544.5, 251.9),
    ArStarDef(275.0746, 21.9613, 4.92, "106 Herculis", "Hercules", "M1III", 392.0, 135.4),
    ArStarDef(275.9245, 21.7698, 3.85, "109 Herculis", "Hercules", "K2III", 118.9, 33.4),
    ArStarDef(281.4155, 20.5463, 4.19, "110 Herculis", "Hercules", "F6V", 62.7, 6.77),
    ArStarDef(281.7553, 18.1815, 4.34, "111 Herculis", "Hercules", "A5III", 94.2, 13.4),
    ArStarDef(283.687, 22.6451, 4.57, "113 Herculis", "Hercules", "G4III+", 472.0, 271.1),
    ArStarDef(248.1512, 11.488, 4.84, "29 Herculis", "Hercules", "K4III", 351.1, 116.9),
    ArStarDef(247.1606, 41.8817, 4.83, "30 Herculis", "Hercules", "M6III:var", 354.1, 120.1),
    ArStarDef(249.6869, 48.9283, 4.86, "42 Herculis", "Hercules", "M2.5III", 414.4, 160.0),
    ArStarDef(252.3092, 45.9833, 4.82, "52 Herculis", "Hercules", "A2p", 180.2, 31.4),
    ArStarDef(256.3445, 12.7408, 4.89, "60 Herculis", "Hercules", "A4IV", 133.3, 16.1),
    ArStarDef(259.3315, 33.1001, 4.8, "68 Herculis", "Hercules", "B1.5Vp", 665.6, 436.1),
    ArStarDef(259.4178, 37.2915, 4.64, "69 Herculis", "Hercules", "A2V", 175.4, 35.1),
    ArStarDef(270.0142, 16.7509, 4.67, "93 Herculis", "Hercules", "K0II-III", 671.1, 499.8),
    ArStarDef(270.3767, 21.5958, 4.26, "95 Herculis", "Hercules", "G5", 417.1, 281.6),
    ArStarDef(271.5079, 22.2189, 4.96, "98 Herculis", "Hercules", "M3IIIa+", 737.9, 462.6),
    ArStarDef(246.354, 14.0333, 4.57, "Cujam", "Hercules", "B9p Cr", 250.1, 76.1),
    ArStarDef(255.7828, 14.0919, 4.97, "HR 6337", "Hercules", "M3III", 394.9, 131.2),
    ArStarDef(271.8698, 43.4619, 5.0, "HR 6791", "Hercules", "G8III", 409.7, 137.4),
    ArStarDef(247.555, 21.4896, 2.78, "Kornephoros", "Hercules", "G8III", 139.1, 122.5),
    ArStarDef(262.6846, 26.1106, 4.41, "Maasym", "Hercules", "K3IIIvar", 369.4, 192.3),
    ArStarDef(242.0189, 17.047, 5.0, "Marsic", "Hercules", "G8III", 367.7, 110.7),
    ArStarDef(258.6619, 14.3903, 2.78, "Rasalgethi", "Hercules", "M5IIvar", 359.6, 818.1),
    ArStarDef(258.758, 24.8392, 3.12, "Sarin", "Hercules", "A3IVv SB", 75.1, 26.1),
    ArStarDef(245.4801, 19.1531, 3.74, "γ Herculis", "Hercules", "A9III", 192.6, 97.0),
    ArStarDef(255.0724, 30.9264, 3.92, "ε Herculis", "Hercules", "A0V", 155.0, 53.2),
    ArStarDef(250.3217, 31.6027, 2.81, "ζ Herculis", "Hercules", "F9IV", 35.0, 7.52),
    ArStarDef(250.724, 38.9223, 3.48, "η Herculis", "Hercules", "G8III-IV", 108.6, 39.2),
    ArStarDef(269.0633, 37.2505, 3.86, "θ Herculis", "Hercules", "K1IIvar", 753.2, 1328.0),
    ArStarDef(264.8662, 46.0063, 3.82, "ι Herculis", "Hercules", "B3V SB", 454.9, 502.1),
    ArStarDef(266.6148, 27.7207, 3.42, "μ Herculis", "Hercules", "G5IV", 27.1, 2.58),
    ArStarDef(269.6256, 30.1893, 4.41, "ν Herculis", "Hercules", "F2II", 860.6, 1044.0),
    ArStarDef(269.4412, 29.2479, 3.7, "ξ Herculis", "Hercules", "K0III", 136.8, 50.7),
    ArStarDef(271.8856, 28.7625, 3.84, "ο Herculis", "Hercules", "B9.5V", 338.0, 272.1),
    ArStarDef(258.7618, 36.8092, 3.16, "π Herculis", "Hercules", "K3IIvar", 376.6, 632.1),
    ArStarDef(260.9206, 37.1459, 4.15, "ρ Herculis", "Hercules", "B9.5III", 393.4, 277.2),
    ArStarDef(248.5258, 42.437, 4.2, "σ Herculis", "Hercules", "B9Vvar", 314.8, 169.5),
    ArStarDef(244.9352, 46.3134, 3.91, "τ Herculis", "Hercules", "B5IV", 307.4, 211.1),
    ArStarDef(240.6995, 46.0367, 4.72, "υ Herculis", "Hercules", "B9III", 371.5, 146.3),
    ArStarDef(242.1924, 44.9349, 4.23, "φ Herculis", "Hercules", "B9MNp", 204.0, 69.2),
    ArStarDef(238.1685, 42.4515, 4.6, "χ Herculis", "Hercules", "F9V", 51.8, 3.18),
    ArStarDef(63.5004, -42.2944, 3.85, "α Horologii", "Horologium", "K1III", 115.0, 31.2),
    ArStarDef(44.6991, -64.0713, 4.98, "β Horologii", "Horologium", "A5III", 294.6, 72.4),
    ArStarDef(62.7106, -41.9936, 4.93, "δ Horologii", "Horologium", "A9V", 178.8, 27.9),
    ArStarDef(131.5939, -13.5477, 4.32, "12 Hydrae", "Hydra", "G8III", 245.0, 92.0),
    ArStarDef(139.9433, -11.9749, 4.77, "26 Hydrae", "Hydra", "G8III", 336.9, 114.9),
    ArStarDef(140.1209, -9.5557, 4.8, "27 Hydrae", "Hydra", "F5V+", 222.5, 48.7),
    ArStarDef(215.7741, -27.754, 4.78, "51 Hydrae", "Hydra", "K3III", 157.4, 24.8),
    ArStarDef(217.0435, -29.4916, 4.97, "52 Hydrae", "Hydra", "B7/B8V", 393.4, 130.3),
    ArStarDef(222.5722, -27.9604, 4.42, "58 Hydrae", "Hydra", "K3III", 331.1, 153.2),
    ArStarDef(130.0061, -12.4754, 4.98, "6 Hydrae", "Hydra", "K3III", 388.3, 125.8),
    ArStarDef(130.4306, -15.9434, 4.87, "9 Hydrae", "Hydra", "K0IIICN", 211.8, 41.4),
    ArStarDef(141.8969, -8.6586, 1.99, "Alphard", "Hydra", "K3III", 180.3, 425.8),
    ArStarDef(131.6938, 6.4188, 3.38, "Ashlesha", "Hydra", "G0III-IV", 129.3, 60.8),
    ArStarDef(148.7175, -19.0094, 4.94, "Felis", "Hydra", "K5III", 614.2, 326.6),
    ArStarDef(126.4151, -3.9064, 3.91, "HR 3314", "Hydra", "A0V", 122.3, 33.5),
    ArStarDef(130.9182, -7.2337, 4.63, "HR 3459", "Hydra", "G2Ib", 769.2, 681.1),
    ArStarDef(141.8267, -22.3438, 4.72, "HR 3749", "Hydra", "K1III", 156.6, 26.0),
    ArStarDef(144.6137, 4.6493, 4.68, "HR 3834", "Hydra", "K3III", 295.4, 95.9),
    ArStarDef(145.3209, -23.5915, 4.76, "HR 3858", "Hydra", "B5V", 506.5, 262.1),
    ArStarDef(145.5602, -23.9156, 4.93, "HR 3862", "Hydra", "G0V", 49.0, 2.09),
    ArStarDef(148.5514, -25.9323, 4.87, "HR 3919", "Hydra", "K2III", 341.9, 107.8),
    ArStarDef(159.3072, -27.4126, 4.87, "HR 4162", "Hydra", "M1III", 487.5, 219.4),
    ArStarDef(159.3886, -13.3845, 4.89, "HR 4163", "Hydra", "C", 679.5, 418.4),
    ArStarDef(173.0684, -29.261, 4.93, "HR 4443", "Hydra", "F8V", 85.8, 6.42),
    ArStarDef(129.6893, 3.3414, 4.45, "Minchir", "Hydra", "K2III", 372.7, 188.8),
    ArStarDef(144.964, -1.1428, 3.9, "Ukdah", "Hydra", "K3IIIvar", 263.2, 156.3),
    ArStarDef(147.8696, -14.8466, 4.11, "Zhang", "Hydra", "G6/G8III", 263.9, 129.4),
    ArStarDef(178.2272, -33.9081, 4.29, "β Hydrae", "Hydra", "Ap Si", 309.7, 151.1),
    ArStarDef(199.7304, -23.1715, 2.99, "γ Hydrae", "Hydra", "G8III", 133.8, 93.4),
    ArStarDef(129.414, 5.7038, 4.14, "δ Hydrae", "Hydra", "A1Vnn", 160.4, 46.5),
    ArStarDef(133.8485, 5.9456, 3.11, "ζ Hydrae", "Hydra", "G8III-IV", 167.2, 130.5),
    ArStarDef(130.8062, 3.3987, 4.3, "η Hydrae", "Hydra", "B3V", 586.6, 537.0),
    ArStarDef(138.5911, 2.3143, 3.89, "θ Hydrae", "Hydra", "B9.5V", 113.5, 29.3),
    ArStarDef(152.647, -12.3541, 3.61, "λ Hydrae", "Hydra", "K0III", 112.5, 37.3),
    ArStarDef(156.5226, -16.8363, 3.83, "μ Hydrae", "Hydra", "K4III", 234.1, 131.8),
    ArStarDef(162.4062, -16.1936, 3.11, "ν Hydrae", "Hydra", "K0/K1III", 143.7, 96.5),
    ArStarDef(173.2506, -31.8576, 3.54, "ξ Hydrae", "Hydra", "G8III", 129.6, 52.8),
    ArStarDef(175.0533, -34.7447, 4.7, "ο Hydrae", "Hydra", "B9V", 448.6, 217.2),
    ArStarDef(211.5929, -26.6824, 3.25, "π Hydrae", "Hydra", "K2III", 101.0, 41.8),
    ArStarDef(132.1082, 5.8378, 4.35, "ρ Hydrae", "Hydra", "A0Vn", 354.1, 186.9),
    ArStarDef(142.9955, -1.1847, 4.54, "τ² Hydrae", "Hydra", "A3V", 517.7, 335.1),
    ArStarDef(142.2871, -2.769, 4.59, "τ¹ Hydrae", "Hydra", "F6V", 56.5, 3.82),
    ArStarDef(151.2811, -13.0646, 4.6, "υ² Hydrae", "Hydra", "B8V", 313.6, 116.4),
    ArStarDef(159.6456, -16.8766, 4.91, "φ³ Hydrae", "Hydra", "G8III", 210.6, 39.4),
    ArStarDef(166.333, -27.2936, 4.92, "χ¹ Hydrae", "Hydra", "F3IV/V", 141.0, 17.5),
    ArStarDef(197.2636, -23.1181, 4.94, "ψ Hydrae", "Hydra", "K0III", 231.5, 46.3),
    ArStarDef(136.4932, 5.0923, 4.99, "ω Hydrae", "Hydra", "K2II-III", 896.0, 663.1),
    ArStarDef(29.6918, -61.5699, 2.86, "α Hydri", "Hydrus", "F0V", 71.8, 30.3),
    ArStarDef(6.4187, -77.2542, 2.82, "β Hydri", "Hydrus", "G2IV", 24.3, 3.61),
    ArStarDef(56.8094, -74.239, 3.26, "γ Hydri", "Hydrus", "M2III", 214.0, 186.2),
    ArStarDef(35.4375, -68.6594, 4.08, "δ Hydri", "Hydrus", "A3V", 139.7, 37.3),
    ArStarDef(39.897, -68.2669, 4.12, "ε Hydri", "Hydrus", "B9III", 151.8, 42.5),
    ArStarDef(41.3857, -67.6166, 4.83, "ζ Hydri", "Hydrus", "A2IV/V", 284.4, 77.4),
    ArStarDef(28.7336, -67.6473, 4.68, "η² Hydri", "Hydrus", "G5III", 218.7, 52.6),
    ArStarDef(42.6188, -75.0669, 4.76, "ν Hydri", "Hydrus", "K3III", 339.4, 117.6),
    ArStarDef(309.3917, -47.2915, 3.11, "α Indi", "Indus", "K0III", 98.3, 45.1),
    ArStarDef(313.7025, -58.4542, 3.67, "β Indi", "Indus", "K0III", 611.9, 1043.0),
    ArStarDef(329.4794, -54.9926, 4.4, "δ Indi", "Indus", "F0IV", 188.1, 50.4),
    ArStarDef(330.8323, -56.786, 4.69, "ε Indi", "Indus", "K5V", 11.8, 0.15),
    ArStarDef(312.3706, -46.2268, 4.9, "ζ Indi", "Indus", "K5III", 412.9, 153.0),
    ArStarDef(311.0095, -51.921, 4.51, "η Indi", "Indus", "A6:var", 78.8, 7.99),
    ArStarDef(319.9664, -53.4494, 4.39, "θ Indi", "Indus", "A5V", 98.8, 14.0),
    ArStarDef(333.9924, 37.7487, 4.14, "1 Lacertae", "Lacerta", "K3III", 621.2, 697.6),
    ArStarDef(339.8153, 39.0503, 4.89, "10 Lacertae", "Lacerta", "O9V", 1725.7, 2699.0),
    ArStarDef(340.1285, 44.2763, 4.5, "11 Lacertae", "Lacerta", "K3III", 332.8, 143.7),
    ArStarDef(343.0084, 43.3124, 4.95, "15 Lacertae", "Lacerta", "M0III", 325.2, 90.6),
    ArStarDef(335.2564, 46.5366, 4.55, "2 Lacertae", "Lacerta", "B6V", 554.7, 381.2),
    ArStarDef(336.1291, 49.4764, 4.55, "4 Lacertae", "Lacerta", "B9Iab", 2249.4, 6269.0),
    ArStarDef(337.3826, 47.7069, 4.34, "5 Lacertae", "Lacerta", "M0II", 1647.3, 4081.0),
    ArStarDef(337.6219, 43.1234, 4.52, "6 Lacertae", "Lacerta", "B2IV", 1716.6, 3753.0),
    ArStarDef(339.3435, 51.5451, 4.64, "9 Lacertae", "Lacerta", "A8IV", 171.7, 33.6),
    ArStarDef(333.4697, 39.7149, 4.5, "HR 8485", "Lacerta", "K3III", 482.5, 302.0),
    ArStarDef(344.1083, 49.7335, 4.99, "HR 8726", "Lacerta", "K5Ibvar", 1598.8, 2113.0),
    ArStarDef(337.8227, 50.2825, 3.76, "α Lacertae", "Lacerta", "A1V", 102.6, 27.0),
    ArStarDef(335.8901, 52.229, 4.42, "β Lacertae", "Lacerta", "G9III", 170.0, 40.4),
    ArStarDef(144.3028, 6.8358, 5.0, "10 Leonis", "Leo", "K1IIIvar", 245.6, 49.4),
    ArStarDef(151.9761, 9.9975, 4.39, "31 Leonis", "Leo", "K4III", 295.4, 125.3),
    ArStarDef(154.9341, 19.4709, 4.78, "40 Leonis", "Leo", "F6IV", 69.7, 4.87),
    ArStarDef(163.9033, 24.7497, 4.3, "54 Leonis", "Leo", "A1", 286.9, 128.4),
    ArStarDef(165.1402, 3.6175, 4.84, "58 Leonis", "Leo", "K1III", 360.4, 123.3),
    ArStarDef(165.1867, 6.1014, 4.98, "59 Leonis", "Leo", "A5III", 151.2, 19.1),
    ArStarDef(165.5824, 20.1798, 4.42, "60 Leonis", "Leo", "A1m", 126.8, 22.4),
    ArStarDef(165.457, -2.4846, 4.73, "61 Leonis", "Leo", "K5III", 584.5, 358.8),
    ArStarDef(168.801, 23.0955, 4.56, "72 Leonis", "Leo", "M3III", 959.3, 1130.0),
    ArStarDef(172.5787, -3.0035, 4.77, "87 Leonis", "Leo", "K4III", 604.0, 369.1),
    ArStarDef(176.9964, 20.2189, 4.5, "93 Leonis", "Leo", "A comp SB", 232.6, 70.2),
    ArStarDef(142.9301, 22.968, 4.32, "Alterf", "Leo", "K5IIIvar", 329.1, 166.0),
    ArStarDef(146.4628, 23.7743, 2.97, "Ras Elased Australis", "Leo", "G0II", 246.7, 323.3),
    ArStarDef(145.2876, 9.8923, 3.52, "Subra", "Leo", "A5V+", 130.3, 54.4),
    ArStarDef(151.8331, 16.7627, 3.48, "η Leonis", "Leo", "A0Ib", 1269.1, 5346.0),
    ArStarDef(170.981, 10.5295, 4.0, "ι Leonis", "Leo", "F2IV SB", 77.2, 12.3),
    ArStarDef(141.1636, 26.1823, 4.47, "κ Leonis", "Leo", "K2III", 201.3, 54.1),
    ArStarDef(142.9864, 11.2998, 4.99, "ξ Leonis", "Leo", "K0IIIvar", 215.6, 38.4),
    ArStarDef(150.0534, 8.0442, 4.68, "π Leonis", "Leo", "M2III", 406.2, 181.3),
    ArStarDef(158.2028, 9.3066, 3.84, "ρ Leonis", "Leo", "B1Ib SB", null, null),
    ArStarDef(170.2841, 6.0293, 4.05, "σ Leonis", "Leo", "B9.5Vs", 220.1, 95.1),
    ArStarDef(171.9843, 2.8563, 4.95, "τ Leonis", "Leo", "G8II-III", 562.3, 271.1),
    ArStarDef(174.2372, -0.8237, 4.3, "υ Leonis", "Leo", "G9III", 181.5, 51.4),
    ArStarDef(169.1654, -3.6516, 4.45, "φ Leonis", "Leo", "A7IVn", 184.2, 46.1),
    ArStarDef(166.2543, 7.336, 4.62, "χ Leonis", "Leo", "F2III-IVvar", 94.6, 10.4),
    ArStarDef(143.5558, 36.3976, 4.54, "10 Leonis Minoris", "Leo Minor", "G8III", 185.0, 42.8),
    ArStarDef(151.8573, 35.2447, 4.49, "21 Leonis Minoris", "Leo Minor", "A7V", 92.1, 11.1),
    ArStarDef(156.4784, 33.7961, 4.72, "30 Leonis Minoris", "Leo Minor", "F0V", 233.3, 57.7),
    ArStarDef(159.6801, 31.9762, 4.68, "37 Leonis Minoris", "Leo Minor", "G0II", 578.3, 367.8),
    ArStarDef(163.3279, 34.2149, 3.79, "Praecipua", "Leo Minor", "K0III-IV", 94.9, 22.4),
    ArStarDef(156.9709, 36.7072, 4.2, "β Leonis Minoris", "Leo Minor", "G8III-IV", 153.9, 40.5),
    ArStarDef(91.2464, -16.4844, 4.92, "17 Leporis", "Lepus", "Ap shell", 908.5, 727.8),
    ArStarDef(83.1826, -17.8223, 2.58, "Arneb", "Lepus", "F0Ib", 2218.7, 37428.0),
    ArStarDef(75.3566, -20.0519, 4.91, "HR 1621", "Lepus", "B9V", 197.9, 34.8),
    ArStarDef(80.1122, -21.2398, 4.7, "HR 1762", "Lepus", "A0V", 416.0, 186.7),
    ArStarDef(82.0613, -20.7594, 2.81, "Nihal", "Lepus", "G5II", 160.4, 158.2),
    ArStarDef(86.1159, -22.4484, 3.59, "γ Leporis", "Lepus", "F7V", 29.1, 2.54),
    ArStarDef(87.8304, -20.8791, 3.76, "δ Leporis", "Lepus", "G8III/IV", 113.7, 33.2),
    ArStarDef(76.3653, -22.371, 3.19, "ε Leporis", "Lepus", "K4III", 213.3, 197.3),
    ArStarDef(86.7389, -14.8219, 3.55, "ζ Leporis", "Lepus", "A2Vann", 70.5, 15.5),
    ArStarDef(89.1012, -14.1677, 3.71, "η Leporis", "Lepus", "F1V", 48.5, 6.33),
    ArStarDef(91.5388, -14.9353, 4.67, "θ Leporis", "Lepus", "A0V", 172.8, 33.1),
    ArStarDef(78.0746, -11.8692, 4.45, "ι Leporis", "Lepus", "B8V", 231.8, 73.0),
    ArStarDef(78.3078, -12.9413, 4.36, "κ Leporis", "Lepus", "B7V", 728.0, 782.7),
    ArStarDef(79.8939, -13.1768, 4.29, "λ Leporis", "Lepus", "B0.5IV", 851.6, 1142.0),
    ArStarDef(78.2329, -16.2055, 3.29, "μ Leporis", "Lepus", "B9IV: HgMn", 185.9, 136.8),
    ArStarDef(222.7545, -2.2992, 4.93, "11 Librae", "Libra", "G8", 218.6, 41.7),
    ArStarDef(224.2958, -4.3465, 4.47, "16 Librae", "Libra", "F0V", 87.7, 10.3),
    ArStarDef(233.5446, -10.0645, 4.61, "37 Librae", "Libra", "K1IV", 94.3, 10.4),
    ArStarDef(235.0704, -23.8181, 4.97, "42 Librae", "Libra", "K3III", 382.4, 123.0),
    ArStarDef(239.5474, -14.2794, 4.95, "48 Librae", "Libra", "B8Ia/Iab", 467.9, 187.8),
    ArStarDef(226.0176, -25.282, 3.25, "Brachium", "Libra", "M3/M4III", 288.4, 341.4),
    ArStarDef(222.7197, -16.0418, 2.75, "Zubenelgenubi", "Libra", "A3IV", 75.8, 37.4),
    ArStarDef(233.8816, -14.7895, 3.91, "Zubenelhakrabi", "Libra", "K0III", 163.2, 59.5),
    ArStarDef(229.2517, -9.3829, 2.61, "Zubeneschamali", "Libra", "B8V", 185.1, 253.5),
    ArStarDef(225.2431, -8.5189, 4.91, "δ Librae", "Libra", "B9.5V", 293.6, 76.6),
    ArStarDef(231.0495, -10.3223, 4.92, "ε Librae", "Libra", "F5IV", 101.9, 9.15),
    ArStarDef(238.4564, -16.7293, 4.13, "θ Librae", "Libra", "K0III", 168.5, 51.8),
    ArStarDef(228.0554, -19.7917, 4.54, "ι¹ Librae", "Libra", "Asp", 379.7, 180.3),
    ArStarDef(235.4867, -19.6788, 4.75, "κ Librae", "Libra", "K5III", 308.6, 98.2),
    ArStarDef(234.6641, -29.7778, 3.66, "τ Librae", "Libra", "B2.5V", 366.9, 378.4),
    ArStarDef(234.256, -28.1351, 3.6, "υ Librae", "Libra", "K3III", 223.7, 148.7),
    ArStarDef(228.6555, -31.5191, 4.91, "1 Lupi", "Lupus", "F3III", 1953.0, 3392.0),
    ArStarDef(229.4577, -30.1487, 4.35, "2 Lupi", "Lupus", "K1II/III", 325.8, 158.2),
    ArStarDef(215.1774, -45.1871, 4.78, "HR 5364", "Lupus", "F0IV", 142.1, 20.2),
    ArStarDef(228.2066, -44.5004, 4.83, "HR 5651", "Lupus", "B3IV", 504.1, 243.2),
    ArStarDef(230.5346, -47.9278, 4.99, "HR 5698", "Lupus", "F8V", 116.9, 11.3),
    ArStarDef(231.3343, -38.7336, 4.6, "HR 5724", "Lupus", "A0V", 392.5, 182.3),
    ArStarDef(233.9719, -44.9584, 4.55, "HR 5781", "Lupus", "B3IVp", 428.0, 227.0),
    ArStarDef(235.2976, -44.6612, 4.64, "HR 5825", "Lupus", "F5IV-V", 56.9, 3.69),
    ArStarDef(239.8761, -41.7444, 4.99, "HR 5943", "Lupus", "G8III", 436.0, 157.0),
    ArStarDef(240.8508, -38.6025, 4.9, "HR 5967", "Lupus", "B6III/IV", 399.7, 143.5),
    ArStarDef(220.4823, -47.3882, 2.3, "α Lupi", "Lupus", "B1.5III", 464.6, 2124.0),
    ArStarDef(224.6331, -43.134, 2.68, "β Lupi", "Lupus", "B2III", 382.8, 1017.0),
    ArStarDef(233.7852, -41.1668, 2.8, "γ Lupi", "Lupus", "B2IV", 420.8, 1100.0),
    ArStarDef(230.343, -40.6475, 3.22, "δ Lupi", "Lupus", "B1.5IV", 883.9, 3296.0),
    ArStarDef(230.6703, -44.6896, 3.37, "ε Lupi", "Lupus", "B2IV-V", 512.0, 962.9),
    ArStarDef(228.0714, -52.0992, 3.41, "ζ Lupi", "Lupus", "G8III", 117.3, 48.8),
    ArStarDef(240.0305, -38.3967, 3.42, "η Lupi", "Lupus", "B2.5IV", 441.9, 685.5),
    ArStarDef(241.6481, -36.8023, 4.22, "θ Lupi", "Lupus", "B2.5Vn", 414.4, 288.4),
    ArStarDef(214.8509, -46.0581, 3.55, "ι Lupi", "Lupus", "B2.5IV", 338.0, 355.5),
    ArStarDef(227.9838, -48.7378, 3.88, "κ¹ Lupi", "Lupus", "B9V", 180.0, 74.4),
    ArStarDef(227.2109, -45.2799, 4.07, "λ Lupi", "Lupus", "B3V", 776.6, 1163.0),
    ArStarDef(229.6335, -47.8753, 4.27, "μ Lupi", "Lupus", "B8V", 335.6, 180.6),
    ArStarDef(222.9096, -43.5754, 4.32, "ο Lupi", "Lupus", "B5IV", 404.2, 250.3),
    ArStarDef(226.2795, -47.0512, 3.91, "π Lupi", "Lupus", "B5", 443.1, 438.9),
    ArStarDef(219.4718, -49.4258, 4.05, "ρ Lupi", "Lupus", "B5V", 316.0, 196.2),
    ArStarDef(218.1544, -50.4572, 4.44, "σ Lupi", "Lupus", "B2III", 575.2, 453.7),
    ArStarDef(216.545, -45.3793, 4.33, "τ² Lupi", "Lupus", "A7:+", 319.1, 154.6),
    ArStarDef(216.5343, -45.2214, 4.56, "τ¹ Lupi", "Lupus", "B2IV", 1090.8, 1462.0),
    ArStarDef(230.789, -36.8585, 4.54, "φ² Lupi", "Lupus", "B4V", 519.4, 337.3),
    ArStarDef(230.4516, -36.2614, 3.57, "φ¹ Lupi", "Lupus", "K5III", 275.0, 231.2),
    ArStarDef(237.7397, -33.6272, 3.97, "χ Lupi", "Lupus", "B9.5III-IV", 195.2, 80.5),
    ArStarDef(235.6709, -34.7104, 4.75, "ψ² Lupi", "Lupus", "B5V", 363.6, 136.3),
    ArStarDef(234.9416, -34.4119, 4.66, "ψ¹ Lupi", "Lupus", "G8/K0III", 219.6, 54.0),
    ArStarDef(234.5135, -42.5673, 4.34, "ω Lupi", "Lupus", "K4.5III", 218.6, 71.8),
    ArStarDef(101.5589, 59.4417, 4.86, "12 Lyncis", "Lynx", "A3V", 214.7, 42.9),
    ArStarDef(104.3192, 58.4228, 4.35, "15 Lyncis", "Lynx", "G5III-IV", 178.3, 47.4),
    ArStarDef(104.4046, 45.0941, 4.9, "16 Lyncis", "Lynx", "A2Vn", 240.9, 52.1),
    ArStarDef(94.9058, 59.011, 4.44, "2 Lyncis", "Lynx", "A2Vs", 156.6, 33.6),
    ArStarDef(111.6786, 49.2115, 4.61, "21 Lyncis", "Lynx", "A1V", 273.6, 87.8),
    ArStarDef(115.7518, 58.7104, 4.93, "24 Lyncis", "Lynx", "A3IVn", 266.9, 62.2),
    ArStarDef(122.1144, 51.5067, 4.78, "27 Lyncis", "Lynx", "A2V", 250.1, 62.7),
    ArStarDef(139.711, 36.8026, 3.82, "38 Lyncis", "Lynx", "A1V", 124.8, 37.8),
    ArStarDef(125.7088, 43.1881, 4.25, "Alsciaukat", "Lynx", "K5III", 382.4, 238.8),
    ArStarDef(109.6332, 49.4648, 5.0, "HR 2751", "Lynx", "A4IIIn", 348.8, 99.6),
    ArStarDef(135.1603, 41.7829, 3.96, "HR 3579", "Lynx", "F5V", 52.4, 5.86),
    ArStarDef(136.6324, 38.4522, 4.56, "HR 3612", "Lynx", "G8Ib-II", 817.4, 820.4),
    ArStarDef(143.766, 39.6215, 4.81, "HR 3809", "Lynx", "K0III", 215.4, 45.2),
    ArStarDef(140.2639, 34.3926, 3.14, "α Lyncis", "Lynx", "M0IIIvar", 203.1, 187.2),
    ArStarDef(283.8337, 43.9461, 4.08, "13 Lyrae", "Lyra", "M5IIIvar", 298.1, 169.8),
    ArStarDef(285.3599, 46.9348, 5.0, "16 Lyrae", "Lyra", "A7V", 122.1, 12.2),
    ArStarDef(288.4395, 39.146, 4.43, "Aladfar", "Lyra", "B2.5IV", 1387.9, 2667.0),
    ArStarDef(281.5187, 26.6621, 4.83, "HR 7064", "Lyra", "K3III", 254.8, 62.2),
    ArStarDef(283.6262, 36.8986, 4.22, "δ² Lyrae", "Lyra", "M4IIvar", 736.2, 910.3),
    ArStarDef(281.0949, 39.6127, 4.59, "ε² Lyrae", "Lyra", "A8Vn", 155.5, 28.9),
    ArStarDef(281.0848, 39.6701, 4.67, "ε¹ Lyrae", "Lyra", "F1V", 162.3, 29.2),
    ArStarDef(281.1931, 37.6051, 4.34, "ζ¹ Lyrae", "Lyra", "Am", 156.1, 36.6),
    ArStarDef(289.0921, 38.1337, 4.35, "θ Lyrae", "Lyra", "K0II", 832.0, 1032.0),
    ArStarDef(274.9655, 36.0645, 4.33, "κ Lyrae", "Lyra", "K2IIIvar", 251.7, 96.1),
    ArStarDef(285.0034, 32.1455, 4.94, "λ Lyrae", "Lyra", "K3III", 1105.6, 1058.0),
    ArStarDef(312.492, -33.7797, 4.89, "α Microscopii", "Microscopium", "G8III", 378.4, 129.7),
    ArStarDef(315.3228, -32.2578, 4.67, "γ Microscopii", "Microscopium", "G8III", 229.0, 58.2),
    ArStarDef(319.4845, -32.1725, 4.71, "ε Microscopii", "Microscopium", "A0V", 182.2, 35.5),
    ArStarDef(320.1901, -40.8095, 4.8, "θ¹ Microscopii", "Microscopium", "A2p", 197.2, 38.3),
    ArStarDef(98.2259, 7.333, 4.47, "13 Monocerotis", "Monoceros", "A0Ib", null, null),
    ArStarDef(100.2444, 9.8958, 4.66, "15 Monocerotis", "Monoceros", "O7", 918.7, 945.4),
    ArStarDef(101.8326, 8.0373, 4.77, "17 Monocerotis", "Monoceros", "K4III", 492.7, 245.7),
    ArStarDef(101.9652, 2.4122, 4.48, "18 Monocerotis", "Monoceros", "K0III", 368.1, 179.1),
    ArStarDef(105.7282, -4.2392, 4.99, "19 Monocerotis", "Monoceros", "B1V", 1217.0, 1223.0),
    ArStarDef(107.557, -4.2371, 4.91, "20 Monocerotis", "Monoceros", "K0III", 202.8, 36.6),
    ArStarDef(119.934, -3.6796, 4.93, "27 Monocerotis", "Monoceros", "K2III", 274.8, 65.9),
    ArStarDef(120.3056, -1.3926, 4.69, "28 Monocerotis", "Monoceros", "K4III", 449.9, 220.4),
    ArStarDef(90.4601, -10.5979, 4.92, "3 Monocerotis", "Monoceros", "B5III", 784.0, 542.0),
    ArStarDef(115.3118, -9.5511, 3.94, "α Monocerotis", "Monoceros", "K0III", 147.8, 47.5),
    ArStarDef(97.2045, -7.0331, 3.76, "β Monocerotis", "Monoceros", "B3Ve", 676.7, 1175.0),
    ArStarDef(93.7139, -6.2748, 3.99, "γ Monocerotis", "Monoceros", "K3III", 497.9, 514.8),
    ArStarDef(107.9661, -0.4928, 4.15, "δ Monocerotis", "Monoceros", "A2V", 384.2, 264.2),
    ArStarDef(95.942, 4.5929, 4.39, "ε Monocerotis", "Monoceros", "A5IV", 122.3, 21.5),
    ArStarDef(122.1485, -2.9838, 4.36, "ζ Monocerotis", "Monoceros", "G2Ib", 1058.9, 1655.0),
    ArStarDef(177.4859, -70.2258, 4.98, "HR 4538", "Musca", "G5Ib", 948.1, 749.5),
    ArStarDef(177.9636, -65.2059, 4.89, "HR 4549", "Musca", "B4V", 362.4, 119.0),
    ArStarDef(199.3043, -66.7834, 4.86, "HR 5002", "Musca", "K2Ib/II", 1194.7, 1329.0),
    ArStarDef(189.2961, -69.1356, 2.69, "α Muscae", "Musca", "B2IV-V", 315.4, 683.6),
    ArStarDef(191.5702, -68.1081, 3.04, "β Muscae", "Musca", "B2V", 341.5, 580.8),
    ArStarDef(188.117, -72.133, 3.84, "γ Muscae", "Musca", "B5V", 324.9, 251.4),
    ArStarDef(195.5664, -71.5489, 3.61, "δ Muscae", "Musca", "K2III", 90.9, 24.3),
    ArStarDef(184.3938, -67.9607, 4.06, "ε Muscae", "Musca", "M5III", 301.4, 176.8),
    ArStarDef(198.8124, -67.8946, 4.79, "η Muscae", "Musca", "B8V", 382.8, 145.6),
    ArStarDef(176.4021, -66.7288, 3.63, "λ Muscae", "Musca", "A7III", 127.2, 46.8),
    ArStarDef(177.0604, -66.8149, 4.75, "μ Muscae", "Musca", "K4III", 429.7, 190.4),
    ArStarDef(244.9603, -50.1555, 4.01, "γ² Normae", "Norma", "G8III", 128.8, 33.8),
    ArStarDef(244.2539, -50.0681, 4.97, "γ¹ Normae", "Norma", "F9Ia", 1469.2, 1816.0),
    ArStarDef(241.6226, -45.1732, 4.73, "δ Normae", "Norma", "Am", 122.3, 15.7),
    ArStarDef(246.796, -47.5548, 4.46, "ε Normae", "Norma", "B4V", 530.3, 378.8),
    ArStarDef(240.8037, -49.2297, 4.65, "η Normae", "Norma", "G8III", 219.5, 54.5),
    ArStarDef(240.884, -57.7751, 4.63, "ι¹ Normae", "Norma", "A7IV", 128.5, 19.0),
    ArStarDef(243.3697, -54.6305, 4.95, "κ Normae", "Norma", "G4III", 428.0, 157.0),
    ArStarDef(248.5209, -44.0453, 4.86, "μ Normae", "Norma", "B0Ia", null, null),
    ArStarDef(341.5154, -81.3816, 4.13, "β Octantis", "Octans", "A9IV/V", 149.3, 40.7),
    ArStarDef(216.732, -83.6679, 4.31, "δ Octantis", "Octans", "K2III", 299.0, 138.2),
    ArStarDef(0.3992, -77.0657, 4.78, "θ Octantis", "Octans", "K2III", 217.1, 47.3),
    ArStarDef(325.3688, -77.39, 3.73, "ν Octantis", "Octans", "K0III", 69.1, 12.6),
    ArStarDef(252.4584, -10.783, 4.64, "20 Ophiuchi", "Ophiuchus", "F7IV", 104.3, 12.4),
    ArStarDef(255.265, -4.2226, 4.82, "30 Ophiuchi", "Ophiuchus", "K4III", 405.2, 158.6),
    ArStarDef(259.1529, -0.4453, 4.72, "41 Ophiuchi", "Ophiuchus", "K2III", 205.8, 44.9),
    ArStarDef(261.5926, -24.1753, 4.16, "44 Ophiuchi", "Ophiuchus", "A3IV:m", 83.2, 12.3),
    ArStarDef(261.8386, -29.867, 4.28, "45 Ophiuchi", "Ophiuchus", "F3III", 111.6, 19.8),
    ArStarDef(262.854, -23.9626, 4.78, "51 Ophiuchi", "Ophiuchus", "A0V", 405.7, 165.0),
    ArStarDef(265.8575, -21.6832, 4.86, "58 Ophiuchi", "Ophiuchus", "F6/F7V", 57.6, 3.09),
    ArStarDef(270.0658, 4.3686, 4.79, "66 Ophiuchi", "Ophiuchus", "B2Ve", 651.0, 421.1),
    ArStarDef(270.1613, 2.9316, 3.93, "67 Ophiuchi", "Ophiuchus", "B5Ib", 1230.8, 3324.0),
    ArStarDef(270.4383, 1.3051, 4.42, "68 Ophiuchi", "Ophiuchus", "A2Vn", 292.5, 119.6),
    ArStarDef(271.3637, 2.5001, 4.03, "70 Ophiuchi", "Ophiuchus", "K0V SB", 16.6, 0.55),
    ArStarDef(271.8265, 8.7339, 4.64, "71 Ophiuchi", "Ophiuchus", "G8III-IV", 272.7, 84.8),
    ArStarDef(271.8374, 9.5638, 3.71, "72 Ophiuchi", "Ophiuchus", "A4IVs", 86.9, 20.3),
    ArStarDef(275.2169, 3.3772, 4.85, "74 Ophiuchi", "Ophiuchus", "G8III", 260.5, 63.8),
    ArStarDef(265.8681, 4.5673, 2.76, "Cebalrai", "Ophiuchus", "K2III", 81.8, 43.2),
    ArStarDef(258.8375, -26.6028, 4.33, "Guniibuu", "Ophiuchus", "K2:III:", 19.4, 0.57),
    ArStarDef(250.3933, -17.7422, 4.91, "HR 6196", "Ophiuchus", "G8II/III", 412.3, 151.2),
    ArStarDef(261.6578, -5.0866, 4.53, "HR 6493", "Ophiuchus", "F3V", 98.1, 12.1),
    ArStarDef(247.7284, 1.9839, 3.82, "Marfik", "Ophiuchus", "A2V", 173.1, 72.8),
    ArStarDef(263.7336, 12.56, 2.08, "Rasalhague", "Ophiuchus", "A5III", 48.6, 28.4),
    ArStarDef(257.5945, -15.7249, 2.43, "Sabik", "Ophiuchus", "A2.5Va", 88.4, 68.2),
    ArStarDef(244.5804, -4.6925, 3.23, "Yed Posterior", "Ophiuchus", "G8III", 106.4, 47.4),
    ArStarDef(243.5864, -3.6943, 2.73, "Yed Prior", "Ophiuchus", "M1III", 171.1, 193.9),
    ArStarDef(266.9732, 2.7073, 3.75, "γ Ophiuchi", "Ophiuchus", "A0V", 102.8, 27.4),
    ArStarDef(249.2897, -10.5671, 2.54, "ζ Ophiuchi", "Ophiuchus", "O9.5V", 366.1, 1058.0),
    ArStarDef(260.5024, -24.9995, 3.27, "θ Ophiuchi", "Ophiuchus", "B2IV", 436.0, 765.6),
    ArStarDef(253.502, 10.1654, 4.39, "ι Ophiuchi", "Ophiuchus", "B8V", 245.2, 86.4),
    ArStarDef(254.4171, 9.375, 3.19, "κ Ophiuchi", "Ophiuchus", "K2IIIvar", 91.5, 36.3),
    ArStarDef(264.4613, -8.1188, 4.58, "μ Ophiuchi", "Ophiuchus", "B8II-IIIMNp", 755.0, 687.4),
    ArStarDef(269.7566, -9.7736, 3.32, "ν Ophiuchi", "Ophiuchus", "K0III", 150.7, 87.4),
    ArStarDef(260.2515, -21.1129, 4.39, "ξ Ophiuchi", "Ophiuchus", "F2/F3V", 56.6, 4.6),
    ArStarDef(246.3963, -23.4472, 4.57, "ρ Ophiuchi", "Ophiuchus", "B2V", 361.2, 158.8),
    ArStarDef(261.6287, 4.1404, 4.34, "σ Ophiuchi", "Ophiuchus", "K3IIvar", 901.0, 1220.0),
    ArStarDef(270.7705, -8.1803, 4.77, "τ Ophiuchi", "Ophiuchus", "F5V+", 167.4, 28.4),
    ArStarDef(246.9508, -8.3717, 4.62, "υ Ophiuchi", "Ophiuchus", "A3m", 133.6, 20.7),
    ArStarDef(247.7849, -16.6127, 4.29, "φ Ophiuchi", "Ophiuchus", "G8/K0III", 243.6, 93.4),
    ArStarDef(246.756, -18.4563, 4.22, "χ Ophiuchi", "Ophiuchus", "B2Vne", 525.2, 463.4),
    ArStarDef(246.0258, -20.0373, 4.48, "ψ Ophiuchi", "Ophiuchus", "K0III", 199.5, 52.6),
    ArStarDef(248.0342, -21.4664, 4.45, "ω Ophiuchi", "Ophiuchus", "Ap", 168.6, 38.7),
    ArStarDef(76.1423, 15.4041, 4.65, "11 Orionis", "Orion", "A0p Si", 365.2, 150.8),
    ArStarDef(77.4248, 15.5972, 4.81, "15 Orionis", "Orion", "F2IV", 538.2, 282.6),
    ArStarDef(80.4406, -0.3825, 4.72, "22 Orionis", "Orion", "B2IV-V", 929.2, 914.5),
    ArStarDef(80.7083, 3.5445, 4.99, "23 Orionis", "Orion", "B1V", 1553.1, 1993.0),
    ArStarDef(80.9868, -7.8081, 4.13, "29 Orionis", "Orion", "G8III", 157.3, 45.2),
    ArStarDef(82.4333, -1.0922, 4.71, "31 Orionis", "Orion", "K5III", 508.0, 275.9),
    ArStarDef(82.696, 5.9481, 4.2, "32 Orionis", "Orion", "B5V", 302.8, 156.9),
    ArStarDef(83.8465, -4.8384, 4.58, "42 Orionis", "Orion", "B2III", 883.9, 941.9),
    ArStarDef(84.7212, -7.2128, 4.77, "49 Orionis", "Orion", "A4V", 145.5, 21.4),
    ArStarDef(85.6193, 1.4746, 4.9, "51 Orionis", "Orion", "K1III", 293.6, 77.3),
    ArStarDef(88.1102, 1.8551, 4.76, "56 Orionis", "Orion", "K2IIvar", 1259.3, 1620.0),
    ArStarDef(93.0137, 16.1304, 4.95, "69 Orionis", "Orion", "B5Vn", 528.6, 239.7),
    ArStarDef(72.653, 8.9002, 4.35, "HR 1544", "Orion", "A1Vn", 224.5, 75.1),
    ArStarDef(72.8015, 5.6051, 3.68, "HR 1552", "Orion", "B2III SB", 1052.1, 3056.0),
    ArStarDef(73.5629, 2.4407, 3.71, "HR 1567", "Orion", "B2III SB", 1342.2, 4839.0),
    ArStarDef(73.7239, 10.1508, 4.64, "HR 1570", "Orion", "A0V", 116.3, 15.4),
    ArStarDef(74.6371, 1.714, 4.47, "HR 1601", "Orion", "K2IIvar", 945.4, 1192.0),
    ArStarDef(83.7612, -6.002, 4.78, "HR 1887", "Orion", "B0.5V", 1614.6, 2613.0),
    ArStarDef(85.2113, -1.1288, 4.95, "HR 1952", "Orion", "B2IV-V", 898.5, 691.8),
    ArStarDef(90.014, -3.0743, 4.53, "HR 2113", "Orion", "K2IIIvar", 420.8, 223.5),
    ArStarDef(94.9983, -2.9445, 4.91, "HR 2275", "Orion", "M1III", 464.6, 192.0),
    ArStarDef(83.8583, -5.9099, 2.75, "Hatysa", "Orion", "O9III", 2329.7, 35286.0),
    ArStarDef(83.7845, 9.9342, 3.39, "Meissa", "Orion", "O", 1098.2, 4349.0),
    ArStarDef(72.46, 6.9613, 3.19, "Tabit", "Orion", "F6V", 26.3, 3.0),
    ArStarDef(81.1192, -2.3971, 3.35, "η Orionis", "Orion", "B1V + B2", 976.5, 3568.0),
    ArStarDef(83.8159, -5.3873, 4.98, "θ¹ Orionis", "Orion", "O7", null, null),
    ArStarDef(90.5958, 9.6473, 4.12, "μ Orionis", "Orion", "Am", 154.9, 44.2),
    ArStarDef(91.893, 14.7685, 4.42, "ν Orionis", "Orion", "B3IV", 516.1, 371.9),
    ArStarDef(92.985, 14.2088, 4.45, "ξ Orionis", "Orion", "B3IV", 607.4, 501.2),
    ArStarDef(74.0928, 13.5145, 4.06, "ο² Orionis", "Orion", "K2III", 185.9, 67.3),
    ArStarDef(73.1332, 14.2506, 4.71, "ο¹ Orionis", "Orion", "M3Sv", 651.0, 453.3),
    ArStarDef(78.3228, 2.8613, 4.46, "ρ Orionis", "Orion", "K3III", 350.0, 164.9),
    ArStarDef(84.6865, -2.6001, 3.77, "σ Orionis", "Orion", "O9.5V", 1072.9, 2927.0),
    ArStarDef(79.4016, -6.8444, 3.59, "τ Orionis", "Orion", "B5III", 494.2, 732.5),
    ArStarDef(82.9827, -7.3015, 4.62, "υ Orionis", "Orion", "B0V", 2861.0, 9506.0),
    ArStarDef(84.2266, 9.2907, 4.09, "φ² Orionis", "Orion", "G8III-IV", 117.5, 26.1),
    ArStarDef(83.7052, 9.4896, 4.39, "φ¹ Orionis", "Orion", "B0IV", 1087.2, 1697.0),
    ArStarDef(90.9799, 20.1385, 4.64, "χ² Orionis", "Orion", "B2Iavar", 1802.0, 3705.0),
    ArStarDef(88.5958, 20.2762, 4.39, "χ¹ Orionis", "Orion", "G0V", 28.3, 1.15),
    ArStarDef(81.7093, 3.0957, 4.59, "ψ² Orionis", "Orion", "B2IV", 1136.4, 1543.0),
    ArStarDef(81.1868, 1.8464, 4.89, "ψ¹ Orionis", "Orion", "B1V:pe", 1038.7, 977.2),
    ArStarDef(84.7964, 4.1215, 4.5, "ω Orionis", "Orion", "B3IIIe", 1382.0, 2477.0),
    ArStarDef(281.362, -64.8713, 4.78, "HR 7012", "Pavo", "A7V", 93.1, 8.69),
    ArStarDef(300.4364, -59.3759, 4.95, "HR 7625", "Pavo", "M6III", 475.4, 193.7),
    ArStarDef(306.4119, -56.7351, 1.94, "Peacock", "Pavo", "B2IV", 178.8, 438.5),
    ArStarDef(311.2397, -66.2032, 3.42, "β Pavonis", "Pavo", "A5IV", 135.1, 64.0),
    ArStarDef(321.6106, -65.3662, 4.21, "γ Pavonis", "Pavo", "F6V", 30.2, 1.55),
    ArStarDef(302.1774, -66.1821, 3.55, "δ Pavonis", "Pavo", "G5IV-Vvar", 19.9, 1.24),
    ArStarDef(300.1477, -72.9105, 3.97, "ε Pavonis", "Pavo", "A0V", 105.1, 23.3),
    ArStarDef(280.7589, -71.4281, 4.01, "ζ Pavonis", "Pavo", "K2III", 218.5, 97.3),
    ArStarDef(266.4333, -64.7239, 3.61, "η Pavonis", "Pavo", "K1III", 352.2, 365.4),
    ArStarDef(284.2377, -67.2335, 4.4, "κ Pavonis", "Pavo", "F5Ib-II:", 500.2, 356.1),
    ArStarDef(283.0543, -62.1876, 4.22, "λ Pavonis", "Pavo", "B2II-III", 1430.5, 3436.0),
    ArStarDef(277.8434, -62.2783, 4.63, "ν Pavonis", "Pavo", "B8III", 439.0, 221.8),
    ArStarDef(275.8068, -61.4939, 4.35, "ξ Pavonis", "Pavo", "M1III SB", 468.6, 327.2),
    ArStarDef(272.145, -63.6686, 4.33, "π Pavonis", "Pavo", "Am", 130.0, 25.6),
    ArStarDef(309.397, -61.5299, 4.86, "ρ Pavonis", "Pavo", "Fm delta Del", 189.6, 33.5),
    ArStarDef(308.895, -60.5817, 4.75, "φ¹ Pavonis", "Pavo", "F1III", 90.6, 8.47),
    ArStarDef(320.5217, 19.8045, 4.08, "1 Pegasi", "Pegasus", "K1III", 155.8, 46.4),
    ArStarDef(322.4871, 23.6388, 4.52, "2 Pegasi", "Pegasus", "M1III", 393.9, 197.7),
    ArStarDef(335.3795, 12.2052, 4.82, "31 Pegasi", "Pegasus", "B2IV-V", 1622.7, 2544.0),
    ArStarDef(335.3306, 28.3305, 4.78, "32 Pegasi", "Pegasus", "B9III", 695.4, 484.8),
    ArStarDef(336.9647, 4.6957, 4.78, "35 Pegasi", "Pegasus", "K0III", 148.3, 22.1),
    ArStarDef(346.7511, 9.4095, 4.54, "55 Pegasi", "Pegasus", "M2III", 328.8, 135.1),
    ArStarDef(346.7781, 25.4683, 4.76, "56 Pegasi", "Pegasus", "K0IIp", 591.9, 357.8),
    ArStarDef(352.2887, 12.7606, 4.54, "70 Pegasi", "Pegasus", "G8III", 174.9, 38.3),
    ArStarDef(353.4883, 31.3253, 4.97, "72 Pegasi", "Pegasus", "K4III", 549.1, 253.7),
    ArStarDef(355.9978, 29.3615, 4.93, "78 Pegasi", "Pegasus", "K0III", 224.3, 43.9),
    ArStarDef(326.1279, 17.35, 4.34, "9 Pegasi", "Pegasus", "G5Ib", 926.6, 1291.0),
    ArStarDef(351.3449, 23.4041, 4.42, "Alkarab", "Pegasus", "F8IV", 170.4, 40.6),
    ArStarDef(332.5499, 6.1979, 3.52, "Biham", "Pegasus", "A2V", 92.3, 27.3),
    ArStarDef(326.0465, 9.875, 2.38, "Enif", "Pegasus", "K2Ibvar", 689.5, 4349.0),
    ArStarDef(332.4969, 33.1782, 4.28, "HR 8454", "Pegasus", "F5III", 263.0, 110.0),
    ArStarDef(340.3655, 10.8314, 3.41, "Homam", "Pegasus", "B8.5V", 204.4, 147.9),
    ArStarDef(340.7506, 30.2212, 2.93, "Matar", "Pegasus", "G2II-III", 214.3, 253.0),
    ArStarDef(342.5008, 24.6016, 3.51, "Sadalbari", "Pegasus", "M2III", 106.1, 36.3),
    ArStarDef(350.1593, 23.7403, 4.58, "Salm", "Pegasus", "A5V", 161.7, 31.5),
    ArStarDef(331.7527, 25.3451, 3.77, "ι Pegasi", "Pegasus", "F5V", 38.2, 3.72),
    ArStarDef(326.1614, 25.645, 4.14, "κ Pegasi", "Pegasus", "F5IV", 111.6, 22.5),
    ArStarDef(341.6328, 23.5657, 3.97, "λ Pegasi", "Pegasus", "G8II-III", 365.2, 282.1),
    ArStarDef(331.4198, 5.0585, 4.86, "ν Pegasi", "Pegasus", "K4III", 271.6, 68.7),
    ArStarDef(341.6732, 12.1729, 4.2, "ξ Pegasi", "Pegasus", "F7V", 53.2, 4.84),
    ArStarDef(340.4392, 29.3076, 4.8, "ο Pegasi", "Pegasus", "A1IV", 298.7, 87.8),
    ArStarDef(343.807, 8.8162, 4.91, "ρ Pegasi", "Pegasus", "A1V", 312.1, 86.6),
    ArStarDef(3.6507, 20.2067, 4.79, "χ Pegasi", "Pegasus", "M2III", 368.1, 134.6),
    ArStarDef(359.4397, 25.1414, 4.63, "ψ Pegasi", "Pegasus", "M3III", 476.1, 261.1),
    ArStarDef(40.5622, 40.1939, 4.91, "12 Persei", "Perseus", "F9V", 78.9, 5.54),
    ArStarDef(42.6459, 38.3186, 4.22, "16 Persei", "Perseus", "F2III", 120.8, 24.5),
    ArStarDef(42.8785, 35.0597, 4.56, "17 Persei", "Perseus", "K5III", 467.3, 268.2),
    ArStarDef(44.7653, 35.1831, 4.94, "24 Persei", "Perseus", "K2III", 368.1, 117.3),
    ArStarDef(50.3607, 43.3297, 4.96, "32 Persei", "Perseus", "A3V", 150.6, 19.3),
    ArStarDef(52.3418, 49.5089, 4.67, "34 Persei", "Perseus", "B3V", 539.1, 322.4),
    ArStarDef(30.5754, 54.4875, 4.99, "4 Persei", "Perseus", "B8III", 728.0, 438.1),
    ArStarDef(55.5944, 33.965, 4.97, "40 Persei", "Perseus", "B0.5V", 1055.5, 937.6),
    ArStarDef(62.1654, 47.7125, 3.96, "48 Persei", "Perseus", "B3Ve", 476.8, 485.3),
    ArStarDef(63.7221, 40.4837, 4.67, "52 Persei", "Perseus", "G5II comp", 950.9, 1004.0),
    ArStarDef(65.3882, 46.4989, 4.8, "53 Persei", "Perseus", "B4IV", 507.2, 253.3),
    ArStarDef(65.1027, 34.5667, 4.93, "54 Persei", "Perseus", "G8III", 218.3, 41.6),
    ArStarDef(69.1726, 41.2648, 4.25, "58 Persei", "Perseus", "G8II comp", 797.4, 1038.0),
    ArStarDef(47.0422, 40.9556, 2.09, "Algol", "Perseus", "B8V", 89.9, 96.6),
    ArStarDef(56.0797, 32.2882, 3.84, "Atik", "Perseus", "B1III", 1120.8, 2995.0),
    ArStarDef(52.0128, 49.0629, 4.99, "HR 1034", "Perseus", "B5V", 524.4, 227.2),
    ArStarDef(64.5608, 50.2955, 4.6, "HR 1324", "Perseus", "A2V", 313.6, 116.4),
    ArStarDef(72.4777, 37.4883, 4.89, "HR 1533", "Perseus", "K4II", 503.3, 229.5),
    ArStarDef(46.3851, 56.7057, 4.77, "HR 918", "Perseus", "K0II-III", 211.1, 45.1),
    ArStarDef(49.6826, 34.2227, 4.85, "HR 991", "Perseus", "K2II", 1177.5, 1304.0),
    ArStarDef(59.7412, 35.791, 3.98, "Menkib", "Perseus", "O7.5Iab:", 1244.9, 3245.0),
    ArStarDef(42.6742, 55.8955, 3.77, "Miram", "Perseus", "K3Ib comp SB", 879.1, 1964.0),
    ArStarDef(51.0807, 49.8612, 1.79, "Mirfak", "Perseus", "F5Ib", 506.5, 4040.0),
    ArStarDef(47.3739, 44.8575, 3.79, "Misam", "Perseus", "K0III", 112.7, 31.7),
    ArStarDef(46.1991, 53.5064, 2.91, "γ Persei", "Perseus", "G8III+", 243.2, 332.0),
    ArStarDef(55.7312, 47.7876, 3.01, "δ Persei", "Perseus", "B5III SB", 516.1, 1363.0),
    ArStarDef(59.4635, 40.0102, 2.9, "ε Persei", "Perseus", "B0.5V", 638.3, 2308.0),
    ArStarDef(58.533, 31.8836, 2.84, "ζ Persei", "Perseus", "B1Ib", 751.5, 3382.0),
    ArStarDef(41.0495, 49.2284, 4.1, "θ Persei", "Perseus", "F7V", 36.3, 2.47),
    ArStarDef(47.2651, 49.6133, 4.05, "ι Persei", "Perseus", "G0V", 34.4, 2.32),
    ArStarDef(61.646, 50.3513, 4.25, "λ Persei", "Perseus", "A0IVn", 421.9, 290.8),
    ArStarDef(63.7244, 48.4093, 4.12, "μ Persei", "Perseus", "G0Ib", 901.0, 1494.0),
    ArStarDef(56.2985, 42.5785, 3.77, "ν Persei", "Perseus", "F5IIvar", 556.6, 787.8),
    ArStarDef(44.6903, 39.6627, 4.68, "π Persei", "Perseus", "A2Vn", 309.7, 105.5),
    ArStarDef(46.294, 38.8403, 3.32, "ρ Persei", "Perseus", "M3IIIvar", 307.7, 364.1),
    ArStarDef(52.6437, 47.9952, 4.36, "σ Persei", "Perseus", "K3III", 359.6, 190.9),
    ArStarDef(43.5644, 52.7625, 3.93, "τ Persei", "Perseus", "G4III", 254.2, 141.8),
    ArStarDef(25.9151, 50.6887, 4.01, "φ Persei", "Perseus", "B2Vpe", 718.4, 1052.0),
    ArStarDef(54.1224, 48.1926, 4.32, "ψ Persei", "Perseus", "B5Ve", 583.5, 521.4),
    ArStarDef(47.8224, 39.6116, 4.61, "ω Persei", "Perseus", "K1III", 288.1, 97.4),
    ArStarDef(6.5708, -42.306, 2.4, "Ankaa", "Phoenix", "K0III", 84.7, 64.4),
    ArStarDef(29.2919, -47.3853, 4.82, "HR 574", "Phoenix", "G8III", 248.2, 59.5),
    ArStarDef(354.4624, -45.4924, 4.74, "HR 8959", "Phoenix", "A2V", 200.2, 41.7),
    ArStarDef(17.0961, -55.2458, 3.94, "Wurren", "Phoenix", "B6V + B0V", 298.7, 193.9),
    ArStarDef(16.5211, -46.7184, 3.32, "β Phoenicis", "Phoenix", "G8IIIvar", null, null),
    ArStarDef(22.0914, -43.3182, 3.41, "γ Phoenicis", "Phoenix", "K5II-III", 233.6, 193.4),
    ArStarDef(22.8128, -49.0727, 3.93, "δ Phoenicis", "Phoenix", "K0III-IV", 142.1, 44.3),
    ArStarDef(2.3525, -45.7474, 3.88, "ε Phoenicis", "Phoenix", "K0III", 144.2, 47.8),
    ArStarDef(10.8385, -57.4631, 4.36, "η Phoenicis", "Phoenix", "A0IV", 246.3, 89.6),
    ArStarDef(353.769, -42.6151, 4.69, "ι Phoenicis", "Phoenix", "A2V", 248.8, 67.4),
    ArStarDef(6.5507, -43.6798, 3.93, "κ Phoenicis", "Phoenix", "A7V", 77.7, 13.2),
    ArStarDef(7.8539, -48.8035, 4.76, "λ¹ Phoenicis", "Phoenix", "A0V", 172.8, 30.5),
    ArStarDef(10.3315, -46.085, 4.59, "μ Phoenicis", "Phoenix", "G8III", 245.8, 72.2),
    ArStarDef(18.7956, -45.5317, 4.97, "ν Phoenicis", "Phoenix", "F8V", 49.3, 2.05),
    ArStarDef(28.4115, -46.3027, 4.39, "ψ Phoenicis", "Phoenix", "M4III SB", 341.9, 167.8),
    ArStarDef(102.0479, -61.9414, 3.24, "α Pictoris", "Pictor", "A7IV", 96.6, 38.6),
    ArStarDef(86.8212, -51.0665, 3.85, "β Pictoris", "Pictor", "A3V", 63.4, 9.49),
    ArStarDef(87.4568, -56.1667, 4.5, "γ Pictoris", "Pictor", "K1III", 176.8, 40.6),
    ArStarDef(92.5746, -54.9686, 4.72, "δ Pictoris", "Pictor", "B0.5IV", 1299.4, 1790.0),
    ArStarDef(356.598, 3.4868, 4.95, "19 Piscium", "Pisces", "C5II", 898.5, 691.8),
    ArStarDef(359.6682, -3.556, 4.88, "27 Piscium", "Pisces", "G9III", 234.5, 50.3),
    ArStarDef(0.4901, -6.0141, 4.37, "30 Piscium", "Pisces", "M3III", 432.0, 272.9),
    ArStarDef(1.3339, -5.7076, 4.61, "33 Piscium", "Pisces", "K1III", 128.8, 19.5),
    ArStarDef(22.8709, 15.3458, 3.62, "Alpherg", "Pisces", "G8III", 349.6, 356.8),
    ArStarDef(30.5118, 2.7638, 3.82, "Alrescha", "Pisces", "A2", 150.6, 55.1),
    ArStarDef(345.9692, 3.82, 4.48, "Fumalsamakah", "Pisces", "B6Ve", 408.2, 220.2),
    ArStarDef(26.3485, 9.1577, 4.26, "Torcular", "Pisces", "K0III", 279.5, 126.5),
    ArStarDef(349.2914, 3.2823, 3.7, "γ Piscium", "Pisces", "G7III", 138.0, 51.6),
    ArStarDef(12.1706, 7.5851, 4.44, "δ Piscium", "Pisces", "K5III", 311.2, 132.8),
    ArStarDef(15.7359, 7.8901, 4.27, "ε Piscium", "Pisces", "K0III", 181.8, 53.0),
    ArStarDef(351.9921, 6.379, 4.27, "θ Piscium", "Pisces", "K1III", 148.5, 35.4),
    ArStarDef(354.9877, 5.6263, 4.13, "ι Piscium", "Pisces", "F7V", 44.7, 3.65),
    ArStarDef(351.7331, 1.2556, 4.95, "κ Piscium", "Pisces", "A0p", 153.5, 20.2),
    ArStarDef(355.5117, 1.78, 4.49, "λ Piscium", "Pisces", "A7V", 106.6, 14.9),
    ArStarDef(22.5463, 6.1438, 4.84, "μ Piscium", "Pisces", "K4III", 304.0, 87.7),
    ArStarDef(25.3579, 5.4876, 4.45, "ν Piscium", "Pisces", "K3III", 363.2, 179.3),
    ArStarDef(28.389, 3.1875, 4.61, "ξ Piscium", "Pisces", "K0III SB", 179.1, 37.6),
    ArStarDef(17.9151, 30.0896, 4.51, "τ Piscium", "Pisces", "K0III-IV", 168.8, 36.6),
    ArStarDef(19.8666, 27.2641, 4.74, "υ Piscium", "Pisces", "A3V", 308.0, 98.7),
    ArStarDef(18.4373, 24.5837, 4.67, "φ Piscium", "Pisces", "K0III", 446.2, 220.8),
    ArStarDef(17.8634, 21.0346, 4.66, "χ Piscium", "Pisces", "K0III", 383.7, 164.9),
    ArStarDef(359.8279, 6.8633, 4.03, "ω Piscium", "Pisces", "F4IV", 104.3, 21.8),
    ArStarDef(337.8764, -32.3461, 4.29, "β Piscis Austrini", "Piscis Austrinus", "A1V", 142.8, 32.1),
    ArStarDef(343.1314, -32.8755, 4.46, "γ Piscis Austrini", "Piscis Austrinus", "A0III", 215.4, 62.5),
    ArStarDef(343.9871, -32.5396, 4.2, "δ Piscis Austrini", "Piscis Austrinus", "G8III", 154.1, 40.6),
    ArStarDef(340.1639, -27.0436, 4.18, "ε Piscis Austrini", "Piscis Austrinus", "B8V", 486.8, 413.0),
    ArStarDef(326.2367, -33.0258, 4.35, "ι Piscis Austrini", "Piscis Austrinus", "B9.5V", 204.2, 62.1),
    ArStarDef(332.0958, -32.9885, 4.5, "μ Piscis Austrini", "Piscis Austrinus", "A2V", 135.8, 23.9),
    ArStarDef(332.5364, -32.5484, 4.94, "τ Piscis Austrini", "Piscis Austrinus", "F6V", 59.6, 3.08),
    ArStarDef(332.1081, -34.0438, 4.99, "υ Piscis Austrini", "Piscis Austrinus", "K4III", 424.1, 148.6),
    ArStarDef(115.8849, -28.4109, 4.63, "1 Puppis", "Puppis", "K5III", 772.9, 687.4),
    ArStarDef(119.2148, -22.8801, 4.2, "11 Puppis", "Puppis", "F7/F8II", 521.8, 466.0),
    ArStarDef(122.2568, -19.245, 4.4, "16 Puppis", "Puppis", "B5V", 465.3, 307.9),
    ArStarDef(122.8179, -12.927, 4.72, "19 Puppis", "Puppis", "K0III", 176.7, 33.1),
    ArStarDef(123.3332, -15.7882, 4.99, "20 Puppis", "Puppis", "G5Ib/II", 869.7, 625.2),
    ArStarDef(115.9519, -28.9548, 3.94, "3 Puppis", "Puppis", "A2Iab", null, null),
    ArStarDef(117.3236, -24.8598, 3.34, "Azmidi", "Puppis", "G6Ia", 1199.1, 5430.0),
    ArStarDef(102.7181, -34.3673, 4.99, "HR 2549", "Puppis", "K2/K3III", 815.4, 549.5),
    ArStarDef(104.0666, -48.7211, 4.94, "HR 2608", "Puppis", "M1III", 860.6, 640.9),
    ArStarDef(105.9734, -49.5839, 4.92, "HR 2672", "Puppis", "A4IV", 197.6, 34.4),
    ArStarDef(107.2128, -39.6557, 4.83, "HR 2702", "Puppis", "B3IV/V", 728.0, 507.7),
    ArStarDef(108.1402, -46.7593, 4.49, "HR 2740", "Puppis", "F0IV", 69.9, 6.4),
    ArStarDef(108.3057, -45.1827, 4.87, "HR 2746", "Puppis", "Ap", 184.4, 31.4),
    ArStarDef(108.3846, -44.6397, 4.42, "HR 2748", "Puppis", "M5e", 208.9, 61.0),
    ArStarDef(108.6589, -48.2719, 4.75, "HR 2762", "Puppis", "B8/B9V", 376.6, 146.2),
    ArStarDef(109.5767, -36.734, 4.65, "HR 2787", "Puppis", "B2V+", 803.3, 729.1),
    ArStarDef(112.4642, -23.0243, 4.85, "HR 2874", "Puppis", "A6Ib/II", 3106.2, 9070.0),
    ArStarDef(112.6775, -30.9623, 4.65, "HR 2881", "Puppis", "G2Ib", 1503.0, 2554.0),
    ArStarDef(113.4498, -14.5239, 4.82, "HR 2902", "Puppis", "A4Ia", 1538.5, 2287.0),
    ArStarDef(113.5133, -22.2961, 4.44, "HR 2906", "Puppis", "F6V", 82.5, 9.33),
    ArStarDef(113.8454, -28.3693, 4.65, "HR 2922", "Puppis", "B8V", 221.6, 55.5),
    ArStarDef(114.3421, -34.9685, 4.53, "HR 2937", "Puppis", "B8IV/V", 360.4, 164.0),
    ArStarDef(114.5752, -25.3648, 4.69, "HR 2944", "Puppis", "B8IV", 618.9, 417.3),
    ArStarDef(114.7078, -26.8038, 3.8, "HR 2948", "Puppis", "B5IV", 346.6, 297.0),
    ArStarDef(115.0967, -15.2639, 4.98, "HR 2959", "Puppis", "K3III", 695.4, 403.3),
    ArStarDef(114.8639, -38.308, 4.84, "HR 2961", "Puppis", "B3V", 555.6, 293.0),
    ArStarDef(116.3137, -37.9686, 3.62, "HR 3017", "Puppis", "K4III", 1132.5, 3743.0),
    ArStarDef(117.0841, -47.0777, 4.69, "HR 3046", "Puppis", "K0III", 232.3, 58.8),
    ArStarDef(117.3096, -46.3732, 4.1, "HR 3055", "Puppis", "B0III", 1647.3, 5091.0),
    ArStarDef(118.0543, -40.5758, 3.71, "HR 3080", "Puppis", "G5III", 352.6, 333.9),
    ArStarDef(118.161, -38.8628, 4.49, "HR 3084", "Puppis", "B2V", 648.4, 550.6),
    ArStarDef(118.2652, -49.613, 4.63, "HR 3089", "Puppis", "B1.5Vp", 758.5, 662.5),
    ArStarDef(118.3257, -48.1029, 4.22, "HR 3090", "Puppis", "B0.5Ib", 1655.6, 4605.0),
    ArStarDef(119.4171, -30.3346, 4.76, "HR 3113", "Puppis", "A7III", 1212.5, 1501.0),
    ArStarDef(119.5602, -49.2449, 4.47, "HR 3129", "Puppis", "B1Vp + B2", 959.3, 1228.0),
    ArStarDef(119.9669, -18.3992, 4.61, "HR 3131", "Puppis", "A1V", 241.2, 68.2),
    ArStarDef(122.8396, -39.6185, 4.44, "HR 3225", "Puppis", "K4III", 1698.7, 3955.0),
    ArStarDef(122.8579, -42.9873, 4.73, "HR 3226", "Puppis", "A7Ib", null, null),
    ArStarDef(123.373, -35.8995, 4.78, "HR 3237", "Puppis", "B2ne", 929.2, 865.4),
    ArStarDef(123.5121, -40.3479, 4.42, "HR 3243", "Puppis", "K1II/III", 298.4, 124.4),
    ArStarDef(124.6389, -36.6593, 4.44, "HR 3270", "Puppis", "A4m", 93.4, 12.0),
    ArStarDef(125.346, -33.0544, 4.83, "HR 3282", "Puppis", "K2/K3III", 1006.7, 970.1),
    ArStarDef(120.8961, -40.0031, 2.21, "Naos", "Puppis", "O5IAf", 1083.6, 12555.0),
    ArStarDef(121.8861, -24.3043, 2.83, "Tureis", "Puppis", "F2mF5IIp", 63.5, 24.4),
    ArStarDef(99.4403, -43.1959, 3.17, "ν Puppis", "Puppis", "B8III SB", 371.5, 609.8),
    ArStarDef(117.0215, -25.9372, 4.4, "ο Puppis", "Puppis", "B1IV:nne", 1418.1, 2860.0),
    ArStarDef(109.2857, -37.0975, 2.71, "π Puppis", "Puppis", "K3Ib", 807.3, 4397.0),
    ArStarDef(112.3077, -43.3014, 3.25, "σ Puppis", "Puppis", "K5III SB", 193.7, 153.9),
    ArStarDef(102.484, -50.6146, 2.94, "τ Puppis", "Puppis", "K0III", 182.0, 180.8),
    ArStarDef(130.8981, -33.1864, 3.68, "α Pyxidis", "Pyxis", "B1.5III", 879.1, 2134.0),
    ArStarDef(130.0256, -35.3084, 3.97, "β Pyxidis", "Pyxis", "G5II/III", 416.0, 365.8),
    ArStarDef(132.6331, -27.7098, 4.02, "γ Pyxidis", "Pyxis", "K3III", 207.3, 86.8),
    ArStarDef(133.8815, -27.6819, 4.87, "δ Pyxidis", "Pyxis", "A3IV", 247.3, 56.4),
    ArStarDef(129.927, -29.5611, 4.86, "ζ Pyxidis", "Pyxis", "G5III", 244.3, 55.6),
    ArStarDef(140.3733, -25.9654, 4.71, "θ Pyxidis", "Pyxis", "M0III", 502.6, 270.1),
    ArStarDef(137.012, -25.8585, 4.62, "κ Pyxidis", "Pyxis", "K4/K5III", 560.4, 364.8),
    ArStarDef(140.8011, -28.8339, 4.71, "λ Pyxidis", "Pyxis", "G8III", 192.1, 39.4),
    ArStarDef(63.6061, -62.4739, 3.33, "α Reticuli", "Reticulum", "G7III", 161.6, 99.5),
    ArStarDef(56.0489, -64.8069, 3.84, "β Reticuli", "Reticulum", "K0IV SB", 97.4, 22.6),
    ArStarDef(60.2242, -62.1593, 4.48, "γ Reticuli", "Reticulum", "M4III", 469.3, 291.1),
    ArStarDef(59.6864, -61.4002, 4.56, "δ Reticuli", "Reticulum", "M2III", 526.1, 339.8),
    ArStarDef(64.1211, -59.3022, 4.44, "ε Reticuli", "Reticulum", "K2IV", 59.5, 4.85),
    ArStarDef(60.3255, -61.0788, 4.97, "ι Reticuli", "Reticulum", "K4III", 319.1, 85.7),
    ArStarDef(52.3434, -62.9375, 4.71, "κ Reticuli", "Reticulum", "F5IV-V", 70.7, 5.35),
    ArStarDef(295.0241, 18.0139, 4.39, "Sham", "Sagitta", "G0II", 425.2, 259.7),
    ArStarDef(295.2622, 17.476, 4.39, "β Sagittae", "Sagitta", "G8II", 439.6, 277.5),
    ArStarDef(299.6893, 19.4921, 3.51, "γ Sagittae", "Sagitta", "K5III", 258.4, 215.8),
    ArStarDef(296.8469, 18.5343, 3.68, "δ Sagittae", "Sagitta", "M2II + B6", 594.1, 974.5),
    ArStarDef(272.9305, -23.7012, 4.96, "11 Sagittarii", "Sagittarius", "K0III", 256.0, 55.7),
    ArStarDef(276.3377, -20.5417, 4.81, "21 Sagittarii", "Sagittarius", "A1/A2V", 410.3, 164.1),
    ArStarDef(266.8901, -27.8308, 4.53, "3 Sagittarii", "Sagittarius", "F7II", 985.4, 1226.0),
    ArStarDef(269.9481, -23.8161, 4.74, "4 Sagittarii", "Sagittarius", "B9V", 415.5, 179.6),
    ArStarDef(289.4087, -18.9529, 4.88, "43 Sagittarii", "Sagittarius", "K0III", 481.8, 212.2),
    ArStarDef(294.1768, -24.8836, 4.59, "52 Sagittarii", "Sagittarius", "B8/B9V", 189.6, 42.9),
    ArStarDef(296.5906, -19.7611, 4.87, "56 Sagittarii", "Sagittarius", "K0III", 207.6, 39.8),
    ArStarDef(299.2368, -27.1699, 4.54, "59 Sagittarii", "Sagittarius", "K3III", 832.0, 866.2),
    ArStarDef(299.7383, -26.1958, 4.84, "60 Sagittarii", "Sagittarius", "G8II/III", 313.3, 93.2),
    ArStarDef(300.6645, -27.7098, 4.43, "62 Sagittarii", "Sagittarius", "M4III", 448.6, 278.5),
    ArStarDef(283.5424, -22.7448, 4.86, "Ainalrami", "Sagittarius", "K1II", 1124.7, 1178.0),
    ArStarDef(287.441, -21.0236, 2.88, "Albaldah", "Sagittarius", "F2II/III", 509.6, 1498.0),
    ArStarDef(290.8046, -44.7998, 4.27, "Arkab Posterior", "Sagittarius", "F2III", 134.2, 28.9),
    ArStarDef(290.6595, -44.459, 3.96, "Arkab Prior", "Sagittarius", "B9V", 313.6, 209.9),
    ArStarDef(269.772, -30.253, 5.0, "HR 6693", "Sagittarius", "K5/M0III", 1012.9, 840.2),
    ArStarDef(272.0207, -28.4571, 4.55, "HR 6766", "Sagittarius", "K0IIICNpvar", 339.0, 142.4),
    ArStarDef(274.5133, -27.0426, 4.66, "HR 6842", "Sagittarius", "K3III", 762.0, 650.4),
    ArStarDef(281.0807, -35.642, 4.86, "HR 7029", "Sagittarius", "B2V", 466.6, 202.9),
    ArStarDef(283.7797, -22.6713, 5.0, "HR 7120", "Sagittarius", "K1Ib/II", 273.9, 61.4),
    ArStarDef(284.4325, -21.1067, 3.52, "HR 7150", "Sagittarius", "G8/K0II/III", 365.2, 427.0),
    ArStarDef(300.8894, -37.9407, 4.77, "HR 7652", "Sagittarius", "K4III", 366.5, 135.9),
    ArStarDef(301.0816, -32.0563, 4.99, "HR 7659", "Sagittarius", "K1III/IV", 290.7, 69.8),
    ArStarDef(273.4409, -21.0588, 3.84, "Polis", "Sagittarius", "B2III:", null, null),
    ArStarDef(290.9715, -40.6159, 3.96, "Rukbat", "Sagittarius", "B8V", 181.8, 70.5),
    ArStarDef(298.9598, -26.2995, 4.7, "Terebellum", "Sagittarius", "G3/G5III", 84.8, 7.76),
    ArStarDef(271.2551, -29.5801, 4.66, "γ¹ Sagittarii", "Sagittarius", "G0Ib/II", 869.7, 847.2),
    ArStarDef(274.4069, -36.7617, 3.1, "η Sagittarii", "Sagittarius", "M2III", 145.9, 100.4),
    ArStarDef(299.9341, -35.2763, 4.37, "θ¹ Sagittarii", "Sagittarius", "B2.5IV", 518.5, 393.4),
    ArStarDef(298.8154, -41.8683, 4.12, "ι Sagittarii", "Sagittarius", "K0III", 181.8, 60.9),
    ArStarDef(286.1707, -21.7415, 3.76, "ο Sagittarii", "Sagittarius", "K0III", 142.1, 51.8),
    ArStarDef(290.4182, -17.8472, 3.92, "ρ¹ Sagittarii", "Sagittarius", "F0III/IV", 127.0, 35.7),
    ArStarDef(290.4318, -15.955, 4.52, "υ Sagittarii", "Sagittarius", "F2p", 1782.3, 4048.0),
    ArStarDef(288.8851, -25.2567, 4.86, "ψ Sagittarii", "Sagittarius", "K0/K1III+", 298.4, 82.9),
    ArStarDef(237.7448, -25.7513, 4.63, "1 Scorpii", "Scorpius", "B1.5Vn", 494.9, 282.1),
    ArStarDef(243.0759, -27.9264, 4.58, "13 Scorpii", "Scorpius", "B2V", 478.9, 276.4),
    ArStarDef(238.403, -25.3271, 4.59, "2 Scorpii", "Scorpius", "B2.5Vn", 502.6, 301.7),
    ArStarDef(247.552, -25.1152, 4.79, "22 Scorpii", "Scorpius", "B3V", 413.4, 169.8),
    ArStarDef(241.3593, -19.8055, 2.56, "Acrab", "Scorpius", "B0.5V", 404.2, 1266.0),
    ArStarDef(267.4645, -37.0433, 3.19, "Fuyue", "Scorpius", "K0/K1III", 125.8, 68.7),
    ArStarDef(241.0916, -11.3746, 4.84, "Graffias", "Scorpius", "F6 IV-V", 79.4, 5.98),
    ArStarDef(240.8359, -25.8652, 4.96, "HR 5969", "Scorpius", "K3III", 207.6, 36.6),
    ArStarDef(244.5746, -28.614, 4.8, "HR 6070", "Scorpius", "A0V:", 134.7, 17.8),
    ArStarDef(247.8456, -34.7044, 4.24, "HR 6143", "Scorpius", "B2III-IV", 554.7, 507.2),
    ArStarDef(249.0936, -35.2553, 4.18, "HR 6166", "Scorpius", "K5III", 342.6, 204.6),
    ArStarDef(256.2056, -34.1229, 4.83, "HR 6334", "Scorpius", "B2Iab", null, null),
    ArStarDef(264.1368, -38.6353, 4.26, "HR 6546", "Scorpius", "G8/K0III/IV", 165.8, 44.5),
    ArStarDef(267.2937, -31.7032, 4.79, "HR 6628", "Scorpius", "B8Ib/II", 556.6, 307.9),
    ArStarDef(269.1976, -44.3422, 4.85, "HR 6675", "Scorpius", "K2III", 289.9, 79.0),
    ArStarDef(269.4492, -41.7163, 4.88, "HR 6682", "Scorpius", "M0III", 451.7, 186.6),
    ArStarDef(239.2212, -29.2141, 3.87, "Iklil", "Scorpius", "B2IV/V", 472.0, 516.7),
    ArStarDef(252.5412, -34.2932, 2.29, "Larawag", "Scorpius", "K2IIIb", 63.7, 40.3),
    ArStarDef(253.0839, -38.0175, 3.56, "Pipirima", "Scorpius", "B2IV", 474.1, 693.1),
    ArStarDef(252.9676, -38.0474, 3.0, "Xamidimura", "Scorpius", "B1.5IV + B", 501.0, 1297.0),
    ArStarDef(253.646, -42.3613, 3.62, "ζ² Scorpii", "Scorpius", "K4III", 132.3, 51.1),
    ArStarDef(253.4989, -42.362, 4.7, "ζ¹ Scorpii", "Scorpius", "B1Iae", 2568.2, 7119.0),
    ArStarDef(258.0383, -43.2392, 3.32, "η Scorpii", "Scorpius", "F3p", 73.5, 20.8),
    ArStarDef(267.5463, -40.0904, 4.78, "ι² Scorpii", "Scorpius", "A6Ib", 2548.1, 6510.0),
    ArStarDef(266.8962, -40.127, 2.99, "ι¹ Scorpii", "Scorpius", "F3Ia", 1929.9, 19427.0),
    ArStarDef(245.1591, -24.1693, 4.55, "ο Scorpii", "Scorpius", "A4II/III", 879.1, 957.6),
    ArStarDef(243.0, -10.0643, 4.93, "ψ Scorpii", "Scorpius", "A3IV", 155.6, 21.1),
    ArStarDef(241.8514, -20.8688, 4.31, "ω² Scorpii", "Scorpius", "G6/G8III", 290.7, 130.6),
    ArStarDef(241.7018, -20.6692, 3.93, "ω¹ Scorpii", "Scorpius", "B1V", 471.3, 487.1),
    ArStarDef(14.6515, -29.3574, 4.3, "α Sculptoris", "Sculptor", "B7IIIp", 776.6, 941.0),
    ArStarDef(353.2427, -37.8183, 4.38, "β Sculptoris", "Sculptor", "B9.5IVMNpe", 174.0, 43.9),
    ArStarDef(349.706, -32.532, 4.41, "γ Sculptoris", "Sculptor", "K1III", 182.2, 46.8),
    ArStarDef(357.2314, -28.1303, 4.59, "δ Sculptoris", "Sculptor", "A0V", 137.4, 22.6),
    ArStarDef(6.9821, -33.0072, 4.86, "η Sculptoris", "Sculptor", "M2/M3III", 451.7, 190.0),
    ArStarDef(278.8018, -8.2441, 3.85, "α Scuti", "Scutum", "K2III", 199.1, 93.6),
    ArStarDef(281.7936, -4.7479, 4.22, "β Scuti", "Scutum", "G5II", 916.2, 1410.0),
    ArStarDef(277.2994, -14.5658, 4.67, "γ Scuti", "Scutum", "A1IV/V", 319.4, 113.2),
    ArStarDef(280.5684, -9.0525, 4.7, "δ Scuti", "Scutum", "F2IIIp d Del", 202.5, 44.3),
    ArStarDef(280.8802, -8.2752, 4.88, "ε Scuti", "Scutum", "G8II", 538.2, 265.0),
    ArStarDef(275.9149, -8.9344, 4.66, "ζ Scuti", "Scutum", "K0III", 206.7, 47.8),
    ArStarDef(284.2653, -5.8463, 4.83, "η Scuti", "Scutum", "K1III", 202.3, 39.2),
    ArStarDef(284.0549, 4.2036, 4.62, "Alya", "Serpens", "A5V", 154.6, 27.8),
    ArStarDef(237.1849, 18.1416, 4.09, "Gudja", "Serpens", "M1III", 381.9, 276.2),
    ArStarDef(236.067, 6.4256, 2.63, "Unukalhai", "Serpens", "K2III", 74.0, 39.7),
    ArStarDef(236.5469, 15.4218, 3.65, "β Serpentis", "Serpens", "A3V", 155.1, 68.3),
    ArStarDef(239.1132, 15.6616, 3.85, "γ Serpentis", "Serpens", "F6V", 36.7, 3.18),
    ArStarDef(233.7006, 10.5389, 3.8, "δ Serpentis", "Serpens", "F0IV", 228.1, 128.6),
    ArStarDef(237.704, 4.4777, 3.71, "ε Serpentis", "Serpens", "A2m", 70.4, 13.3),
    ArStarDef(270.1209, -3.6903, 4.62, "ζ Serpentis", "Serpens", "F3V", 76.8, 6.85),
    ArStarDef(275.3275, -2.8988, 3.23, "η Serpentis", "Serpens", "K0III-IV", 60.5, 15.3),
    ArStarDef(235.3877, 19.6704, 4.51, "ι Serpentis", "Serpens", "A1V", 190.1, 46.4),
    ArStarDef(236.6109, 7.3531, 4.42, "λ Serpentis", "Serpens", "G0Vvar", 39.5, 2.18),
    ArStarDef(237.405, -3.4302, 3.54, "μ Serpentis", "Serpens", "A0V", 169.6, 90.4),
    ArStarDef(260.2069, -12.8469, 4.32, "ν Serpentis", "Serpens", "A0/A1V", 203.2, 63.3),
    ArStarDef(264.3967, -15.3986, 3.54, "ξ Serpentis", "Serpens", "F0IIIp", 105.3, 34.8),
    ArStarDef(265.3536, -12.8753, 4.24, "ο Serpentis", "Serpens", "A2Va", 173.2, 49.5),
    ArStarDef(240.5737, 22.8045, 4.82, "π Serpentis", "Serpens", "A3V", 179.0, 31.0),
    ArStarDef(237.8163, 20.9779, 4.74, "ρ Serpentis", "Serpens", "K5III", 374.9, 146.2),
    ArStarDef(245.5181, 1.029, 4.82, "σ Serpentis", "Serpens", "F0V", 88.9, 7.64),
    ArStarDef(151.9845, -0.3716, 4.48, "α Sextantis", "Sextans", "A0III", 283.4, 106.2),
    ArStarDef(54.2183, 0.4017, 4.29, "10 Tauri", "Taurus", "F9V", 45.5, 3.27),
    ArStarDef(76.8625, 18.6451, 4.91, "104 Tauri", "Taurus", "G4V", 50.3, 2.25),
    ArStarDef(79.8192, 22.0965, 4.96, "109 Tauri", "Taurus", "G8III", 247.3, 52.0),
    ArStarDef(81.1061, 17.3835, 5.0, "111 Tauri", "Taurus", "F8V SB", 46.9, 1.8),
    ArStarDef(81.9087, 21.937, 4.88, "114 Tauri", "Taurus", "B2.5IV", 624.8, 357.1),
    ArStarDef(83.0531, 18.5942, 4.32, "119 Tauri", "Taurus", "M2Ib", 1792.1, 4920.0),
    ArStarDef(85.3238, 16.5341, 4.84, "126 Tauri", "Taurus", "B3IV", 635.8, 383.4),
    ArStarDef(87.254, 24.5675, 4.88, "132 Tauri", "Taurus", "G8IIIvar", 363.6, 120.9),
    ArStarDef(87.3872, 12.6513, 4.89, "134 Tauri", "Taurus", "B9IV", 248.8, 56.1),
    ArStarDef(88.3319, 27.6123, 4.56, "136 Tauri", "Taurus", "A0V", 423.0, 219.8),
    ArStarDef(89.4986, 25.9539, 4.81, "139 Tauri", "Taurus", "B1Ib", 1553.1, 2353.0),
    ArStarDef(61.1738, 22.0819, 4.36, "37 Tauri", "Taurus", "K0III", 187.1, 51.7),
    ArStarDef(63.4849, 9.2638, 4.84, "47 Tauri", "Taurus", "G5III", 331.8, 104.4),
    ArStarDef(52.7182, 12.9367, 4.14, "5 Tauri", "Taurus", "K0II-III", 342.2, 211.8),
    ArStarDef(66.5864, 15.6183, 4.48, "71 Tauri", "Taurus", "F0V", 160.1, 33.9),
    ArStarDef(67.1099, 16.3597, 4.96, "75 Tauri", "Taurus", "K2IIIvar", 186.7, 29.6),
    ArStarDef(68.9136, 10.1608, 4.25, "88 Tauri", "Taurus", "A5m", 156.2, 39.8),
    ArStarDef(69.5394, 12.5108, 4.27, "90 Tauri", "Taurus", "A6V", 153.6, 37.8),
    ArStarDef(56.8712, 24.1051, 2.85, "Alcyone", "Taurus", "B7III", 403.2, 963.8),
    ArStarDef(57.2906, 24.0534, 3.62, "Atlas", "Taurus", "B8III", 382.4, 426.6),
    ArStarDef(67.1656, 15.8709, 3.4, "Chamukuy", "Taurus", "A7III", 150.4, 80.8),
    ArStarDef(56.2189, 24.1133, 3.72, "Electra", "Taurus", "B6III", 404.7, 435.7),
    ArStarDef(67.6401, 16.194, 4.78, "HR 1427", "Taurus", "A6IV", 140.9, 19.9),
    ArStarDef(56.4567, 24.3677, 3.87, "Maia", "Taurus", "B8III", 383.3, 340.4),
    ArStarDef(56.5816, 23.9484, 4.14, "Merope", "Taurus", "B6IV", 380.1, 261.3),
    ArStarDef(65.7337, 17.5425, 3.77, "Secunda Hyadum", "Taurus", "G8III", 155.6, 61.5),
    ArStarDef(56.3021, 24.4673, 4.3, "Taygeta", "Taurus", "B6V", 409.2, 261.3),
    ArStarDef(66.024, 17.4441, 4.8, "δ² Tauri", "Taurus", "A7V", 161.4, 25.6),
    ArStarDef(66.3724, 17.9279, 4.3, "δ³ Tauri", "Taurus", "A2IV", 148.5, 34.4),
    ArStarDef(67.1437, 15.9622, 3.84, "θ¹ Tauri", "Taurus", "G7III", 154.4, 56.8),
    ArStarDef(75.7739, 21.59, 4.62, "ι Tauri", "Taurus", "A7V", 172.8, 34.7),
    ArStarDef(66.3423, 22.2939, 4.21, "κ¹ Tauri", "Taurus", "A7IV-V", 153.9, 40.1),
    ArStarDef(60.1701, 12.4903, 3.41, "λ Tauri", "Taurus", "B3V + A", 483.9, 829.5),
    ArStarDef(63.8836, 8.8924, 4.27, "μ Tauri", "Taurus", "B3IV", 455.5, 332.7),
    ArStarDef(60.7891, 5.9893, 3.91, "ν Tauri", "Taurus", "A1V", 116.9, 30.6),
    ArStarDef(51.7923, 9.7327, 3.73, "ξ Tauri", "Taurus", "B9Vn", 209.1, 115.2),
    ArStarDef(51.2033, 9.0289, 3.61, "ο Tauri", "Taurus", "G8III", 291.0, 249.3),
    ArStarDef(66.6516, 14.7138, 4.69, "π Tauri", "Taurus", "G8III", 416.5, 189.0),
    ArStarDef(68.4621, 14.8444, 4.65, "ρ Tauri", "Taurus", "A8V", 158.3, 28.3),
    ArStarDef(69.8187, 15.918, 4.67, "σ² Tauri", "Taurus", "A5Vn", 155.5, 26.8),
    ArStarDef(70.5613, 22.9569, 4.27, "τ Tauri", "Taurus", "B3V", 398.2, 254.4),
    ArStarDef(66.5769, 22.8136, 4.28, "υ Tauri", "Taurus", "A8Vn", 153.8, 37.6),
    ArStarDef(65.0884, 27.3508, 4.97, "φ Tauri", "Taurus", "K1III", 321.0, 86.8),
    ArStarDef(64.3153, 20.5786, 4.93, "ω² Tauri", "Taurus", "A3m", 94.4, 7.78),
    ArStarDef(276.7434, -45.9685, 3.49, "α Telescopii", "Telescopium", "B3IV", 277.8, 254.0),
    ArStarDef(277.9393, -45.9148, 4.92, "δ¹ Telescopii", "Telescopium", "B6IV", 707.5, 441.0),
    ArStarDef(272.8074, -45.9544, 4.52, "ε Telescopii", "Telescopium", "G5III", 418.1, 222.8),
    ArStarDef(277.2076, -49.0706, 4.1, "ζ Telescopii", "Telescopium", "G8/K0III", 126.2, 29.9),
    ArStarDef(293.8041, -48.0992, 4.88, "ι Telescopii", "Telescopium", "G9III", 370.6, 125.7),
    ArStarDef(284.6157, -52.9386, 4.85, "λ Telescopii", "Telescopium", "A0V", 611.9, 351.9),
    ArStarDef(301.8465, -52.8808, 4.93, "ξ Telescopii", "Telescopium", "M1II", 1080.0, 1019.0),
    ArStarDef(33.0929, 30.3031, 4.94, "6 Trianguli", "Triangulum", "F5V comp SB", 290.7, 73.1),
    ArStarDef(28.2704, 29.5788, 3.42, "Mothallah", "Triangulum", "F6IV", 63.3, 14.1),
    ArStarDef(32.3859, 34.9873, 3.0, "β Trianguli", "Triangulum", "A5III", 126.9, 83.1),
    ArStarDef(34.3286, 33.8472, 4.03, "γ Trianguli", "Triangulum", "A1Vnn", 112.3, 25.2),
    ArStarDef(34.2629, 34.2242, 4.84, "δ Trianguli", "Triangulum", "G0V", 35.2, 1.17),
    ArStarDef(252.1662, -69.0277, 1.91, "Atria", "Triangulum Australe", "K2IIb-IIIa", 390.6, 2152.0),
    ArStarDef(238.7862, -63.4307, 2.83, "β Trianguli Australis", "Triangulum Australe", "F2III", 40.4, 9.84),
    ArStarDef(229.7277, -68.6795, 2.87, "γ Trianguli Australis", "Triangulum Australe", "A1V", 183.9, 196.8),
    ArStarDef(243.8595, -63.6857, 3.86, "δ Trianguli Australis", "Triangulum Australe", "G5II", 607.4, 863.0),
    ArStarDef(234.18, -66.317, 4.11, "ε Trianguli Australis", "Triangulum Australe", "K0III", 201.7, 75.6),
    ArStarDef(247.1163, -70.0844, 4.9, "ζ Trianguli Australis", "Triangulum Australe", "F9V", 39.5, 1.4),
    ArStarDef(334.6256, -60.2596, 2.87, "α Tucanae", "Tucana", "K3III", 199.7, 232.3),
    ArStarDef(7.8859, -62.9582, 4.36, "β¹ Tucanae", "Tucana", "B9V", 135.1, 26.9),
    ArStarDef(349.3575, -58.2357, 3.99, "γ Tucanae", "Tucana", "F1III", 75.2, 11.7),
    ArStarDef(336.833, -64.9664, 4.51, "δ Tucanae", "Tucana", "B8V", 250.9, 80.9),
    ArStarDef(359.9789, -65.5771, 4.49, "ε Tucanae", "Tucana", "B9IV", 373.2, 182.3),
    ArStarDef(5.0121, -64.8748, 4.23, "ζ Tucanae", "Tucana", "F9V", 28.0, 1.3),
    ArStarDef(359.3959, -64.2982, 5.0, "η Tucanae", "Tucana", "A1V", 154.7, 19.6),
    ArStarDef(18.9406, -68.8759, 4.25, "κ Tucanae", "Tucana", "F6IV", 68.3, 7.63),
    ArStarDef(338.2502, -61.9821, 4.91, "ν Tucanae", "Tucana", "M4III", 290.2, 74.9),
    ArStarDef(137.2179, 51.6046, 4.46, "15 Ursae Majoris", "Ursa Major", "Am", 94.0, 11.9),
    ArStarDef(139.0471, 54.0219, 4.8, "18 Ursae Majoris", "Ursa Major", "A5V", 116.9, 13.5),
    ArStarDef(142.8818, 63.0619, 3.65, "23 Ursae Majoris", "Ursa Major", "F0IV", 77.7, 17.1),
    ArStarDef(143.6205, 69.8303, 4.54, "24 Ursae Majoris", "Ursa Major", "G4III-IV", 104.1, 13.6),
    ArStarDef(143.7061, 52.0515, 4.47, "26 Ursae Majoris", "Ursa Major", "A2V", 262.2, 91.7),
    ArStarDef(157.6569, 55.9805, 4.82, "36 Ursae Majoris", "Ursa Major", "F8V", 41.7, 1.68),
    ArStarDef(169.783, 38.1856, 4.76, "55 Ursae Majoris", "Ursa Major", "A2V", 191.9, 37.6),
    ArStarDef(170.7066, 43.4827, 4.99, "56 Ursae Majoris", "Ursa Major", "G8II", 532.9, 234.6),
    ArStarDef(195.1819, 56.3663, 4.93, "78 Ursae Majoris", "Ursa Major", "F2V", 83.0, 6.01),
    ArStarDef(205.1845, 54.6816, 4.63, "83 Ursae Majoris", "Ursa Major", "M2IIIvar", 523.5, 315.6),
    ArStarDef(201.3062, 54.988, 3.99, "Alcor", "Ursa Major", "A5V SB", 81.7, 13.9),
    ArStarDef(135.9064, 47.1565, 3.57, "Alkaphrah", "Ursa Major", "A1Vn", 358.4, 392.6),
    ArStarDef(169.5468, 31.5288, 4.33, "Alula Australis", "Ursa Major", "G0 Ve", 34.0, 1.75),
    ArStarDef(169.6197, 33.0943, 3.49, "Alula Borealis", "Ursa Major", "K3III SB", 399.2, 524.3),
    ArStarDef(130.0536, 64.3279, 4.59, "HR 3403", "Ursa Major", "K2III", 256.0, 78.3),
    ArStarDef(156.0327, 65.5664, 4.94, "HR 4072", "Ursa Major", "A0sp", 339.4, 99.6),
    ArStarDef(158.308, 40.4256, 4.72, "HR 4132", "Ursa Major", "A7IV", 112.9, 13.5),
    ArStarDef(127.5665, 60.7182, 3.35, "Muscida", "Ursa Major", "G4II-III", 179.1, 120.0),
    ArStarDef(176.5127, 47.7794, 3.69, "Taiyangshou", "Ursa Major", "K0III", 183.6, 92.3),
    ArStarDef(134.8024, 48.0418, 3.12, "Talitha", "Ursa Major", "A7IV", 47.3, 10.4),
    ArStarDef(155.5823, 41.4995, 3.06, "Tania Australis", "Ursa Major", "M0III SB", 230.3, 259.4),
    ArStarDef(154.2743, 42.9144, 3.45, "Tania Borealis", "Ursa Major", "A2IV", 137.5, 64.5),
    ArStarDef(143.2157, 51.6773, 3.17, "θ Ursae Majoris", "Ursa Major", "F6IV", 44.0, 8.53),
    ArStarDef(135.6363, 67.6296, 4.74, "ρ Ursae Majoris", "Ursa Major", "M3III", 314.5, 102.9),
    ArStarDef(137.5981, 67.134, 4.8, "σ² Ursae Majoris", "Ursa Major", "F7IV-V", 66.5, 4.35),
    ArStarDef(137.7291, 63.5136, 4.67, "τ Ursae Majoris", "Ursa Major", "Am", 126.3, 17.7),
    ArStarDef(147.748, 59.0387, 3.78, "υ Ursae Majoris", "Ursa Major", "F0IV", 116.2, 34.0),
    ArStarDef(148.0265, 54.0643, 4.55, "φ Ursae Majoris", "Ursa Major", "A3IV", 508.8, 320.9),
    ArStarDef(167.4159, 44.4985, 3.0, "ψ Ursae Majoris", "Ursa Major", "K1III", 144.5, 107.8),
    ArStarDef(163.4947, 43.19, 4.66, "ω Ursae Majoris", "Ursa Major", "A1Vs", 246.3, 68.0),
    ArStarDef(212.2125, 77.5475, 4.8, "4 Ursae Minoris", "Ursa Minor", "K3III", 456.8, 205.5),
    ArStarDef(216.8814, 75.696, 4.25, "5 Ursae Minoris", "Ursa Minor", "K4III", 358.8, 210.3),
    ArStarDef(224.3961, 65.9325, 4.63, "HR 5589", "Ursa Minor", "M5III", 459.4, 243.0),
    ArStarDef(263.0538, 86.5865, 4.35, "Yildun", "Ursa Minor", "A1Vn", 172.1, 44.1),
    ArStarDef(251.4924, 82.0373, 4.21, "ε Ursae Minoris", "Ursa Minor", "G5IIIvar", 304.0, 156.6),
    ArStarDef(236.0145, 77.7945, 4.29, "ζ Ursae Minoris", "Ursa Minor", "A3Vn", 369.0, 214.4),
    ArStarDef(244.3769, 75.7553, 4.95, "η Ursae Minoris", "Ursa Minor", "F5V", 97.0, 8.06),
    ArStarDef(232.8543, 77.3494, 5.0, "θ Ursae Minoris", "Ursa Minor", "K5III", 856.1, 599.8),
    ArStarDef(131.1759, -54.7088, 1.93, "Alsephina", "Vela", "A1V", 80.6, 89.8),
    ArStarDef(125.6321, -48.4904, 4.79, "HR 3294", "Vela", "B1V", 1716.6, 2927.0),
    ArStarDef(129.411, -42.9891, 4.11, "HR 3426", "Vela", "A6II", 1822.1, 6172.0),
    ArStarDef(130.1565, -46.6487, 3.77, "HR 3445", "Vela", "F3Ia", null, null),
    ArStarDef(130.0733, -52.9219, 3.6, "HR 3447", "Vela", "B3IV", 493.4, 723.8),
    ArStarDef(130.3047, -47.3171, 4.74, "HR 3452", "Vela", "A5II", 2548.1, 6755.0),
    ArStarDef(130.6058, -53.114, 4.83, "HR 3467", "Vela", "B3IV", 484.6, 224.9),
    ArStarDef(131.0998, -42.6493, 4.05, "HR 3477", "Vela", "G5III", 228.9, 102.9),
    ArStarDef(131.5069, -46.0415, 3.87, "HR 3487", "Vela", "A1III", 1853.2, 7958.0),
    ArStarDef(132.4485, -45.3079, 4.94, "HR 3520", "Vela", "A2III", 1109.4, 1065.0),
    ArStarDef(134.0803, -52.7235, 4.68, "HR 3574", "Vela", "B5V", 353.4, 137.3),
    ArStarDef(135.0226, -41.2536, 4.45, "HR 3591", "Vela", "Fp", 210.4, 60.1),
    ArStarDef(136.0387, -47.0977, 3.75, "HR 3614", "Vela", "K2III", 299.5, 232.3),
    ArStarDef(137.7683, -44.8679, 4.99, "HR 3654", "Vela", "B5Ia", null, null),
    ArStarDef(138.903, -38.5699, 4.92, "HR 3682", "Vela", "K1III", 224.6, 44.5),
    ArStarDef(138.9378, -37.4131, 4.63, "HR 3684", "Vela", "F3/F5V", 164.6, 31.2),
    ArStarDef(142.8056, -57.0344, 3.16, "HR 3803", "Vela", "K5III", 238.9, 254.4),
    ArStarDef(144.2066, -49.355, 4.34, "HR 3836", "Vela", "A5V", 105.4, 16.7),
    ArStarDef(147.9195, -46.5476, 4.58, "HR 3912", "Vela", "G5Ib", 1055.5, 1343.0),
    ArStarDef(152.2344, -51.8113, 4.85, "HR 3990", "Vela", "B3IV", 1331.2, 1666.0),
    ArStarDef(153.6841, -42.1219, 3.85, "HR 4023", "Vela", "A2V", 101.4, 24.3),
    ArStarDef(154.9032, -55.0293, 4.59, "HR 4063", "Vela", "K3II", 1853.2, 4100.0),
    ArStarDef(155.2284, -56.0432, 4.5, "HR 4074", "Vela", "B3III", 1148.4, 1711.0),
    ArStarDef(155.5816, -41.65, 4.82, "HR 4080", "Vela", "K1IIIvar", 203.8, 40.1),
    ArStarDef(157.8416, -53.7155, 4.89, "HR 4134", "Vela", "F6V", 71.1, 4.58),
    ArStarDef(159.3258, -48.2256, 3.84, "HR 4167", "Vela", "A3m+", 87.5, 18.3),
    ArStarDef(159.8267, -55.6033, 4.29, "HR 4180", "Vela", "G2II", 840.6, 1113.0),
    ArStarDef(165.0386, -42.2259, 4.37, "HR 4293", "Vela", "A3IV", 196.2, 56.3),
    ArStarDef(140.5284, -55.0107, 2.47, "Markeb", "Vela", "B2IV", 572.2, 2757.0),
    ArStarDef(136.999, -43.4326, 2.23, "Suhail", "Vela", "K4Ib-II", 544.5, 3113.0),
    ArStarDef(122.3831, -47.3366, 1.75, "γ² Velorum", "Vela", "WC8 + O9I", 1117.0, 20380.0),
    ArStarDef(161.6923, -49.4203, 2.69, "μ Velorum", "Vela", "G5III SB", 117.2, 94.4),
    ArStarDef(149.2156, -54.5678, 3.52, "φ Velorum", "Vela", "B5Ib", 1591.0, 8098.0),
    ArStarDef(142.6751, -40.4668, 3.6, "ψ Velorum", "Vela", "F2IV", 61.4, 11.2),
    ArStarDef(221.5622, 1.8929, 3.73, "109 Virginis", "Virgo", "A0V", 134.5, 47.7),
    ArStarDef(225.7252, 2.0913, 4.39, "110 Virginis", "Virgo", "K0III", 195.4, 54.9),
    ArStarDef(185.0874, 3.3126, 4.97, "16 Virginis", "Virgo", "K1III", 308.0, 79.9),
    ArStarDef(199.6014, -18.3112, 4.74, "61 Virginis", "Virgo", "G5V", 27.9, 0.81),
    ArStarDef(201.8632, -15.9736, 4.76, "69 Virginis", "Virgo", "K1IIICN", 280.2, 80.2),
    ArStarDef(202.1076, 13.7788, 4.97, "70 Virginis", "Virgo", "G5V", 58.7, 2.9),
    ArStarDef(202.9912, -6.2558, 4.68, "74 Virginis", "Virgo", "M3III", 399.7, 175.7),
    ArStarDef(203.5331, 3.659, 4.92, "78 Virginis", "Virgo", "A1p SrCrEu", 184.8, 30.1),
    ArStarDef(207.4679, -18.1342, 4.96, "89 Virginis", "Virgo", "K0III", 244.3, 50.7),
    ArStarDef(217.0506, -2.228, 4.81, "Elgafar", "Virgo", "G2III", 118.3, 13.6),
    ArStarDef(212.7104, -16.302, 4.93, "HR 5301", "Virgo", "M1III", 460.7, 185.4),
    ArStarDef(213.0659, 2.4094, 4.99, "HR 5313", "Virgo", "B9p Si", 258.2, 55.1),
    ArStarDef(203.6733, -0.5958, 3.38, "Heze", "Virgo", "A3V", 74.1, 20.0),
    ArStarDef(213.2239, -10.2737, 4.18, "Kang", "Virgo", "K3III", 254.8, 113.1),
    ArStarDef(214.7775, -13.3711, 4.52, "Khambalia", "Virgo", "A1V", 186.5, 44.3),
    ArStarDef(214.0036, -6.0005, 4.07, "Syrma", "Virgo", "F7V", 72.5, 10.1),
    ArStarDef(197.4875, -5.539, 4.38, "θ Virginis", "Virgo", "A1V", 315.7, 144.4),
    ArStarDef(220.7651, -5.6582, 3.87, "μ Virginis", "Virgo", "F2III", 59.6, 8.23),
    ArStarDef(176.4648, 6.5294, 4.04, "ν Virginis", "Virgo", "M0III", 293.8, 171.1),
    ArStarDef(176.321, 8.2581, 4.84, "ξ Virginis", "Virgo", "A4V", 122.0, 14.1),
    ArStarDef(181.3023, 8.733, 4.12, "ο Virginis", "Virgo", "G8III", 163.2, 49.1),
    ArStarDef(180.2183, 6.6143, 4.65, "π Virginis", "Virgo", "A5V", 384.2, 166.7),
    ArStarDef(190.4711, 10.2356, 4.88, "ρ Virginis", "Virgo", "A0V", 118.3, 12.8),
    ArStarDef(199.4012, 5.4699, 4.78, "σ Virginis", "Virgo", "M2III", 675.3, 457.1),
    ArStarDef(210.4116, 1.5445, 4.23, "τ Virginis", "Virgo", "A3V", 224.9, 84.2),
    ArStarDef(189.8115, -7.9956, 4.66, "χ Virginis", "Virgo", "K2III", 293.6, 96.5),
    ArStarDef(193.5882, -9.539, 4.77, "ψ Virginis", "Virgo", "M3IIIvar", 544.5, 300.1),
    ArStarDef(135.6117, -66.3961, 4.0, "α Volantis", "Volans", "Am", 124.9, 32.1),
    ArStarDef(126.4343, -66.1369, 3.77, "β Volantis", "Volans", "K2IIIvar", 107.5, 29.4),
    ArStarDef(107.1868, -70.4989, 3.78, "γ² Volantis", "Volans", "G8IIIvar", 139.8, 49.2),
    ArStarDef(109.2076, -67.9572, 3.97, "δ Volantis", "Volans", "F6II", 737.9, 1151.0),
    ArStarDef(121.9826, -68.6171, 4.35, "ε Volantis", "Volans", "B6IV", 562.3, 471.2),
    ArStarDef(115.4551, -72.6061, 3.93, "ζ Volantis", "Volans", "K0III", 141.0, 43.6),
    ArStarDef(289.0543, 21.3904, 4.76, "1 Vulpeculae", "Vulpecula", "B4IV", 811.3, 672.4),
    ArStarDef(297.7671, 22.61, 4.9, "12 Vulpeculae", "Vulpecula", "B2.5V", 629.6, 355.8),
    ArStarDef(298.3654, 24.0796, 4.57, "13 Vulpeculae", "Vulpecula", "B9.5III", 334.5, 136.1),
    ArStarDef(300.2752, 27.7536, 4.66, "15 Vulpeculae", "Vulpecula", "A4III", 236.3, 62.6),
    ArStarDef(303.9422, 27.8142, 4.5, "23 Vulpeculae", "Vulpecula", "K3III", 338.7, 148.9),
    ArStarDef(309.6306, 21.2012, 4.81, "29 Vulpeculae", "Vulpecula", "A0V", 232.8, 52.9),
    ArStarDef(311.2188, 25.2706, 4.92, "30 Vulpeculae", "Vulpecula", "K2III", 324.9, 93.0),
    ArStarDef(313.032, 27.097, 4.56, "31 Vulpeculae", "Vulpecula", "G8III", 188.5, 43.7),
    ArStarDef(293.6454, 19.7734, 5.0, "9 Vulpeculae", "Vulpecula", "B8IIIn", 552.8, 250.3),
    ArStarDef(292.1764, 24.6649, 4.44, "Anser", "Vulpecula", "M0 comp", 297.3, 121.2),
    ArStarDef(303.8162, 25.592, 4.79, "HR 7739", "Vulpecula", "B3V", 991.4, 976.3),
)

/** As [AR_EXTRA_STARS] como [SkyChart.Star], prontas para a ficha de
 * detalhe ao tocar (ver [Picked.Star]): os campos que o catálogo não
 * traz ficam nulos e a ficha mostra "–", como nas estrelas do catálogo
 * sem valor conhecido. */
private val AR_EXTRA_CHART_STARS: List<SkyChart.Star> = AR_EXTRA_STARS.map { def ->
    SkyChart.Star(
        name = def.name,
        raDeg = def.raDeg,
        decDeg = def.decDeg,
        mag = def.mag,
        distanceLy = def.distanceLy,
        spectralType = def.spectralType,
        constellation = def.constellation,
        tempK = null,
        radiusSolar = null,
        luminositySolar = def.luminositySolar,
    )
}

/** Base da câmera em coordenadas do mundo (leste, norte, cima): direita
 * e cima da tela, e para onde a câmera aponta. */
private data class ArBasis(val right: FloatArray, val up: FloatArray, val forward: FloatArray)

/** Um objeto do catálogo com a sua direção fixa no mundo (leste, norte, cima). */
private data class ArObject(val vec: Vec, val item: ChartItem, val raDeg: Double, val decDeg: Double)

/** Um objeto projetado na tela, pronto para desenhar e para o toque. */
private data class ArPlaced(val x: Float, val y: Float, val item: ChartItem, val raDeg: Double, val decDeg: Double)

/** Um rótulo para desenhar, com a sua base e prioridade de descolisão. */
private data class ArLabelEntry(val placed: ArPlaced, val label: String, val baseline: Float, val priority: Int)

/**
 * Raio desenhado do marcador na RA (tamanho fixo, sem o zoomScale da
 * carta): o mesmo [markerRadius] da carta a zoomScale 1 — Sol 14 e Lua
 * 18, que a RA desenha maiores que a carta (11 e 14) para se lerem
 * sobre a imagem da câmera; estrela e constelação com o ×2 da carta
 * cheia. Serve para a base dos rótulos, que fica a 3,3 R do centro.
 */
private fun arMarkerRadius(item: ChartItem): Float = when (item.kind) {
    ChartKind.SUN -> 14f
    ChartKind.MOON -> 18f
    ChartKind.SHOWER -> 7f
    ChartKind.COMET, ChartKind.QUASAR -> 4f
    ChartKind.STAR, ChartKind.CONSTELLATION ->
        (((5.5 - item.mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f)) * 2f
    else -> 5f
}

/**
 * Raio de toque da RA (espelha [touchRadiusPxFor] da carta, com os
 * tamanhos desenhados da RA): o marcador da RA escala com a pinça
 * (scale(zoom) em [drawArMarker]), por isso o raio de toque tem de
 * escalar também — o raio da carta ([ChartItem.touchRadiusPx]) é
 * calculado com o zoomScale 0,6 do modelo de 150° e fica sempre nos
 * 28 px do piso, enquanto o marcador desenhado passa-o a partir de
 * zoom 2 (Lua 36 px, Sol 28 px, estrela brilhante com o brilho
 * 43 px). Mesma fórmula da carta: max(28, desenhado * 1,2). Na
 * estrela o "desenhado" inclui o brilho (×2,2), como na carta.
 */
private fun arTouchRadiusPx(item: ChartItem, zoom: Float): Float {
    val drawn = when (item.kind) {
        ChartKind.STAR -> arMarkerRadius(item) * 2.2f
        ChartKind.MOON -> 18f
        ChartKind.SUN -> 14f
        ChartKind.MESSIER -> 10f // anéis de brilho
        ChartKind.PLANET -> 8.1f // anéis de brilho
        ChartKind.BLACK_HOLE -> 12.5f // anéis
        ChartKind.COMET -> 14f // anéis da cabeça; a cauda não abre
        ChartKind.QUASAR -> 4f * 2.43f // anéis
        ChartKind.SATELLITE -> 5f
        ChartKind.SHOWER -> 7f
        ChartKind.PLANET_MOON -> 3.6f
        else -> 5f
    }
    return maxOf(28f, drawn * 1.2f * zoom)
}

/**
 * Base do rótulo de um objeto na RA, ABAIXO dele como na carta (a base
 * fica a 3,3 R + 11 px abaixo do centro; ref. 8187). O raio cresce com
 * o zoom da pinça — o marcador é desenhado escalado por ele — e os
 * 11 px crescem com o texto, que a RA amplia até 2×.
 */
private fun arLabelBaseline(p: ArPlaced, zoom: Float): Float =
    p.y + 3.3f * arMarkerRadius(p.item) * zoom + 11f * zoom.coerceAtMost(2f)

private data class Vec(val x: Double, val y: Double, val z: Double) {
    fun dot(o: FloatArray): Double = x * o[0] + y * o[1] + z * o[2]
}

/**
 * Orientação do aparelho para a RA: igual ao [SkyPointerSensors] da
 * bússola (vetor de rotação, fallback acelerômetro + magnetômetro), mas
 * devolve a base completa (direita/cima/frente da câmera) em vez de só
 * azimute/altitude do topo do aparelho — a projeção precisa do rolamento
 * também. A matriz é remapeada para a rotação atual da tela, para a
 * base valer em retrato e em paisagem.
 *
 * Norte verdadeiro: o vetor de rotação e o acelerômetro + magnetômetro
 * referenciam o norte MAGNÉTICO (o eixo Y do referencial do Android
 * aponta para o polo norte magnético), enquanto as posições dos objetos
 * (RA/Dec → alt/az) são em norte VERDADEIRO. Sem corrigir, os
 * marcadores ficam rodados da declinação magnética local — cerca de
 * −22° em São Paulo, um terço da largura da tela. A base é por isso
 * rodada de [declinationDeg] (leste positivo, como a devolve o
 * [GeomagneticField] e como o apontador já a aplica) para o norte
 * verdadeiro antes de ser entregue.
 */
private class ArOrientationSensor(context: Context, declinationDeg: Double = 0.0) : SensorEventListener {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVector = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    // Rotação da base do norte magnético para o norte verdadeiro, em
    // torno do eixo vertical (cima): um vetor (leste, norte, cima) com
    // azimute magnético A passa a azimute verdadeiro A + declinação.
    // x' = x·cos δ + y·sin δ; y' = −x·sin δ + y·cos δ; z' = z.
    private val cosDecl = cos(declinationDeg * PI / 180.0).toFloat()
    private val sinDecl = sin(declinationDeg * PI / 180.0).toFloat()

    /** True quando o aparelho tem sensores usáveis (vetor de rotação, ou acel. + magnetômetro). */
    val available: Boolean get() = rotationVector != null || (accelerometer != null && magnetometer != null)

    private var onBasis: ((ArBasis) -> Unit)? = null
    private val rotationMatrix = FloatArray(9)
    private val remapped = FloatArray(9)
    private val accelReading = FloatArray(3)
    private val magReading = FloatArray(3)
    private var haveAccel = false
    private var haveMag = false

    @Suppress("DEPRECATION")
    private val displayRotation: Int
        get() {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            return wm.defaultDisplay.rotation
        }

    /** Começa a ouvir; false quando o aparelho não tem sensores de orientação. */
    fun start(onBasis: (ArBasis) -> Unit): Boolean {
        if (!available) return false
        this.onBasis = onBasis
        if (rotationVector != null) {
            manager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
            manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }
        return true
    }

    fun stop() {
        onBasis = null
        manager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                emit()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                event.values.copyInto(accelReading)
                haveAccel = true
                emitFromAccelMag()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                event.values.copyInto(magReading)
                haveMag = true
                emitFromAccelMag()
            }
        }
    }

    private fun emitFromAccelMag() {
        if (!haveAccel || !haveMag) return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) emit()
    }

    private fun emit() {
        // Remapeia os eixos do aparelho para os eixos da tela na rotação
        // atual (tabela padrão do Android): depois do remapeamento a
        // coluna 0 é a direita da tela, a 1 é o cima da tela e a 2 sai
        // da tela em direção a quem segura o aparelho; a câmera traseira
        // aponta para o lado oposto (-coluna 2).
        val (xAxis, yAxis) = when (displayRotation) {
            Surface.ROTATION_0 -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            else -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        }
        if (!SensorManager.remapCoordinateSystem(rotationMatrix, xAxis, yAxis, remapped)) return
        // As colunas da matriz remapeada estão no referencial magnético
        // (leste, norte magnético, cima): roda-se cada uma para o norte
        // verdadeiro antes de entregar a base — sem isto os marcadores
        // ficavam rodados da declinação local (ver o KDoc da classe).
        fun toTrue(v: FloatArray): FloatArray = floatArrayOf(
            v[0] * cosDecl + v[1] * sinDecl,
            -v[0] * sinDecl + v[1] * cosDecl,
            v[2],
        )
        onBasis?.invoke(
            ArBasis(
                right = toTrue(floatArrayOf(remapped[0], remapped[3], remapped[6])),
                up = toTrue(floatArrayOf(remapped[1], remapped[4], remapped[7])),
                forward = toTrue(floatArrayOf(-remapped[2], -remapped[5], -remapped[8])),
            ),
        )
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}

/** Altitude/azimute → RA/Dec (inverso de [Astro.skyPosition]). */
private fun altAzToRaDec(altDeg: Double, azDeg: Double, latDeg: Double, lonDeg: Double, epochSec: Long): Pair<Double, Double> {
    val alt = altDeg * PI / 180.0
    val az = azDeg * PI / 180.0
    val lat = latDeg * PI / 180.0
    // asin fora de [-1, 1] dá NaN: o argumento é matematicamente ≤ 1,
    // mas o arredondamento pode passar um pouco de 1 perto do polo
    // celeste — e um NaN aqui envenenava o centro do modelo (a
    // distância angular NaN nunca passa no recentro, e o centro ficava
    // NaN até sair da RA). O mesmo guarda que angularDistDeg já usa.
    val dec = asin((sin(alt) * sin(lat) + cos(alt) * cos(lat) * cos(az)).coerceIn(-1.0, 1.0))
    // No polo celeste (cos(dec) ≈ 0) o ângulo horário não existe: o
    // centro fica no polo seja qual for o RA, por isso h = 0.
    val cosDec = cos(dec)
    if (kotlin.math.abs(cosDec) < 1e-12) {
        return norm360(gmstDeg(epochSec) + lonDeg) to dec * 180.0 / PI
    }
    val sinH = -sin(az) * cos(alt) / cosDec
    val cosH = (sin(alt) - sin(lat) * sin(dec)) / (cos(lat) * cosDec)
    val h = atan2(sinH, cosH)
    return norm360(gmstDeg(epochSec) + lonDeg - h * 180.0 / PI) to dec * 180.0 / PI
}

private const val AR_PERM_UNKNOWN = 0
private const val AR_PERM_GRANTED = 1
private const val AR_PERM_DENIED = 2

@Composable
internal fun SkyArScreen(
    forecast: Forecast,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var permState by remember {
        mutableStateOf(
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                AR_PERM_GRANTED
            } else {
                AR_PERM_UNKNOWN
            },
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permState = if (ok) AR_PERM_GRANTED else AR_PERM_DENIED
    }
    // Ao voltar dos Ajustes depois de conceder (ou revogar) a permissão
    // lá, a tela retoma (ON_RESUME) sem passar pelo launcher — sem esta
    // re-verificação, a porta de negação ficava presa em "negado" até o
    // usuário tocar outra vez em "Permitir câmera". Não toca no pedido
    // inicial (UNKNOWN): esse é resolvido pelo launcher.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && permState != AR_PERM_UNKNOWN) {
                permState = if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    AR_PERM_GRANTED
                } else {
                    AR_PERM_DENIED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Ao abrir, pede a permissão da câmera; sem ela, mostra a explicação
    // e a opção de tentar de novo — nunca crash.
    LaunchedEffect(Unit) {
        if (permState == AR_PERM_UNKNOWN) launcher.launch(Manifest.permission.CAMERA)
    }
    when (permState) {
        AR_PERM_GRANTED -> ArCameraView(forecast, onBack)
        AR_PERM_DENIED -> ArPermissionGate(
            onBack = onBack,
            onRetry = { launcher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                context.startActivity(
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
        )
        else -> Box(Modifier.fillMaxSize().background(Color.Black))
    }
}

@Composable
private fun ArPermissionGate(onBack: () -> Unit, onRetry: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        FilledTonalIconButton(
            onClick = onBack,
            // 13.8.112: FilledTonalIconButton não tem parâmetro border
            // neste Material3 — a borda de vidro vai no Modifier.
            modifier = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
            ),
        ) {
            Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back))
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.a5ar_camera_needed),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = Color.White,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.a5ar_camera_needed_body),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(24.dp))
        FilledTonalButton(
            onClick = onRetry,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
            ),
            border = glassBorderOr(null),
        ) { Text(stringResource(R.string.a5ar_allow_camera)) }
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(
            onClick = onOpenSettings,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
            ),
            border = glassBorderOr(null),
        ) { Text(stringResource(R.string.a5ar_open_settings)) }
    }
}

@Composable
private fun ArCameraView(
    forecast: Forecast,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val zone = forecast.zone
    val lat = forecast.latitude
    val lon = if (forecast.longitude.isNaN()) 0.0 else forecast.longitude
    val now0 = forecast.current.time

    // Tempo ao vivo (como na carta): o céu gira enquanto a RA está aberta.
    var liveNow by remember { mutableLongStateOf(now0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            liveNow = System.currentTimeMillis() / 1000
        }
    }
    val t = liveNow
    val date = remember(t, zone) { Instant.ofEpochSecond(t).atZone(zone).toLocalDate() }
    val settings = remember(context) { Prefs(context).settings }.value
    val fmt = remember(settings, zone) { Fmt(settings, zone) }
    // Milky Way window tonight, exactly as the chart computes it (the
    // detail needs it, see DetailView).
    val mwNight = remember(forecast) { Insights.milkyWay(forecast) }
    val mwNext = remember(forecast) { if (mwNight == null) Insights.milkyWayNext(forecast) else null }

    // Detail open over the camera: null shows only the camera, non-null
    // shows the same DetailView as the chart in a sheet over the preview.
    // Back (arrow or system) closes the detail and returns to the camera,
    // never to the chart.
    var picked by remember { mutableStateOf<Picked?>(null) }
    val detailScrollState = rememberScrollState()
    BackHandler(enabled = picked != null) { picked = null }

    // Filtro que escurece a imagem da câmera para as estrelas saltarem:
    // ligado por padrão de dia (Sol acima do horizonte), desligado à
    // noite; o botão no topo alterna, e vale para a sessão.
    val sunAltAtOpen = remember { Astro.sunPosition(now0, lat, lon).altitude }
    var dimOn by rememberSaveable { mutableStateOf(sunAltAtOpen > 0.0) }

    var cameraError by remember { mutableStateOf(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    // Pinch zoom da RA: aplica-se ao zoom da câmera E à projeção dos
    // marcadores juntos, para os marcadores continuarem alinhados com
    // as estrelas reais. 1f = sem zoom.
    var arZoom by rememberSaveable { mutableFloatStateOf(1f) }
    var arCamera by remember { mutableStateOf<Camera?>(null) }
    var arMaxZoom by remember { mutableStateOf(8f) }
    // O caso de uso da prévia, guardado para ler o aspeto real do
    // fluxo ([Preview.getResolutionInfo]) — é ele que diz quanto do
    // FOV nominal sobrevive ao corte do FILL_CENTER (ver
    // [arPreviewVisibleFractions]).
    var arPreview by remember { mutableStateOf<Preview?>(null) }
    LaunchedEffect(arZoom) {
        runCatching { arCamera?.cameraControl?.setZoomRatio(arZoom) }
    }
    // A prévia ocupa a tela inteira: FILL_CENTER preenche sem letterbox
    // (corta as bordas em vez de deixar barras pretas).
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    LaunchedEffect(previewView) {
        val provider = withContext(Dispatchers.IO) {
            runCatching { ProcessCameraProvider.getInstance(context).get() }.getOrNull()
        }
        if (provider == null) {
            cameraError = true
            return@LaunchedEffect
        }
        cameraProvider = provider
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        arPreview = preview
        try {
            provider.unbindAll()
            arCamera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            arMaxZoom = arCamera?.cameraInfo?.zoomState?.value?.maxZoomRatio?.coerceIn(1f, 16f) ?: 8f
            // A pinça antes de a câmera ligar já podia levar o arZoom
            // até aos 8× iniciais; se o máximo real da câmera for
            // menor, o arZoom ficava acima dele — a câmera corta o zoom
            // (setZoomRatio) mas os marcadores continuavam projetados a
            // arZoom e desalinhavam das estrelas reais. Apertar aqui
            // repõe o zoom da câmera e dos marcadores juntos.
            arZoom = arZoom.coerceIn(1f, arMaxZoom)
            // O pinch antes de a câmera ligar já mudava arZoom, mas o
            // LaunchedEffect(arZoom) corria com a câmera a null e o
            // zoom perdido nunca era aplicado ao ligar.
            runCatching { arCamera?.cameraControl?.setZoomRatio(arZoom) }
        } catch (_: Exception) {
            cameraError = true
        }
    }
    // Ao sair da RA, libere a câmera (unbind).
    val latestProvider by rememberUpdatedState(cameraProvider)
    DisposableEffect(Unit) {
        onDispose { latestProvider?.unbindAll() }
    }

    // Declinação magnética local (norte verdadeiro = norte magnético +
    // declinação; cerca de −22° em São Paulo): sem ela a base da RA
    // ficava no norte magnético e os marcadores rodados. 0 quando não
    // dá para calcular (o GeomagneticField rejeita lat/lon inválidas).
    val declination = remember(lat, lon) {
        runCatching {
            GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble()
        }.getOrDefault(0.0)
    }
    // Orientação do aparelho (vetor de rotação, fallback acel. + magnetômetro).
    val sensor = remember(declination) { ArOrientationSensor(context, declination) }
    var basis by remember { mutableStateOf<ArBasis?>(null) }
    var sensorsAvailable by remember { mutableStateOf(true) }
    var centerRaDec by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    DisposableEffect(sensor) {
        val ok = sensor.start { b ->
            basis = b
            // Centro do modelo: a direção para onde a câmera aponta.
            val alt = asin(b.forward[2].toDouble().coerceIn(-1.0, 1.0)) * 180.0 / PI
            val az = norm360(atan2(b.forward[0].toDouble(), b.forward[1].toDouble()) * 180.0 / PI)
            val (ra, dec) = altAzToRaDec(alt, az, lat, lon, System.currentTimeMillis() / 1000)
            val c = centerRaDec
            if (c == null || angularDistDeg(c.first, c.second, ra, dec) > AR_RECENTER_DEG) {
                centerRaDec = ra to dec
            }
        }
        sensorsAvailable = ok
        // Ao sair da RA, pare os sensores.
        onDispose { sensor.stop() }
    }

    // Modelo da carta centrado na direção da câmera (centro inicial: o
    // zênite, como na carta). O FOV largo só serve para o conjunto de
    // objetos — a projeção na tela é feita aqui, com o FOV da câmera.
    val center = centerRaDec ?: (norm360(gmstDeg(now0) + lon) to lat)
    val (issFix, satFixes) = rememberSatelliteFixes(t)
    val model = remember(t, date, lat, lon, zone, center, issFix, satFixes) {
        buildChartModel(t, date, lat, lon, zone, center.first, center.second, AR_MODEL_FOV_DEG, issFix, satFixes)
    }
    // Direções fixas no mundo, recalculadas quando o modelo ou o tempo
    // muda (o céu gira devagar); por quadro de sensor só há produtos
    // escalares, por isso mover o celular move as estrelas junto sem
    // reconstruir o modelo a cada quadro.
    val arObjects = remember(model, t) {
        val byPicked = IdentityHashMap<Picked, ChartItem>()
        for (it in model.items) byPicked[it.picked] = it
        val out = ArrayList<ArObject>()
        for (o in model.objects) {
            val item = byPicked[o.picked] ?: continue
            // Abaixo do horizonte: a câmera mostra o chão, não o céu.
            if (item.belowHorizon) continue
            val pos = Astro.skyPosition(o.raDeg, o.decDeg, t, lat, lon)
            val alt = pos.altitude * PI / 180.0
            val az = pos.azimuth * PI / 180.0
            out += ArObject(
                Vec(cos(alt) * sin(az), cos(alt) * cos(az), sin(alt)),
                item, o.raDeg, o.decDeg,
            )
            // Luas do planeta (2026-12-10): as luas principais de
            // [PlanetMoons.forPlanet], como marcadores a mais no mesmo
            // desenho da carta. Só entram quando o planeta passou no
            // filtro acima (acima do horizonte e no modelo) — sem
            // planeta visível não há luas — e o vetor de cada lua é
            // recalculado aqui a cada reconstrução (modelo ou tempo),
            // por isso as luas seguem o planeta quando ele se move.
            // A separação angular é real (raio da órbita ÷ distância
            // Terra–planeta, via [Planets.distanceKm]); o ângulo à
            // volta do planeta é o ilustrativo de
            // [PlanetMoons.angleDeg] — o app não carrega efemérides
            // por lua, e a fase orbital real não é calculável com os
            // dados que o app tem, por isso nenhuma lua é mostrada
            // numa posição "real" inventada: o ponto de partida é a
            // separação real no ângulo ilustrativo, e o desenho
            // afasta-o depois em espaço de ecrã (ver
            // [separateArMoonsFromPlanets]). A lua abaixo do
            // horizonte fica de fora, como o planeta. Mercúrio e
            // Vénus não têm luas ([PlanetMoons.forPlanet] vazio).
            val planetState = (o.picked as? Picked.Planet)?.state
            if (planetState != null) {
                val moons = PlanetMoons.forPlanet(planetState.planet)
                if (moons.isNotEmpty()) {
                    val distKm = Planets.distanceKm(planetState.planet, t)
                    val cosDec = cos(o.decDeg * PI / 180.0)
                    moons.forEachIndexed { i, moon ->
                        val sepDeg = moon.orbitKm / distKm * 180.0 / PI
                        val ang = PlanetMoons.angleDeg(i, moons.size) * PI / 180.0
                        val mRa = norm360(o.raDeg + sepDeg * sin(ang) / cosDec)
                        val mDec = (o.decDeg + sepDeg * cos(ang)).coerceIn(-89.0, 89.0)
                        val mPos = Astro.skyPosition(mRa, mDec, t, lat, lon)
                        if (mPos.altitude <= 0) return@forEachIndexed
                        val mAlt = mPos.altitude * PI / 180.0
                        val mAz = mPos.azimuth * PI / 180.0
                        out += ArObject(
                            Vec(cos(mAlt) * sin(mAz), cos(mAlt) * cos(mAz), sin(mAlt)),
                            ChartItem(0f, 0f, null, ChartKind.PLANET_MOON, 0.0, false, Picked.PlanetMoon(moon, planetState.planet)),
                            mRa, mDec,
                        )
                    }
                }
            }
        }
        // Estrelas suplementares só da RA (N1, 2026-12-10 — ver
        // [AR_EXTRA_STARS]): o modelo da carta só traz as 103 estrelas
        // do catálogo, e a janela da câmera é ~5% do céu — sem
        // elas a RA mostrava ~4 estrelas. O filtro por distância ao
        // centro (80°, no equador celeste) evita calcular a posição
        // das 1 518 a cada reconstrução do modelo; a projeção por
        // quadro ([projectArObjects]) corta-as depois para o FOV da
        // câmera, como faz com as do modelo. Abaixo do horizonte
        // ficam de fora, como as do modelo — a câmera mostra o
        // chão, não o céu. Sem rótulo no desenho (só o ponto);
        // o toque abre a mesma ficha das outras estrelas.
        val centerRaRad = center.first * PI / 180.0
        val centerDecRad = center.second * PI / 180.0
        val cosExtraMax = cos(AR_EXTRA_STAR_MAX_DIST_DEG * PI / 180.0)
        for ((i, def) in AR_EXTRA_STARS.withIndex()) {
            val raRad = def.raDeg * PI / 180.0
            val decRad = def.decDeg * PI / 180.0
            if (sin(decRad) * sin(centerDecRad) + cos(decRad) * cos(centerDecRad) * cos(raRad - centerRaRad) < cosExtraMax) continue
            val pos = Astro.skyPosition(def.raDeg, def.decDeg, t, lat, lon)
            if (pos.altitude <= 0) continue
            val alt = pos.altitude * PI / 180.0
            val az = pos.azimuth * PI / 180.0
            out += ArObject(
                Vec(cos(alt) * sin(az), cos(alt) * cos(az), sin(alt)),
                ChartItem(0f, 0f, null, ChartKind.STAR, def.mag, false, Picked.Star(AR_EXTRA_CHART_STARS[i], pos.altitude, pos.azimuth)),
                def.raDeg, def.decDeg,
            )
        }
        out
    }

    if (cameraError) {
        Column(
            Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) {
                Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back))
            }
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.a5ar_camera_error),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        // A prévia é o fundo, em tela cheia.
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        // Filtro dia/noite: escurece a imagem da câmera para as estrelas
        // saltarem mais. Padrão ligado de dia, desligado à noite.
        if (dimOn) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val placed = remember(basis, arObjects, wPx, hPx, arZoom, arPreview) {
                // O FOV efetivo na tela: o nominal apertado pelo corte
                // da prévia (ver [arPreviewVisibleFractions]). A
                // leitura é feita aqui, a cada quadro de sensor, por
                // isso acompanha a rotação da tela (que muda wPx/hPx
                // e a rotação do fluxo) sem precisar de observador.
                val (longVisible, shortVisible) = arPreviewVisibleFractions(arPreview, wPx, hPx)
                // As luas saem daqui afastadas do marcador do planeta
                // em espaço de ecrã (ver [separateArMoonsFromPlanets]):
                // a separação real cai debaixo do marcador, por isso o
                // afastamento é feito sobre as posições já projetadas,
                // nunca sobre o vetor — o vetor continua a ser a
                // separação real, e a projeção continua a cortar as
                // luas fora do quadro como corta o planeta.
                separateArMoonsFromPlanets(
                    projectArObjects(basis, arObjects, wPx, hPx, arZoom, longVisible, shortVisible),
                    arZoom, wPx, hPx,
                )
            }
            val latestPlaced by rememberUpdatedState(placed)
            // Geometria dos rótulos, igual à da carta (13.8.119): na
            // carta limpa os rótulos ficam ABAIXO do objeto, com a base
            // a 3,3 R + 11 px abaixo do centro (ref. 8187, "nunca
            // acima") — a RA desenhava-os 16 px + 2 px por passo de
            // zoom ACIMA da âncora, e o comentário dizia que era "o
            // constellationLabelY da carta", mas esse é um desvio para
            // BAIXO (a base fica a 3,3 R + 11 px abaixo do centro).
            // A base é por objeto (ver [arLabelBaseline]) e o toque lê
            // o zoom através de rememberUpdatedState: o bloco
            // pointerInput não recomeça quando o zoom muda.
            val latestArZoom by rememberUpdatedState(arZoom)
            // Label paint, made once per zoom level — not per frame: the
            // draw block used to build a new android.graphics.Paint on
            // every sensor frame (~60/s), and the tap handler used a
            // fixed ±60 px label hit-box. The paint is shared with the
            // tap handler, which measures the real text width.
            val labelTextSizePx = with(LocalDensity.current) { 11.sp.toPx() }
            val labelPaint = remember(arZoom) {
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    color = android.graphics.Color.argb(220, 255, 255, 255)
                    textSize = labelTextSizePx * arZoom.coerceAtMost(2f)
                }
            }
            val latestLabelPaint by rememberUpdatedState(labelPaint)
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom.isFinite() && zoom > 0f) {
                                arZoom = (arZoom * zoom).coerceIn(1f, arMaxZoom)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        var bestObject: ArPlaced? = null
                        var bestObjectScore = 1f
                        // Nearest object by raw distance, not by score:
                        // the anchor guard below compares distances, and
                        // the score winner is the deepest hit inside its
                        // own radius, not necessarily the closest marker
                        // (as on the chart).
                        var bestObjectD = Float.MAX_VALUE
                        var bestConstellation: ArPlaced? = null
                        var bestConstellationD = Float.MAX_VALUE
                        for (p in latestPlaced) {
                            val d = sqrt((offset.x - p.x) * (offset.x - p.x) + (offset.y - p.y) * (offset.y - p.y))
                            if (p.item.kind != ChartKind.CONSTELLATION) {
                                if (d < bestObjectD) bestObjectD = d
                                // Como na carta: o vencedor é o mais fundo
                                // dentro do seu próprio raio de toque
                                // (d / raio), não o mais próximo — os
                                // raios são por objeto e escalam com a
                                // pinça (ver arTouchRadiusPx); só um
                                // objeto dentro do seu raio (score < 1)
                                // pode ganhar. Antes só o mais próximo
                                // era testado, por isso um objeto maior
                                // mais longe (a Lua) perdia para uma
                                // estrela mais perto fora do seu raio.
                                val score = d / arTouchRadiusPx(p.item, latestArZoom)
                                if (score < bestObjectScore) {
                                    bestObjectScore = score
                                    bestObject = p
                                }
                            }
                            if (p.item.kind == ChartKind.CONSTELLATION && d < bestConstellationD) {
                                bestConstellationD = d
                                bestConstellation = p
                            }
                        }
                        // Tap priority, same as the chart (13.8.112, fixed
                        // in AR in 13.8.113, Pedro): the constellation's
                        // NAME first, then the nearest star or object,
                        // then the constellation itself on its anchor
                        // point. The name is drawn centred below the
                        // anchor (11sp, base 3,3 R + 11 px below it —
                        // the chart's constellationLabelY), so the hit
                        // box is the label itself and sits below the
                        // anchor star — without this step, tapping the
                        // name opened the anchor star, which sits
                        // exactly above the label. (The chart's
                        // figure-line and empty-space-inside-the-figure
                        // steps do not apply here: AR draws no stick
                        // figures, only markers and labels — there is no
                        // line or hull to tap.)
                        //
                        // Two guards keep a tap on a star near the anchor
                        // from opening the constellation instead
                        // (13.8.119): the anchor sits exactly on its
                        // anchor star and bright neighbours sit 47-68 px
                        // from it (Sigma Scorpii is 47 px from Antares
                        // in portrait), so the 56 px anchor circle and
                        // the label box above it both overlap real stars.
                        // 1. The name only wins over the anchor star
                        // itself: a tap inside the label box that lands
                        // on another star opens that star. The anchor
                        // star is the marker at the label's own position
                        // (same RA/Dec as the constellation, so the same
                        // pixel — see AR_SAME_DOT_PX).
                        // 2. The anchor point only wins when the tap is
                        // at least as close to it as to the nearest
                        // object: a tap nearer to a star than to the
                        // anchor was aimed at the star, not at empty sky
                        // by the anchor. A tap on empty sky by the anchor
                        // keeps opening the constellation — its nearest
                        // object is the anchor star itself, at the same
                        // distance as the anchor.
                        var labelConstellation: Picked? = null
                        var labelAnchor: ArPlaced? = null
                        for (p in latestPlaced) {
                            if (p.item.kind != ChartKind.CONSTELLATION) continue
                            val label = p.item.label ?: continue
                            // A base do rótulo, ABAIXO da âncora (ver
                            // [arLabelBaseline]) — a mesma caixa que o
                            // desenho usa, para o toque abrir o que o
                            // nome mostra.
                            val ly = arLabelBaseline(p, latestArZoom)
                            val textScale = latestArZoom.coerceAtMost(2f)
                            // Measured text width, not a fixed ±60 px:
                            // long names missed at the ends, short ones
                            // stole taps from neighbouring stars.
                            val halfW = latestLabelPaint.measureText(label) / 2f + 6f
                            if (kotlin.math.abs(offset.x - p.x) < halfW && offset.y > ly - 11f * textScale && offset.y < ly + 3f * textScale) {
                                labelConstellation = p.item.picked
                                labelAnchor = p
                                break
                            }
                        }
                        // The nearest object, when the tap lands inside
                        // its own radius — and whether that object is the
                        // anchor star of the constellation whose name was
                        // tapped (the marker at the label's own position).
                        // bestObject already is the score winner (only set
                        // when inside its radius, see above), so it is the
                        // hit directly.
                        val hitObject = bestObject
                        val tapOnLabelAnchorStar = hitObject != null && labelAnchor != null &&
                            (hitObject.x - labelAnchor.x) * (hitObject.x - labelAnchor.x) +
                            (hitObject.y - labelAnchor.y) * (hitObject.y - labelAnchor.y) < AR_SAME_DOT_PX * AR_SAME_DOT_PX
                        val pick: Picked? = when {
                            labelConstellation != null && (hitObject == null || tapOnLabelAnchorStar) -> labelConstellation
                            // Per-item tap radius (the marker's own
                            // drawn radius, floored at 28 px), not a
                            // fixed 56 px: at 56 px a tap on empty sky
                            // next to a 5 px planet marker opened the
                            // planet.
                            hitObject != null -> hitObject.item.picked
                            // The constellation anchor keeps 56 px, but
                            // only for taps at least as close to it as to
                            // the nearest object: a tap nearer to a star
                            // than to the anchor belongs to that star, not
                            // to empty sky by the anchor. (bestObjectD is
                            // MAX_VALUE when there is no object at all, so
                            // the guard passes then.)
                            bestConstellation != null && bestConstellationD < AR_TAP_RADIUS_PX &&
                                bestConstellationD <= bestObjectD -> bestConstellation.item.picked
                            else -> null
                        }
                        if (pick != null) {
                            // The details open OVER the camera (the same
                            // DetailView as the chart), not on the chart.
                            picked = pick
                        }
                    }
                },
            ) {
                // Mira no centro: para onde a câmera aponta.
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.5f), Offset(cx - 14f, cy), Offset(cx - 5f, cy), strokeWidth = 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(cx + 5f, cy), Offset(cx + 14f, cy), strokeWidth = 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(cx, cy - 14f), Offset(cx, cy - 5f), strokeWidth = 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(cx, cy + 5f), Offset(cx, cy + 14f), strokeWidth = 2f)
                // O Sol na tela, para a Lua e os cometas apontarem para
                // ele (como na carta): a Lua mostra o lado iluminado
                // para o Sol e a cauda do cometa aponta para longe dele.
                val sunXY = placed.firstOrNull { it.item.kind == ChartKind.SUN }?.let { Offset(it.x, it.y) }
                // Carta limpa: as estrelas viram pontinhos até mag 5,0
                // ([AR_STAR_DRAW_MAG]) — sem rótulo, só o ponto. O limite
                // da carta para o FOV da câmera (65° no eixo maior)
                // seria mag ≤ 3,0, e o catálogo da carta só tem 103
                // estrelas: a RA desenhava ~4 estrelas na janela. Com as
                // suplementares (ver [AR_EXTRA_STARS]) são ~75. O
                // filtro é a rede de segurança do limite: tudo o que
                // chega aqui já tem mag ≤ 5,0 (o catálogo vai a 3,89
                // e as suplementares a 5,0).
                for (p in placed) {
                    if (p.item.kind == ChartKind.STAR && p.item.mag > AR_STAR_DRAW_MAG) continue
                    drawArMarker(p.x, p.y, p.item, arZoom, southern = lat < 0, sunXY = sunXY)
                }
                // Rótulos ABAIXO do objeto, como na carta (ref. 8187:
                // "nunca acima") — sem os nomes das estrelas. A
                // descolisão é a da carta: por prioridade (constelação
                // primeiro) e magnitude, um rótulo que caísse sobre
                // outro já aceite não é desenhado — nas regiões densas
                // os nomes empilhavam-se uns sobre os outros.
                val nativeCanvas = drawContext.canvas.nativeCanvas
                val textScale = arZoom.coerceAtMost(2f)
                val labelEntries = placed.mapNotNull { p ->
                    if (p.item.kind == ChartKind.STAR) null
                    else p.item.label?.let { label ->
                        val priority = when (p.item.kind) {
                            ChartKind.CONSTELLATION -> 0
                            ChartKind.SUN, ChartKind.MOON, ChartKind.PLANET -> 1
                            ChartKind.MESSIER, ChartKind.COMET, ChartKind.SATELLITE -> 2
                            else -> 3
                        }
                        ArLabelEntry(p, label, arLabelBaseline(p, arZoom), priority)
                    }
                }.sortedWith(compareBy({ it.priority }, { it.placed.item.mag }))
                val labelRects = mutableListOf<Rect>()
                for (entry in labelEntries) {
                    val halfW = labelPaint.measureText(entry.label) / 2f + 2f
                    val rect = Rect(
                        entry.placed.x - halfW, entry.baseline - 11f * textScale,
                        entry.placed.x + halfW, entry.baseline + 3f * textScale,
                    )
                    if (labelRects.any { it.overlaps(rect) }) continue
                    labelRects.add(rect)
                    nativeCanvas.drawText(entry.label, entry.placed.x, entry.baseline, labelPaint)
                }
            }
        }
        // Controles por cima da prévia, sem tirar a tela cheia.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // With a detail open, back closes the detail and returns to
            // the camera; otherwise back returns to the chart.
            FilledTonalIconButton(
                onClick = { if (picked != null) picked = null else onBack() },
                // 13.8.112: FilledTonalIconButton não tem parâmetro border
                // neste Material3 — a borda de vidro vai no Modifier.
                modifier = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                ),
            ) {
                Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dt_back))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.a5ar_title), style = MaterialTheme.typography.headlineSmallEmphasized, color = Color.White)
                Text(
                    stringResource(R.string.a5ar_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            FilledTonalButton(
                onClick = { dimOn = !dimOn },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White,
                ),
            ) { Text(if (dimOn) stringResource(R.string.a5ar_lighten) else stringResource(R.string.a5ar_darken)) }
            if (arZoom > 1f) {
                Spacer(Modifier.width(8.dp))
                Text("%.1f×".format(arZoom), color = Color.White)
            }
        }
        if (!sensorsAvailable) {
            Text(
                stringResource(R.string.a5ar_no_sensors),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            )
        } else if (basis == null) {
            Text(
                stringResource(R.string.a5ar_pointing),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Text(
            stringResource(R.string.a5ar_hint),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        )
        // Detail over the camera: the same DetailView as the chart, in a
        // bottom sheet over a scrim. Tapping the scrim or the X (or back)
        // closes it and returns to the camera — never to the chart.
        // There is no pointer or orbit map in the AR view, so those
        // buttons are not shown in the details (see DetailView).
        picked?.let { pick ->
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                    .clickable { picked = null },
            )
            // Card para tudo (13.8.112): the sheet is a card in both
            // modes — glass with liquid on, an outlined card with it off.
            // Unlike the chart sheet it cannot use AppCard's plain card
            // colour when off: the sheet floats over the live camera, so
            // it keeps its near-black fill for readability and gains the
            // outline border instead.
            androidx.compose.material3.Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(max = 560.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
                color = if (liquidGlassActive()) glassSurfaceColor(overContent = true)
                    else Color.Black.copy(alpha = 0.95f),
                border = if (liquidGlassActive()) glassBorderStroke()
                    else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
            Column(
                Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledTonalIconButton(
                        onClick = { picked = null },
                        // 13.8.112: FilledTonalIconButton não tem parâmetro
                        // border neste Material3 — a borda vai no Modifier.
                        modifier = Modifier.then(if (liquidGlassActive()) Modifier.border(glassBorderStroke(), CircleShape) else Modifier),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = glassOr(MaterialTheme.colorScheme.secondaryContainer),
                        ),
                    ) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.a5chart_close_details))
                    }
                }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(detailScrollState)) {
                        DetailView(
                        // Sem onOpenPointer nem onOpenOrbitMap: na RA
                        // não há apontador nem mapa de órbita, por isso
                        // esses botões não aparecem na ficha.
                        pick, t, date, lat, lon, zone, fmt,
                        mwNight = mwNight, mwNext = mwNext,
                        onOpenMoon = {
                            val m = Astro.moonState(t, lat, lon)
                            picked = Picked.Moon(m, Astro.moonDay(date, zone, lat, lon))
                        },
                        onOpenPlanetMoon = { moon, planet ->
                            picked = Picked.PlanetMoon(moon, planet)
                        },
                        onOpenPlanetMoonLiteral = { literal ->
                            picked = literal
                        },
                        onOpenPlanet = { planet ->
                            picked = if (planet == null) {
                                Picked.Earth
                            } else {
                                Planets.states(t, date, lat, lon, zone)
                                    .firstOrNull { it.planet == planet }
                                    ?.let { Picked.Planet(it) }
                            }
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
}

/**
 * Fração do fluxo da prévia que fica visível em cada eixo da tela
 * (eixo maior, eixo menor): 1 quando o eixo enche a tela, menos que 1
 * quando o FILL_CENTER o corta.
 *
 * O defeito: a projeção usava o FOV nominal da câmera (65°/48°) como
 * se ele ocupasse a tela inteira, mas a prévia não ocupa — o
 * [Preview] é construído sem aspeto-alvo, por isso o CameraX usa o
 * seletor padrão (4:3, maior resolução disponível — ver
 * `Preview.Defaults`, `RATIO_4_3_FALLBACK_AUTO_STRATEGY`), e o
 * [PreviewView] com FILL_CENTER escala esse fluxo 4:3 para cobrir a
 * tela (~19,5:9) e corta o que sobra. Numa tela 1080×2400, por
 * exemplo, o eixo menor só mostra os 60% centrais do fluxo
 * (4/3 ÷ 2400/1080 = 0,60): o FOV horizontal efetivo cai de 48° para
 * ~30°, e os marcadores ficavam comprimidos para o centro nesse eixo
 * — até ~9° de desalinhamento na borda da tela.
 *
 * A correção lê o aspeto real do fluxo em runtime, sem inventar o
 * valor por aparelho: [Preview.getResolutionInfo] (nulo antes de
 * ligar; não-nulo depois do bind) dá o retângulo de corte do fluxo em
 * coordenadas do sensor e a rotação para o pôr na orientação da tela
 * (sem ViewPort, o corte é o fluxo inteiro). Com o aspeto do fluxo
 * (maior/menor) e o da tela, o FILL_CENTER deixa sempre o eixo maior
 * inteiro e corta o menor na razão dos aspetos — a mesma conta que o
 * `PreviewTransformation` do CameraX faz ao mapear o corte para a
 * tela. O zoom da pinça não muda o aspeto do fluxo (corta o sensor
 * por igual nos dois eixos), por isso não entra aqui: a projeção já
 * divide o FOV pelo zoom.
 *
 * Sem informação do fluxo (ainda sem bind), devolve 1 e 1 — o
 * comportamento anterior — e a leitura seguinte, no próximo quadro de
 * sensor, já traz o valor certo.
 */
private fun arPreviewVisibleFractions(preview: Preview?, wPx: Float, hPx: Float): Pair<Float, Float> {
    val noCorrection = 1f to 1f
    val info = preview?.resolutionInfo ?: return noCorrection
    val crop = info.cropRect
    if (crop.width() <= 0 || crop.height() <= 0 || wPx <= 0f || hPx <= 0f) return noCorrection
    // O corte vem em coordenadas do sensor: roda-se 90°/270° para a
    // orientação da tela, como a documentação do ResolutionInfo manda.
    val rotated = info.rotationDegrees == 90 || info.rotationDegrees == 270
    val streamW = if (rotated) crop.height() else crop.width()
    val streamH = if (rotated) crop.width() else crop.height()
    val streamLong = maxOf(streamW, streamH).toFloat()
    val streamShort = minOf(streamW, streamH).toFloat()
    if (streamLong <= 0f || streamShort <= 0f) return noCorrection
    val viewLong = maxOf(wPx, hPx)
    val viewShort = minOf(wPx, hPx)
    val streamAspect = streamLong / streamShort
    val viewAspect = viewLong / viewShort
    // FILL_CENTER: o eixo maior enche sempre; o menor só é cortado
    // quando o fluxo é "mais gordo" que a tela (aspeto do fluxo <
    // aspeto da tela). A fórmula cobre o caso inverso também (fluxo
    // mais comprido que a tela corta o eixo maior).
    val longVisible = (viewAspect / streamAspect).coerceIn(0.1f, 1f)
    val shortVisible = (streamAspect / viewAspect).coerceIn(0.1f, 1f)
    return longVisible to shortVisible
}

/**
 * Afasta as luas do marcador do planeta em espaço de ecrã, depois
 * da projeção — o mesmo truque que a carta usa
 * (`separateMoonFromPlanet` em `SkyChartScreen.kt`), adaptado aos
 * px da RA.
 *
 * O problema (registado na rodada 2, N1): a separação real é de
 * minutos de arco — Calisto, a mais afastada de Júpiter, está a
 * ~0,14° do planeta (~5 px em retrato a zoom 1), Io a ~1 px — e o
 * marcador do planeta tem 5 px de disco e 8,1 px de brilho: sem
 * afastamento, todas as luas caem debaixo do marcador e são
 * invisíveis e intocáveis. Empurrar cada lua para o seu anel
 * ([AR_MOON_RING_INNER_PX] + [AR_MOON_RING_SPAN_PX], log-espaçado
 * por órbita via [PlanetMoons.chartMinRadiusNorm]) deixa-a visível
 * sem tapar o planeta: o anel interno (14 px a zoom 1) fica fora do
 * brilho do planeta (8,1 px) mais o brilho da lua (3,6 px), e o
 * anel escala com a pinça como o marcador.
 *
 * Só a posição DESENHADA é afastada: o `raDeg`/`decDeg` do
 * [ArPlaced] continua a ser a separação real no ângulo ilustrativo
 * — a posição na tela é um marcador de exibição, não a posição
 * verdadeira da lua, tal como na carta. A direção é a da lua em
 * relação ao planeta (o ângulo ilustrativo de
 * [PlanetMoons.angleDeg]); quando a lua projeta exatamente sobre o
 * centro do planeta, a direção cai para esse mesmo ângulo.
 *
 * O toque no planeta não quebra: o raio de toque é por objeto com
 * desempate por score (`d / raio`, ver o `detectTapGestures`) — um
 * toque no centro do planeta tem score 0 no planeta e ~0,5 na lua,
 * por isso abre o planeta; um toque em cima da lua abre a lua. As
 * luas só chegam aqui se o planeta também estiver projetado (o
 * vetor da lua é vizinho do dele e passa no mesmo corte de FOV),
 * por isso nunca há lua sem planeta na vista. Uma lua empurrada
 * para fora da tela é presa na borda em vez de sumir; junto à
 * borda, o anel pode ficar curto — nesse caso a lua fica junto ao
 * marcador, como ficava antes.
 */
private fun separateArMoonsFromPlanets(placed: List<ArPlaced>, zoom: Float, wPx: Float, hPx: Float): List<ArPlaced> {
    if (placed.none { it.item.kind == ChartKind.PLANET_MOON }) return placed
    val planets = placed.filter { it.item.kind == ChartKind.PLANET }
    if (planets.isEmpty()) return placed
    val out = placed.toMutableList()
    for ((idx, p) in out.withIndex()) {
        if (p.item.kind != ChartKind.PLANET_MOON) continue
        val moon = (p.item.picked as? Picked.PlanetMoon) ?: continue
        val planet = planets.firstOrNull { (it.item.picked as? Picked.Planet)?.state?.planet == moon.planet } ?: continue
        val moons = PlanetMoons.forPlanet(moon.planet)
        val moonIndex = moons.indexOfFirst { it == moon.moon }
        val norm = PlanetMoons.chartMinRadiusNorm(moon.moon.orbitKm, moons.map { it.orbitKm })
        val ringPx = (AR_MOON_RING_INNER_PX + AR_MOON_RING_SPAN_PX * ((norm - 0.30f) / 0.40f).coerceIn(0f, 1f)) * zoom
        var dx = p.x - planet.x
        var dy = p.y - planet.y
        var d = sqrt(dx * dx + dy * dy)
        if (d < 0.001f) {
            // A lua projeta sobre o centro do planeta: a direção cai
            // para o ângulo ilustrativo (Dec para cima = −y na tela).
            val ang = PlanetMoons.angleDeg(moonIndex.coerceAtLeast(0), moons.size) * PI / 180.0
            dx = sin(ang).toFloat()
            dy = -cos(ang).toFloat()
            d = 1f
        }
        if (d >= ringPx) continue
        val nx = planet.x + dx / d * ringPx
        val ny = planet.y + dy / d * ringPx
        out[idx] = p.copy(
            x = nx.coerceIn(4f, (wPx - 4f).coerceAtLeast(4f)),
            y = ny.coerceIn(4f, (hPx - 4f).coerceAtLeast(4f)),
        )
    }
    return out
}

/**
 * Projeta os objetos na tela cheia: culling por campo de visão da
 * câmera (só o que está à frente e dentro do quadro aparece) e
 * projeção perspectiva com FOV horizontal e vertical separados — em
 * retrato o eixo maior é o vertical, em paisagem é o horizontal.
 * [longVisible] e [shortVisible] são a fração do fluxo visível em
 * cada eixo depois do corte do FILL_CENTER (ver
 * [arPreviewVisibleFractions]): o FOV efetivo na tela é o nominal
 * apertado por elas, por isso um objeto na borda da tela cai no
 * ângulo que a prévia realmente mostra lá, e não no nominal.
 */
private fun projectArObjects(basis: ArBasis?, objects: List<ArObject>, wPx: Float, hPx: Float, zoom: Float = 1f, longVisible: Float = 1f, shortVisible: Float = 1f): List<ArPlaced> {
    val b = basis ?: return emptyList()
    if (wPx <= 0f || hPx <= 0f) return emptyList()
    val tanHalfLong = tan(AR_FOV_LONG_DEG / 2.0 * PI / 180.0) / zoom * longVisible
    val tanHalfShort = tan(AR_FOV_SHORT_DEG / 2.0 * PI / 180.0) / zoom * shortVisible
    val tanHalfH = if (wPx >= hPx) tanHalfLong else tanHalfShort
    val tanHalfV = if (wPx >= hPx) tanHalfShort else tanHalfLong
    val out = ArrayList<ArPlaced>()
    for (o in objects) {
        val z = o.vec.dot(b.forward)
        if (z <= 0.02) continue
        val nx = o.vec.dot(b.right) / (z * tanHalfH)
        val ny = o.vec.dot(b.up) / (z * tanHalfV)
        if (nx < -1.05 || nx > 1.05 || ny < -1.05 || ny > 1.05) continue
        out += ArPlaced(
            (wPx / 2f + nx * wPx / 2f).toFloat(),
            (hPx / 2f - ny * hPx / 2f).toFloat(),
            o.item, o.raDeg, o.decDeg,
        )
    }
    return out
}

/**
 * Marcadores iguais aos da carta cheia (mesmo desenho, nos tamanhos
 * de zoomScale 1; na RA o tamanho é fixo e a pinça amplia o conjunto).
 * Os rótulos ficam ABAIXO do objeto, como na carta, e a Lua e os
 * cometas usam a posição do Sol na tela ([sunXY]).
 */
/** The AR marker for one object — the same drawing as the full sky
 * chart, at its zoomScale-1 sizes (the pinch zoom magnifies the whole
 * marker through [scale], so the base sizes stay fixed): planets in
 * their real colour with glow rings and a shine spot, Saturn with its
 * rings, the Moon showing its real phase with the lit side towards
 * the Sun ([sunXY], when the Sun is on screen), the amber Sun,
 * comets with a beige tail pointing away from the Sun and a blue
 * line, galaxies as cream elliptical rings, black holes as an
 * eclipse crown, quasars with a vertical jet. Stars stay white dots
 * from afar and show their real colour with rings at strong zoom,
 * as on the chart. */
private fun DrawScope.drawArMarker(x: Float, y: Float, item: ChartItem, zoom: Float = 1f, southern: Boolean = false, sunXY: Offset? = null) {
    val a = if (item.belowHorizon) 0.35f else 1f
    // Marker sizes grow with the AR zoom, around the marker itself, so
    // the marker stays on its star while it gets bigger.
    scale(zoom, pivot = Offset(x, y)) {
    when (item.kind) {
        ChartKind.STAR -> {
            // Carta cheia: o raio é 2× o da minicarta, o brilho 0,45,
            // e com zoom a cor real aparece com 4 anéis concêntricos
            // que somem para fora (3,06 / 2,35 / 1,76 / 1,35 R).
            val rad = (((5.5 - item.mag).coerceIn(0.5, 6.5).toFloat() * 0.9f).coerceAtLeast(1f)) * 2f
            val zoomT = ((zoom - 2f) / 1.5f).coerceIn(0f, 1f)
            drawCircle(color = Color.White.copy(alpha = 0.45f * (1f - zoomT) * a), radius = rad * 2.2f, center = Offset(x, y))
            drawCircle(color = Color.White.copy(alpha = (1f - zoomT) * a), radius = rad, center = Offset(x, y))
            if (zoomT > 0f) {
                val sc = StarAppearance.colorFor((item.picked as? Picked.Star)?.star?.spectralType)
                for ((rr, al) in listOf(3.06f to 0.10f, 2.35f to 0.12f, 1.76f to 0.22f, 1.35f to 0.35f)) {
                    drawCircle(color = sc.copy(alpha = al * zoomT * a), radius = rad * rr, center = Offset(x, y))
                }
                drawCircle(color = sc.copy(alpha = zoomT * a), radius = rad, center = Offset(x, y))
                drawCircle(color = Color.White.copy(alpha = 0.4f * zoomT * a), radius = rad * 0.4f, center = Offset(x - rad * 0.3f, y - rad * 0.32f))
            }
        }
        ChartKind.MESSIER -> {
            // Carta cheia: de longe, disco branco com dois anéis de
            // brilho; com zoom, a galáxia mostra o desenho dela —
            // núcleo claro e 5 anéis elípticos HORIZONTAIS em tom
            // creme. Nebulosas e aglomerados ficam no disco branco.
            val zoomT = ((zoom - 1.5f) / 1.5f).coerceIn(0f, 1f)
            when ((item.picked as? Picked.Messier)?.obj?.kind) {
                DeepSky.Kind.GALAXY -> {
                    if (zoomT > 0f) {
                        val gc = Color(0xFFFFF5DC)
                        for ((rx, ry, al) in listOf(
                            Triple(25f, 16.75f, 0.14f), Triple(17.5f, 11.7f, 0.14f),
                            Triple(10.85f, 7.27f, 0.27f), Triple(8.35f, 5.6f, 0.11f),
                            Triple(6.5f, 4.35f, 0.25f),
                        )) {
                            drawOval(
                                color = gc.copy(alpha = al * zoomT * a),
                                topLeft = Offset(x - rx, y - ry),
                                size = Size(rx * 2f, ry * 2f),
                            )
                        }
                        drawCircle(color = gc.copy(alpha = zoomT * a), radius = 5f, center = Offset(x, y))
                    }
                    drawCircle(color = Color.White.copy(alpha = 0.10f * (1f - zoomT) * a), radius = 10f, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.26f * (1f - zoomT) * a), radius = 8f, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = (1f - zoomT) * a), radius = 5f, center = Offset(x, y))
                }
                else -> {
                    drawCircle(color = Color.White.copy(alpha = 0.10f * a), radius = 10f, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.26f * a), radius = 8f, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = a), radius = 5f, center = Offset(x, y))
                }
            }
        }
        ChartKind.PLANET -> {
            // Cada planeta na sua cor real, com os anéis de brilho
            // rentes ao disco (1,22 / 1,40 / 1,62 R) e o brilho no
            // canto, como na carta. Saturno leva os anéis: duas
            // elipses finas quase de perfil.
            val app = (item.picked as? Picked.Planet)?.state?.planet
                ?.let { PlanetAppearance.forPlanet(it) }
            val pc = app?.base ?: Color(0xFFFFC46B)
            drawCircle(color = pc.copy(alpha = 0.07f * a), radius = 8.1f, center = Offset(x, y))
            drawCircle(color = pc.copy(alpha = 0.13f * a), radius = 7f, center = Offset(x, y))
            drawCircle(color = pc.copy(alpha = 0.20f * a), radius = 6.1f, center = Offset(x, y))
            drawCircle(color = pc.copy(alpha = a), radius = 5f, center = Offset(x, y))
            if (app?.rings != null) {
                drawOval(
                    color = Color(0xFFD9C9A0).copy(alpha = 0.8f * a),
                    topLeft = Offset(x - 9.1f, y - 1.1f),
                    size = Size(18.2f, 2.2f),
                    style = Stroke(width = 1f),
                )
                drawOval(
                    color = Color(0xFFD9C9A0).copy(alpha = 0.5f * a),
                    topLeft = Offset(x - 7.65f, y - 0.92f),
                    size = Size(15.3f, 1.84f),
                    style = Stroke(width = 1f),
                )
            }
            drawCircle(color = Color.White.copy(alpha = 0.4f * a), radius = 2f, center = Offset(x - 1.5f, y - 1.6f))
        }
        ChartKind.PLANET_MOON -> {
            drawCircle(color = Color(0xFFE8E8E8).copy(alpha = 0.25f * a), radius = 3.6f, center = Offset(x, y))
            drawCircle(color = Color(0xFFE8E8E8).copy(alpha = a), radius = 1.8f, center = Offset(x, y))
        }
        ChartKind.MOON -> {
            // The Moon shows its real phase — dark disc with the lit
            // part on the Sun side — never a white ball like a star.
            // The Moon is close, so it reads big — easy to find over
            // the camera image, like on the chart.
            val ms = (item.picked as? Picked.Moon)?.state
            val illum = (ms?.illumination ?: 0.5).toFloat().coerceIn(0f, 1f)
            val mr = 18f
            // Lit side: towards the Sun when it is on screen, as on
            // the chart; without the Sun on screen, horizontal —
            // waxing on the right up north, on the left down south
            // (and the other way round when waning).
            val litX = if (ms?.waxing == true) (if (southern) -1f else 1f) else (if (southern) 1f else -1f)
            val litDir = sunXY?.let { s ->
                val dx = s.x - x
                val dy = s.y - y
                val len = sqrt(dx * dx + dy * dy)
                if (len > 1f) Offset(dx / len, dy / len) else Offset(litX, 0f)
            } ?: Offset(litX, 0f)
            drawCircle(color = Color(0xFF4A4A4A).copy(alpha = a), radius = mr, center = Offset(x, y))
            val moonPath = Path().apply {
                addOval(Rect(Offset(x - mr, y - mr), Size(mr * 2f, mr * 2f)))
            }
            clipPath(moonPath) {
                drawCircle(
                    color = Color(0xFFE8E8E8).copy(alpha = a),
                    radius = mr,
                    center = Offset(x + litDir.x * 2f * mr * (1f - illum), y + litDir.y * 2f * mr * (1f - illum)),
                )
            }
            drawCircle(color = Color.White.copy(alpha = 0.3f * a), radius = mr, center = Offset(x, y), style = Stroke(width = 1f))
        }
        ChartKind.SUN -> {
            // Mesmo desenho do Sol da carta (SkyChartScreen): disco
            // âmbar 0xFFF7C042, anéis de brilho e brilho no canto.
            // A RA desenha o Sol maior (disco 14 em vez de 11), por
            // isso os raios da carta vão escalados por 14/11.
            val sc = Color(0xFFF7C042)
            drawCircle(color = sc.copy(alpha = 0.07f * a), radius = 34f, center = Offset(x, y))
            drawCircle(color = sc.copy(alpha = 0.13f * a), radius = 28f, center = Offset(x, y))
            drawCircle(color = sc.copy(alpha = 0.235f * a), radius = 22f, center = Offset(x, y))
            drawCircle(color = sc.copy(alpha = a), radius = 14f, center = Offset(x, y))
            drawCircle(color = Color.White.copy(alpha = 0.4f * a), radius = 5.6f, center = Offset(x - 4.2f, y - 4.5f))
        }
        ChartKind.SATELLITE -> {
            // Diamond as four lines, not a fresh Path per marker per
            // frame: the sensor redraws this canvas ~60×/s.
            val s = 5f
            val diamond = Color(0xFF7FB8FF).copy(alpha = a)
            drawLine(diamond, Offset(x, y - s), Offset(x + s, y), strokeWidth = 1.2f)
            drawLine(diamond, Offset(x + s, y), Offset(x, y + s), strokeWidth = 1.2f)
            drawLine(diamond, Offset(x, y + s), Offset(x - s, y), strokeWidth = 1.2f)
            drawLine(diamond, Offset(x - s, y), Offset(x, y - s), strokeWidth = 1.2f)
            drawCircle(color = Color(0xFF7FB8FF).copy(alpha = a), radius = 1.5f, center = Offset(x, y))
        }
        ChartKind.COMET -> {
            // Núcleo branco com brilho, cauda larga e suave bege e
            // uma linha fina azul ao lado — a cauda aponta para longe
            // do Sol, como na carta (antes ia sempre na diagonal
            // para cima-esquerda, mesmo com o Sol noutro lado). A
            // cauda é larga na cabeça e afunila até à ponta; a cabeça
            // leva 3 anéis cinzentos (1,67 / 2,4 / 3,5 R).
            val tailDir = sunXY?.let { s ->
                val dx = x - s.x
                val dy = y - s.y
                val len = sqrt(dx * dx + dy * dy)
                if (len > 1f) Offset(dx / len, dy / len) else Offset(-0.7f, -0.7f)
            } ?: Offset(-0.7f, -0.7f)
            val tailLen = 60f
            val endX = x + tailDir.x * tailLen
            val endY = y + tailDir.y * tailLen
            val px = -tailDir.y
            val py = tailDir.x
            val tailPath = Path().apply {
                moveTo(x + px * 2f, y + py * 2f)
                lineTo(x - px * 2f, y - py * 2f)
                lineTo(endX + px * 0.5f, endY + py * 0.5f)
                lineTo(endX - px * 0.5f, endY - py * 0.5f)
                close()
            }
            drawPath(tailPath, Color(0xFFB8A88A).copy(alpha = 0.5f * a))
            drawLine(
                color = Color(0xFF7AA8D8).copy(alpha = 0.8f * a),
                start = Offset(x + px * 3f, y + py * 3f),
                end = Offset(x + tailDir.x * tailLen * 1.15f + px * 3f, y + tailDir.y * tailLen * 1.15f + py * 3f),
                strokeWidth = 1.5f,
            )
            drawCircle(color = Color.White.copy(alpha = 0.08f * a), radius = 14f, center = Offset(x, y))
            drawCircle(color = Color.White.copy(alpha = 0.054f * a), radius = 9.6f, center = Offset(x, y))
            drawCircle(color = Color.White.copy(alpha = 0.21f * a), radius = 6.7f, center = Offset(x, y))
            drawCircle(color = Color.White.copy(alpha = a), radius = 4f, center = Offset(x, y))
        }
        ChartKind.SHOWER -> {
            for (angle in 0 until 8) {
                val rad = angle * PI / 4.0
                val dx = cos(rad).toFloat() * 7f
                val dy = sin(rad).toFloat() * 7f
                drawLine(
                    color = Color.White.copy(alpha = 0.7f * a),
                    start = Offset(x - dx * 0.4f, y - dy * 0.4f),
                    end = Offset(x + dx, y + dy),
                    strokeWidth = 1f,
                )
            }
        }
        ChartKind.BLACK_HOLE -> {
            // Coroa de eclipse (redesign 8168): disco preto, anel
            // âmbar claro fino na borda e anéis que somem para fora
            // (1,29 / 1,53 / 2,5 R). O anel é âmbar claro, não
            // laranja vivo — a RA usava 0xFFFF8C3A com o anel a 6 px.
            val ring = Color(0xFFFABE5E)
            drawCircle(color = ring.copy(alpha = 0.05f * a), radius = 12.5f, center = Offset(x, y))
            drawCircle(color = ring.copy(alpha = 0.084f * a), radius = 7.65f, center = Offset(x, y))
            drawCircle(color = ring.copy(alpha = 0.161f * a), radius = 6.45f, center = Offset(x, y))
            drawCircle(color = Color.Black.copy(alpha = a), radius = 5f, center = Offset(x, y))
            drawCircle(color = ring.copy(alpha = a), radius = 5f, center = Offset(x, y), style = Stroke(width = 1.5f))
        }
        ChartKind.QUASAR -> {
            // Jato vertical (redesign 8169): núcleo branco, anéis
            // cinza-azuis (1,43 / 1,86 / 2,43 R) e um jato fino para
            // cima e para baixo, afunilado, com ~6,5 R de comprimento.
            val jet = Color(0xFF8AA8C8)
            val core = 4f
            drawCircle(color = jet.copy(alpha = 0.15f * a), radius = core * 2.43f, center = Offset(x, y))
            drawCircle(color = jet.copy(alpha = 0.21f * a), radius = core * 1.86f, center = Offset(x, y))
            drawCircle(color = jet.copy(alpha = 0.33f * a), radius = core * 1.43f, center = Offset(x, y))
            val jetLen = 26f
            val jetW = 0.9f
            val jetUp = Path().apply {
                moveTo(x - jetW, y - core)
                lineTo(x + jetW, y - core)
                lineTo(x, y - jetLen)
                close()
            }
            drawPath(jetUp, jet.copy(alpha = 0.55f * a))
            val jetDown = Path().apply {
                moveTo(x - jetW, y + core)
                lineTo(x + jetW, y + core)
                lineTo(x, y + jetLen)
                close()
            }
            drawPath(jetDown, jet.copy(alpha = 0.55f * a))
            drawLine(color = jet.copy(alpha = 0.8f * a), start = Offset(x, y - core), end = Offset(x, y - jetLen), strokeWidth = 1f)
            drawLine(color = jet.copy(alpha = 0.8f * a), start = Offset(x, y + core), end = Offset(x, y + jetLen), strokeWidth = 1f)
            drawCircle(color = Color.White.copy(alpha = a), radius = core, center = Offset(x, y))
        }
        ChartKind.CONSTELLATION -> Unit // Só o rótulo, como na carta.
        ChartKind.CHICKEN -> Unit // A galinha não entra na RA.
    }
    }
}
