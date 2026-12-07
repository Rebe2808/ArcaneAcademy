# Mazmorras UNSA — Torre Industrial (proyecto unificado)

Juego de acción y plataformas en Java (Swing) con un solo nivel: sube la torre de 11 pisos y derrota al jefe TITÁN-9.

## Ejecutar
Requiere JDK 17 o superior. Linux/Mac: `./run.sh` · Windows: `EJECUTAR.bat` (o abrir la carpeta en el IDE y ejecutar `Main`).

Para comprobar la compilación sin abrir el juego: `EJECUTAR.bat --compilar` en Windows o `sh run.sh --compilar` en Linux/Mac. Los scripts admiten rutas con espacios.

## Controles
| Acción | Tecla |
|---|---|
| Mover | A/D o flechas |
| **Saltar** | **ESPACIO, W o flecha arriba** |
| Escaleras | W/S o flechas (cerca de una escalera) |
| Disparar / granada / golpe | J o clic izq. / K o clic der. / L |
| Pausa / sonido / menú | P / M / ESC |

## Arquitectura (POO)
```
backend  (modelo: reglas del juego, sin Swing)
  EntidadJuego  (abstracta: nombre, hp, atk, def)      <- herencia
    ├─ Jugador   (exp, nivel, vidas, historial de combate)
    └─ Enemigo   (TipoEnemigo: vida, daño, recompensas)
  TipoEnemigo (enum): AQUÍ se ajusta el balance de vida/daño
  Partida: agrega Jugador + progreso (checkpoint, puntaje, bajas)
  GestorAlgoritmos: búsqueda lineal y binaria, ordenamiento por selección (Tema 01)
  persistencia: CodecPartida · AlmacenamientoArchivo (partida + ranking)

frontend (vista + motor)
  Main -> VentanaPrincipal -> MenuPrincipalPanel / NivelPanel (extienden PanelJuego)
  NivelPanel  : teclado/ratón -> PlayerController, bucle a 60 FPS, dibuja
  juego/MundoJuego : reglas del nivel, usa Partida (backend)
  juego/Actor (abstracta) ├─ Player (usa Jugador) ├─ Enemy (usa Enemigo) ├─ Boss (usa Enemigo) └─ Pickup
  juego/Physics, Projectile, Bomb, Platform, Ladder, Camera2D, Renderer, Hud, Sfx, LevelBuilder ...
```

## Reglas de justicia (nivel único)
* Los enemigos solo ven y disparan si están en el **mismo piso** que el jugador, y sus balas se destruyen si cruzan de piso (`MundoJuego.piso`, `mismoPiso`).
* Vida de enemigos reducida (ver `TipoEnemigo`).

## Guardado
Menú *Sesión*: guardar/cargar en archivo (serialización) y ranking de mejores puntajes en `ranking.txt`. Se guarda el último punto de control, vidas y puntaje.
