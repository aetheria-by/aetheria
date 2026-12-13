# Código fonte

O código publicado vive em `app/src/main/java/dev/vis/weather/`. Os comentários no código estão em inglês, a língua comum de trabalho em programação; este guia traduz a estrutura e a função de cada parte.

## Dados e astronomia

`data/` guarda os cálculos e os dados: `Astro.kt` (Sol, Lua e céu), `Planets.kt`, `Eclipses.kt`, `MeteorShowers.kt`, `Satellites.kt` (passagens e órbitas), `SkyPointer.kt`, `SpaceWeather.kt`, `PhotoPlanner.kt`, `Observations.kt`, `Stats.kt`, além de definições, preferências, localização e atualizações.

## Interface

`ui/` guarda os ecrãs: início, dia, métricas, aparência, definições, locais, estatísticas e atualização, com componentes em `ui/components/` e secções do céu em `ui/detail/`.

## Alertas e widgets

`alerts/` guarda o motor de alertas e notificações. `widget/` guarda os widgets do ecrã inicial: Lua, arco do Sol, planetas, Via Láctea, observação e ISS. Os textos da interface vivem em `app/src/main/res/values/` e `values-pt-rBR/`.
