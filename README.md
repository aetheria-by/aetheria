**Idiomas:**

| 🇧🇷<br>**[Português](README.md)** | 🇮🇹<br>**[Italiano](README.it.md)** | 🇷🇺<br>**[Русский](README.ru.md)** | 🇬🇧<br>**[English](README.en.md)** | 🇪🇸<br>**[Català](README.ca.md)** |
|:---:|:---:|:---:|:---:|:---:|

# Aetheria

> **Aetheria** é um aplicativo de astronomia para Android, centrado na noite: o topo
> da tela é o céu — observação, Lua, Via Láctea, planetas, meteoros, aurora,
> eclipses e satélites — e o clima fica como apoio para observar. Sem contas, sem
> anúncios, sem rastreamento, sem Google Play Services.

Em desenvolvimento contínuo · Pacote `dev.aetheria` · Android 7.0+

**Baixar:** [lista de releases](https://github.com/aetheria-by/aetheria/releases) — escolha a versão e baixe o APK.

## O aplicativo

A tela inicial reúne o essencial dos dois lados do céu, em 6 seções:

**Umbral (a noite)**
- **Via Láctea esta noite** — janela desta noite, ou "sem janela esta noite" com a próxima data e horas
- **Observação de estrelas hoje** — escore de 0 a 100% com a escala Ruim / Razoável / Boa / Excelente, nuvens, luar e melhor hora
- **Próximas 30 noites** — calendário lunar

**Lume (o dia)**
- **Arco do Sol** — primeira luz, nascer, pôr e última luz, com a duração do dia
- **Sol hoje** — direção do pôr do sol, meio-dia solar, elevação, hora dourada e hora azul
- **Luz do dia** — variação em relação a ontem, gráfico anual, dia mais longo e mais curto, solstício

As guias **Umbral** e **Lume** (barra inferior) reúnem o restante: mapa do céu,
calendário de eventos, apontador do céu, planetas visíveis, chuvas de meteoros,
aurora e clima espacial, eclipses, satélites, cometas, catálogo Messier, busca de
objetos, simulador de campo de visão, diário de observação e os cartões de apoio
à observação (nebulosidade, precipitação, visibilidade, qualidade do ar, índice UV,
sensação térmica, conforto térmico, seeing e nuvens da noite).

## Novidades da 13.8.1

- **Memória do céu local** — o histórico de seeing, Via Láctea e orvalho daquele lugar, só no aparelho, sem conta nem nuvem
- **Modo apagão de luz** — vermelho extremo, sem luz branca ou azul, sem notificações não astronômicas, brilho no mínimo
- **O que eu não vou ver** — diz honestamente o que não vai dar para ver hoje e o motivo
- **Registro de "quase" no diário** — estava quase, mas nublou; apareceu 3 minutos e sumiu; só pelo canto do olho
- **Ponteiro com pare e respire** — 15 a 20 segundos de tela quase preta, só com o nome e a altitude
- **Calendário invertido** — mostra as piores noites do mês
- **Exportar o diário em arquivo local** — com textos, áudios e fotos, e importar de volta, sem nuvem e sem conta
- **Janela de escuro total da noite** — com contagem regressiva
- **Lista da noite** — com os alvos escolhidos antes de sair e marcados ao encontrar
- **Temporizador de adaptação do olho** — 20 a 30 minutos em tela vermelha
- **Modo Órbita** — ao entrar na órbita de um planeta, a carta do céu passa a ser um mapa de órbita, com as luas 50% menores e nas distâncias próximas das reais

## O que mudou desde a 13.8.1

- **Modo Órbita automático** — ao dar zoom num planeta, a carta passa a ser um mapa de órbita, com a órbita completa e todas as luas do planeta nas distâncias próximas das reais (Júpiter 115, Saturno 274, Urano 29, Netuno 16); a órbita do Sol mostra os planetas, e do mapa solar dá para entrar na órbita de um planeta e voltar
- **248 fotos reais** — todos os objetos que têm foto real verificável levam foto real na ficha
- **Modo Translúcido** — em Aparência, o Visual do Card pode ser Preenchido ou Translúcido (ativo por padrão); o efeito vale para toda a interface
- **Busca ao lado da pílula** — botão com lupa ao lado da barra de navegação, que abre a mesma busca da carta do céu
- **Melhorias no desempenho e usabilidade**

O código de cada funcionalidade de astronomia, num zip próprio, está em
[Funcionalidades do Aetheria — códigos](https://github.com/aetheria-by/aetheria-by/blob/main/FUNCOES.md).

## Funções de astronomia

- **Noite astronômica** — primeira e última luz calculadas pela elevação do Sol (−18°), não por horários fixos
- **Hora dourada e hora azul** — pela elevação do Sol
- **Janela da Via Láctea** — quando o núcleo galáctico está acima do horizonte durante a noite astronômica
- **Planetas visíveis** — Mercúrio a Saturno, por elementos keplerianos (JPL), com altura, direção, magnitude, nascer e pôr
- **Chuvas de meteoros** — 17 chuvas (IMO 2026), pico, ZHR, radiante, corpo parental e a Lua na noite do pico
- **Aurora e clima espacial** — índice Kp em tempo real e previsão de 3 dias (NOAA SWPC)
- **Eclipses** — 24 eventos 2026–2030 (Espenak/NASA), com visibilidade no Brasil
- **Apontador do céu** — guiado: o melhor alvo visível agora lidera, com a instrução direta ("Aponta o celular para NNO 329°, 88° acima do horizonte") e uma seta ao vivo que indica para onde virar e quanto subir ou descer; por baixo fica a lista do que está na direção para onde o celular aponta (planetas, Lua, núcleo da Via Láctea, objetos de Messier e constelações), com direção, altura, melhor hora para foto, equipamento necessário e dicas de foto; funciona também com a câmera: o alvo aparece sobre a imagem real do céu. Para alvos difíceis, o modo "pare e respire" faz uma pausa de 15 a 20 segundos em tela quase preta, só com o nome e a altitude
- **Mapa do céu completo** — carta celeste desenhada e ao vivo, só linhas finas a ligar as estrelas e rótulos, sem figuras nem foto de fundo; estrelas, constelações, objetos de Messier, planetas, Lua e núcleo da Via Láctea, com −1 h / agora / +1 h; Lua e Sol maiores; e o Modo Órbita: ao entrar na órbita de um planeta, a carta passa a ser um mapa de órbita, com as luas nas distâncias próximas das reais
- **Calendário de eventos astronômicos** — eclipses, chuvas de meteoros, oposições e conjunções de planetas, elongações de Mercúrio e Vênus e passagens da ISS num só lugar, com lembretes
- **Cometas brilhantes** — os cometas fracos também aparecem na busca, marcados como só de telescópio, com magnitude; quando há um cometa visível, onde está, magnitude e melhor hora (elementos orbitais do JPL Small-Body Database)
- **Catálogo Messier completo** — os 110 objetos com busca e filtro por tipo (nebulosa, aglomerado, galáxia), magnitude, tamanho, constelação e melhor época; as galáxias mostram o tipo: espiral, espiral barrada, elíptica, lenticular, irregular; tocar num objeto leva ao apontador guiado dele
- **Busca de objetos** — pesquisar qualquer estrela, planeta, objeto Messier ou constelação e ir direto para ele, no apontador guiado ou na carta do céu
- **Simulador de campo de visão** — distância focal e abertura do telescópio e sensor da câmera, para ver o enquadramento de cada alvo e planear a foto; com explicação curta e exemplo de uso
- **ISS ao vivo no mapa** — posição da estação em tempo real no mapa, com a trajetória, a linha dia/noite e as próximas passagens
- **Nuvens hora a hora da noite** — gráfico da nebulosidade ao longo da noite astronômica, para planear a saída
- **Nascer e pôr da Lua** — horas do nascer e do pôr da Lua e a percentagem iluminada, junto ao calendário lunar
- **Diário de observação** — registar o que se viu, com data, lugar e notas, guardado só no aparelho, sem conta nem nuvem; com registro "Quase" (estava quase, mas nublou) e exportação e importação do diário em arquivo local
- **Previsão de seeing** — estabilidade do ar para astrofotografia esta noite, a partir de nebulosidade, vento e humidade
- **Passagens de satélites** — ISS, Tiangong e Hubble, com hora, direção e elevação (TLEs do CelesTrak)
- **Planejador de foto** — melhor noite e hora nos próximos 30 dias para Via Láctea, Lua ou planeta
- **Alerta de orvalho** — avisa quando o orvalho pode embaçar a lente
- **Modo noturno vermelho** — preserva a visão noturna

## Widgets

Sete widgets astronômicos na tela inicial: observação de estrelas, Lua, Via Láctea,
arco do Sol, planetas, ISS e satélites, e Umbral & Lume (Sol/Lua). Um toque num widget
abre a seção correspondente no app.

## Alertas e notificações

Tudo opcional, em **Configurações → Alertas e notificações**. Cada alerta tem uma tela
própria, com configurações, explicação do funcionamento e botão de teste.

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

Aparência moderna e profissional, com os componentes do
Material 3 Expressive: tema Sistema / Claro / Escuro, Preto OLED, cores do plano
de fundo (Material You) ou personalizadas, cantos arredondados, cartões preenchidos.
Três fontes: **Padrão** (Google Sans Flex), **Espacial** (Space Grotesk) e **Dislexia** (OpenDyslexic, com maior espaçamento entre letras e linhas). Em Aparência, o **Visual do Card** pode ser Preenchido ou Translúcido.

## Privacidade

- **Sem contas, sem anúncios, sem análise, sem rastreamento.**
- A localização serve apenas para calcular o céu e obter o nome do lugar.
- **Sem Google Play Services**: a localização usa o `LocationManager` do Android, e o app funciona em ROMs sem Google (GrapheneOS, LineageOS, CalyxOS, /e/OS).
- O aplicativo só se conecta a:
  - [Open-Meteo](https://open-meteo.com) — previsão, qualidade do ar e busca de lugares (CC BY 4.0)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) — nome do lugar
  - [NOAA SWPC](https://services.swpc.noaa.gov) — índice Kp (domínio público, governo dos EUA)
  - [CelesTrak](https://celestrak.org) — elementos orbitais (TLEs) de satélites
  - [GitHub](https://github.com/aetheria-by/aetheria/releases) — verificação de atualizações (pode ser desligada)

## Instalar

1. Abra a **[lista de releases](https://github.com/aetheria-by/aetheria/releases)** no celular, escolha a versão e baixe o arquivo `app-release.apk`.
2. Abra o arquivo baixado. Se o Android perguntar, permita que o navegador ou o gerenciador de arquivos **instale apps desconhecidos**.
3. Toque em **Instalar**.

### Atualizações

O app verifica as **Releases** deste repositório ao abrir (no máximo a cada 6 horas)
e oferece as novas versões numa janela. Toque em **Atualizar** e o Android pede para
confirmar a instalação. É possível desligar a verificação ou fazê-la manualmente em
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
ele. O Gradle baixa por conta própria a versão da plataforma necessária.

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
Os bugs são informados aqui, não no repositório original.

## Créditos

- Este app é baseado no **Expressive Weather by visiuun** —
  [repositório original](https://github.com/visiuun/expressive-weather) — e foi
  modificado pela Aetheria.
- Previsão e qualidade do ar por **[Open-Meteo.com](https://open-meteo.com)**, licença
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), a partir de serviços
  meteorológicos nacionais e do Copernicus CAMS.
- Nomes de lugares e mapas © **[OpenStreetMap](https://www.openstreetmap.org/copyright)**
  colaboradores, ODbL.
- Clima espacial: **[NOAA Space Weather Prediction Center](https://www.swpc.noaa.gov)**.
  Elementos orbitais: **[CelesTrak](https://celestrak.org)**. Eclipses: catálogo de
  Fred Espenak / NASA GSFC. Chuvas de meteoros: Organização Internacional de Meteoros (IMO).
  Cometas: elementos orbitais do **[JPL Small-Body Database](https://ssd.jpl.nasa.gov/sbdb.cgi)**.
  Catálogo Messier: **[SEDS](https://messier.obspm.fr)**.
- Fontes: **Google Sans Flex** e **Space Grotesk** (SIL Open Font License),
  **OpenDyslexic** (SIL OFL).
- Carta do céu: fotos reais de nebulosas e galáxias dos
  **[DESI Legacy Imaging Surveys](https://www.legacysurvey.org)**; foto de M87* da
  **[Event Horizon Telescope Collaboration](https://eventhorizontelescope.org)**; textura
  do Sol da **[NASA Solar Dynamics Observatory (SDO)](https://sdo.gsfc.nasa.gov)**;
  planetas confirmados do **[NASA Exoplanet Archive](https://exoplanetarchive.ipac.caltech.edu)**.
- Desenho, movimento e cor do **Material 3 Expressive** (Google).

## Licença

O código tem duas partes, com licenças diferentes — ver o arquivo `NOTICE` na raiz:

- **Código novo da Aetheria** (funções de astronomia e todas as modificações):
  livre para usar, modificar e partilhar para fins **não comerciais**.
  A Aetheria não exige crédito algum por nada.
- **Código original**: **[CC BY-NC 4.0](LICENSE)** — livre para usar, modificar e
  partilhar para fins **não comerciais**, desde que se indique o que foi alterado.
  O crédito ao autor original está em Créditos, acima.

> Não há dono, não há licença a pedir. O que se fez, fez-se para ser usado.

© 2026 Aetheria
