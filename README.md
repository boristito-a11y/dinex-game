# Batalla de la Quincena

**Defiende tu sueldo de los gastos hormiga… y gana Dinex Plus.**

[![Ver el tráiler en YouTube](https://img.youtube.com/vi/vOh2YrW-vGQ/maxresdefault.jpg)](https://youtu.be/vOh2YrW-vGQ)

▶ **Tráiler:** https://youtu.be/vOh2YrW-vGQ

Videojuego de estrategia en carriles para Android, extensión de **DINEX** (app de finanzas personales). Michi, el hermanito gato de Dinex, te guía en 12 niveles: entrenas mineros para juntar oro, armas un ejército y derribas la Torre de los gastos (Hormigas, Suscripciones, Antojos, Ofertas, Cuotas… y el Rey Fin de Mes). Cada enemigo representa un mal hábito financiero real. Al vencer a los jefes, el jugador gana días de **Dinex Plus** (S/5 al mes) como recompensa.

## Funcionalidades
- Campaña de 12 niveles en 4 eras, con mapa y estrellas.
- Batalla en tiempo real: 5 carriles, mina central, 25 s de preparación, órdenes Defender / Avanzar / Replegar.
- 7 tropas que se desbloquean por nivel y 8 enemigos con jefes.
- Armería con mejoras pagadas con gemas y Bestiario que se desbloquea al avanzar.
- Progreso guardado en el dispositivo.

## Tecnologías
- **Kotlin** + **Jetpack Compose** (Material 3, Canvas para el campo de batalla).
- Arquitectura **MVVM**: `GameViewModel` expone `StateFlow`; la lógica vive en un `Engine` en Kotlin puro (sin Android) probado con **JUnit**.
- Patrón **Repository** (`SaveRepository`) con SharedPreferences + JSON en `Dispatchers.IO`.
- Arte 2D ilustrado, animado por código (balanceo, impulso de ataque, golpe, respiración).

```
app/src/main/java/com/dinex/batalla/
├── game/     Engine, Catalog (tropas, enemigos, niveles), SaveData
├── data/     SaveRepository
├── render/   Escenario, cámara, personajes y sprites (Canvas)
└── ui/       GameViewModel, pantallas Compose y componentes
```

## ¿Y la IA?
La IA del proyecto está en **DINEX**: Gemini analiza los gastos del usuario y da consejos. Este juego no usa IA; refuerza esos mismos consejos con mecánicas (cada enemigo es un gasto que la IA de DINEX detecta).

## Integración con DINEX
El juego es una APK separada (`com.dinex.batalla`). DINEX puede abrirlo con un botón "Jugar y ganar Plus" mediante un `Intent` al paquete, sin cambiar este repositorio.

## Cómo ejecutarlo
1. Abrir la carpeta en Android Studio (JDK 17).
2. Ejecutar `app` en un celular Android 7.0+ en horizontal.
3. Pruebas: `./gradlew testDebugUnitTest`

## Capturas
| Menú | Campaña | Batalla |
|---|---|---|
| ![Menú](docs/menu.png) | ![Campaña](docs/campana.png) | ![Batalla](docs/batalla.png) |

## Enlaces
- Video demo: _(pendiente)_
- Vitrina: _(pendiente)_
- App principal: https://github.com/yefersonquispe-cloud/DINEX
