**Idiomas:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** é um aplicativo de astronomia para Android, reconstruído a partir do
> [Expressive Weather](https://github.com/visiuun/expressive-weather), de
> [visiuun](https://github.com/visiuun). O topo da tela é o céu noturno — escore de
> observação, Lua, melhor hora, janela da Via Láctea, planetas, chuvas de meteoros,
> aurora, eclipses e passagens de satélites — e o clima fica só como apoio para
> observar o céu. Sem contas, sem anúncios, sem rastreamento, sem Google Play Services.
> O ícone é a logomarca Aetheria (círculo fino branco e crescente branco sobre preto).

Versão atual: **13.8** · Pacote `dev.aetheria` · Android 7.0+

## O aplicativo

A tela inicial tem só o mais útil dos dois lados do céu, em 6 seções:

**Umbral (a noite)**
- **Via Láctea esta noite** — janela desta noite, ou "sem janela esta noite" com a próxima data e horas
- **Observação de estrelas hoje** — escore de 0 a 100% com a escala Ruim / Razoável / Boa / Excelente, nuvens, luar e melhor hora
- **Próximas 30 noites** — calendário lunar

**Lume (o dia)**
- **Arco do Sol** — primeira luz, nascer, pôr e última luz, com a duração do dia
- **Sol hoje** — direção do pôr do sol, meio-dia solar, elevação, hora dourada e hora azul
- **Luz do dia** — variação em relação a ontem, gráfico anual, dia mais longo e mais curto, solstício

As guias **Umbral** e **Lume** (barra inferior) trazem o resto: apontador do céu,
planetas visíveis, chuvas de meteoros, aurora e clima espacial, eclipses, satélites,
planejador de foto e os cartões de apoio à observação (nebulosidade, precipitação,
visibilidade, qualidade do ar, índice UV, sensação térmica, conforto térmico).

## Funções de astronomia

- **Noite astronômica verdadeira** — primeira e última luz calculadas pela elevação do Sol (−18°), não por horários fixos
- **Hora dourada e hora azul** — pela elevação do Sol
- **Janela da Via Láctea** — quando o núcleo galáctico está acima do horizonte durante a noite astronômica
- **Planetas visíveis** — Mercúrio a Saturno, por elementos keplerianos (JPL), com altura, direção, magnitude, nascer e pôr
- **Chuvas de meteoros** — 17 chuvas (IMO 2026), pico, ZHR, radiante, corpo parental e a Lua na noite do pico
- **Aurora e clima espacial** — índice Kp em tempo real e previsão de 3 dias (NOAA SWPC)
- **Eclipses** — 24 eventos 2026–2030 (Espenak/NASA), com visibilidade no Brasil
- **Apontador do céu** — aponta o celular para o céu e vê o que está naquela direção (planetas, Lua, núcleo da Via Láctea), com direção, altura e melhor hora para foto
- **Passagens de satélites** — ISS, Tiangong e Hubble, com hora, direção e elevação (TLEs do CelesTrak)
- **Planejador de foto** — melhor noite e hora nos próximos 30 dias para Via Láctea, Lua ou planeta
- **Alerta de orvalho** — avisa quando o orvalho pode embaçar a lente
- **Modo noturno vermelho** — preserva a visão noturna

## Widgets

Sete widgets astronômicos na tela inicial: observação de estrelas, Lua, Via Láctea,
arco do Sol, planetas, ISS e satélites, e Umbral & Lume (Sol/Lua). Toque num widget
para abrir a seção correspondente no app.

## Alertas e notificações

Tudo opcional, em **Configurações → Alertas e notificações**. Cada alerta tem sua
tela com configurações, explicação de como funciona e botão de teste.

| Alerta | O que faz |
|---|---|
| **ISS** | Avisa quando uma passagem visível da ISS, Tiangong ou Hubble começa na próxima hora |
| **Chuva de meteoros** | Avisa no dia do pico de uma chuva de meteoros |
| **Eclipse** | Avisa na véspera e no dia de um eclipse visível do Brasil |
| **Aurora** | Vigília quando o Kp atinge o limiar da sua latitude |
| **Via Láctea** | Avisa quando há janela da Via Láctea esta noite |
| **Observação de estrelas** | Avisa quando a noite atinge o escore de observação que você escolheu |
| **Orvalho** | Avisa quando o orvalho pode embaçar a lente (no máximo 1 vez por noite) |

## Aparência

O desenho é o do criador original, moderno e profissional, com os componentes do
Material 3 Expressive: tema Sistema / Claro / Escuro, Preto OLED, cores pelo plano
de fundo (Material You) ou personalizadas, cantos arredondados, cartões preenchidos.
Fonte padrão Google Sans Flex; **Space Grotesk** como opção secundária; opção de
leitura para dislexia (OpenDyslexic) com maior espaçamento entre letras e linhas.

## Privacidade

- **Sem contas, sem anúncios, sem análise, sem rastreamento.**
- A localização só serve para calcular o céu e buscar o nome do lugar.
- **Sem Google Play Services**: a localização usa o `LocationManager` do Android, e o app funciona em ROMs sem Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- Os dados de rede vão só para:
  - [Open-Meteo](https://open-meteo.com) — previsão, qualidade do ar e busca de lugares (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nome do lugar
  - [NOAA SWPC](https://services.swpc.noaa.gov) — índice Kp (domínio público, governo dos EUA)
  - [CelesTrak](https://celestrak.org) — elementos orbitais (TLEs) de satélites
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — verificação de atualizações (pode ser desligada)

## Instalar

1. Abra a **[última release](https://github.com/aetheria-by/aetheria/releases/latest)** no celular e baixe o arquivo `aetheria-13.8.apk`.
2. Abra o arquivo baixado. Se o Android perguntar, permita que o navegador ou o gerenciador de arquivos **instale apps desconhecidos**.
3. Toque em **Instalar**.

### Atualizações

O app verifica as **Releases** deste repositório ao abrir (no máximo a cada 6 horas)
e oferece as novas versões numa janela. Toque em **Atualizar** e o Android pede para
confirmar a instalação. Dá para desligar ou verificar manualmente em
*Configurações → Atualizações*. A verificação é um único pedido anônimo à API pública
do GitHub. A instalação por cima só funciona se o APK novo tiver a mesma assinatura
do instalado.

## Compilar

Precisa de um **JDK 17 ou mais recente**. O resto (Gradle, Android Gradle Plugin,
bibliotecas e a plataforma do Android SDK) é baixado automaticamente na primeira build.

```bash
git clone https://github.com/aetheria-by/aetheria.git
cd aetheria
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

O APK fica em `app/build/outputs/apk/release/`. Ou abra a pasta no
**Android Studio** e aperte *Run*.

Se ainda não tiver o Android SDK, instale o
[Android Studio](https://developer.android.com/studio) ou as ferramentas de linha
de comando uma vez e aponte `ANDROID_HOME` (ou `sdk.dir` em `local.properties`) para
ele. O Gradle baixa sozinho a versão da plataforma de que precisa.

<details>
<summary><b>Assinar suas próprias builds de release</b></summary>

Sem chave, as builds de release são assinadas com a chave de depuração, o que serve
para testar. Para assinar com sua própria chave, crie `keystore.properties` na raiz
do projeto (o arquivo é ignorado pelo git):

```properties
storeFile=app/release.jks
storePassword=sua-senha-do-keystore
keyAlias=seu-alias
keyPassword=sua-senha-da-chave
```

Ou use as variáveis de ambiente `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` e `SIGNING_KEY_PASSWORD`.

Atenção: o Android só instala uma atualização por cima de um app se as duas forem
assinadas com a mesma chave. Builds assinadas por você não atualizam a release
oficial, e vice-versa.

</details>

<details>
<summary><b>Estrutura do projeto</b></summary>

```
app/src/main/java/dev/vis/weather/
├── alerts/     motor de alertas, notificações, agendamento (WorkManager + alarmes exatos)
├── data/       cliente Open-Meteo, modelos, astronomia (planetas, meteoros, eclipses,
│               satélites, apontador do céu, planejador de foto), preferências, cache
├── ui/         telas em Jetpack Compose: principal, Umbral, Lume, alertas, configurações
│   ├── components/   gráficos, cartões, ícones, bússola, efeitos de sensor, linhas de configuração
│   ├── detail/       telas de detalhe do Sol, da Lua e dos índices
│   └── theme/        cor, tipografia
└── widget/     widgets em Jetpack Glance, atualização em segundo plano, arte dos widgets
```

Feito com Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance e
WorkManager. A única outra biblioteca é o
[material-color-utilities](https://github.com/jordond/MaterialKolor) para os esquemas
de cor.

</details>

## Informar um bug

Abra um [issue neste repositório](https://github.com/aetheria-by/aetheria/issues).
O app é da Aetheria; os bugs se informam aqui, não no repositório original.

## Créditos

- Este app é baseado no **Expressive Weather**, de **visiuun** —
  [repositório original](https://github.com/visiuun/expressive-weather).
  O crédito é só do criador original, exatamente como ele exigiu na licença dele.
- Previsão e qualidade do ar por **[Open-Meteo.com](https://open-meteo.com)**, licença
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partir de serviços
  meteorológicos nacionais e do Copernicus CAMS.
- Nomes de lugares e mapas © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  colaboradores, ODbL.
- Clima espacial: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elementos orbitais: **[CelesTrak](https://celestrak.org)**. Eclipses: catálogo de
  Fred Espenak / NASA GSFC. Chuvas de meteoros: Organização Internacional de Meteoros (IMO).
- Fontes: **Google Sans Flex** e **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Desenho, movimento e cor do **Material 3 Expressive** (Google).

## Licença

O código tem duas partes, com licenças diferentes — ver o arquivo `NOTICE` na raiz:

- **Código original** (Expressive Weather, de visiuun): **[CC BY-NC 4.0](LICENSE)** —
  livre para usar, mudar, bifurcar e partilhar para fins **não comerciais**, desde que
  se dê crédito com "Expressive Weather by visiuun" e um link para o repositório
  original, e se diga o que foi mudado.
- **Código novo da Aetheria** (funções de astronomia e todas as modificações):
  **domínio público**. A Aetheria não exige crédito algum por nada.

> Não há dono, não há licença a pedir. O que se fez, fez-se para ser usado.

© 2026 Aetheria
