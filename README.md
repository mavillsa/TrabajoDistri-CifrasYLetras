# Cifras y Letras

Trabajo de **Sistemas Distribuidos** (Grado en Ingeniería Informática, Universidad de La Rioja, curso 2026-27).

**Autor:** Manuel Villota Sancho

Versión en red del concurso de televisión *Cifras y Letras*, hecha en Java con arquitectura cliente-servidor. El servidor organiza partidas de dos jugadores, que juegan a la vez desde clientes distintos. Cada partida tiene una ronda de letras y una ronda de cifras, y al final se actualiza un ranking global que se guarda en XML y también se puede consultar desde el navegador.

## Cómo ejecutarlo

1. Ejecutar `servidor.Servidor`. Arranca el servidor del juego en el puerto **6666** y la web del ranking en el puerto **8080**.
2. Ejecutar dos clientes. Se puede usar `cliente.Cliente` (consola) o `cliente.ClienteGUI` (ventana gráfica), e incluso mezclarlos.
3. Para ver el ranking desde el navegador: **http://localhost:8080**

El fichero `palabras.txt` tiene que estar en la raíz del proyecto. El fichero `ranking.xml` se crea solo al terminar la primera partida.

## Reglas y puntuación

**Ronda de letras.** El servidor reparte 9 letras (4 vocales y 5 consonantes) y cada jugador tiene que formar la palabra más larga posible usando cada letra una sola vez. La palabra tiene que existir en el diccionario. Se gana 1 punto por cada letra.

**Ronda de cifras.** El servidor reparte 6 números y un objetivo entre 101 y 999. Cada jugador dice el número al que ha conseguido llegar. Si acierta exacto gana 10 puntos, si se queda a 5 o menos gana 7 y si se queda a 10 o menos gana 5. Al terminar la ronda, el servidor enseña la mejor solución posible.

**Bonus de rapidez.** En cada ronda, el primer jugador que responde gana 1 punto extra, siempre que haya puntuado en esa ronda.

## Protocolo de mensajes

La comunicación es por texto, un mensaje por línea.

| Mensaje | Dirección | Significado |
|---|---|---|
| `NOMBRE x` | cliente → servidor | El jugador se presenta |
| `EMPIEZA a,b` | servidor → cliente | Empieza la partida |
| `LETRAS A, B, ...` | servidor → cliente | Letras de la ronda |
| `PALABRA x` | cliente → servidor | Palabra del jugador |
| `CIFRAS 1,2,... OBJETIVO n` | servidor → cliente | Números y objetivo |
| `NUMERO n` | cliente → servidor | Número al que ha llegado |
| `RESULTADO nombre:resp:pts ...` | servidor → cliente | Resultado de la ronda |
| `SOLUCION n = cuenta` | servidor → cliente | Mejor solución de cifras |
| `FINPARTIDA nombre:total ...` | servidor → cliente | Puntos finales |
| `RANKING nombre:part:gan:pts ...` | servidor → cliente | Ranking global |

## Clases

**Paquete `servidor`**
- `Servidor`: acepta jugadores y, cada vez que hay dos, lanza una partida en el pool de hilos. También arranca la web del ranking.
- `Partida`: lleva la partida completa: las dos rondas, la puntuación, el diccionario y el envío del ranking.
- `LeerRespuesta`: tarea que se encarga de un jugador durante una ronda. Le manda la ronda y espera su respuesta.
- `BuscaSolucion`: tarea que busca la mejor cuenta de la ronda de cifras empezando por una pareja concreta de números.
- `Solucion`: guarda un número alcanzado y la cuenta para llegar a él.
- `Ranking`: lee y actualiza el ranking global en `ranking.xml`.
- `ServidorWeb`: servidor HTTP en el puerto 8080 que atiende al navegador.
- `PeticionWeb`: atiende una petición HTTP y devuelve la página del ranking.

**Paquete `cliente`**
- `Cliente`: cliente de consola.
- `ClienteGUI`: cliente con interfaz gráfica en Swing.

## Contenidos de la asignatura que se usan

**Sockets TCP y servidor concurrente.** El servidor acepta conexiones con `ServerSocket` y cada partida se ejecuta en un hilo de un pool (`Executors.newCachedThreadPool`). Así se pueden jugar varias partidas a la vez sin que se bloqueen entre ellas.

**Hilos, `join` y `CyclicBarrier`.** En cada ronda se lanza un hilo por jugador (`LeerRespuesta`). La barrera hace que la ronda llegue a todos los jugadores a la vez, para que nadie tenga ventaja. Después, la partida espera con `join` a que todos hayan respondido antes de puntuar.

**Lista sincronizada.** El orden de llegada de las respuestas se guarda en una `Collections.synchronizedList`, porque varios hilos escriben en ella a la vez. Ese orden es el que decide el bonus de rapidez.

**`static synchronized` en el diccionario.** El diccionario se carga una sola vez en un `HashSet` estático que comparten todas las partidas. El método de carga es `static synchronized` para que, si dos partidas empiezan a la vez, no lo carguen las dos ni una lo use a medio cargar.

**`Callable`, `Future` y patrón jefe/empleados.** Para calcular la solución de la ronda de cifras, el problema se divide en 15 tareas, una por cada pareja de números con la que se puede empezar. Se reparten en un pool fijo con tantos hilos como núcleos tenga el ordenador (`Runtime.getRuntime().availableProcessors()`), y al final se recogen los resultados con `get()` y se elige el mejor. Las tareas se lanzan con `submit` antes de enviar las cifras a los jugadores, así que el servidor calcula la solución mientras ellos piensan.

**XML con DOM.** El ranking se guarda en `ranking.xml`. Se crea el documento si no existe, se lee con `parse`, se buscan los jugadores con `getElementsByTagName` y `getAttribute`, se modifican los valores con `setTextContent` y se guarda con un `Transformer`.

**`static synchronized` en el ranking.** Si dos partidas terminan a la vez y las dos leen, modifican y escriben el fichero al mismo tiempo, la segunda machacaría lo que escribió la primera y se perdería una partida. Con `static synchronized` solo una partida puede tocar el fichero cada vez.

**HTTP a mano.** La web del ranking es un segundo servidor en el puerto 8080 que se ejecuta en otro hilo. Cada petición se atiende en un hilo del pool. Se lee la línea de petición, se saltan las cabeceras hasta la línea vacía y se responde con la línea de estado (200 o 404), las cabeceras y el HTML. El `Content-Length` se calcula en bytes y no en caracteres, porque letras como la ó ocupan dos bytes en UTF-8.

**Hilos en el cliente gráfico.** En `ClienteGUI`, la lectura del socket se hace en un hilo aparte, porque `readLine()` se queda bloqueado y, si se hiciera en el hilo de la ventana, la interfaz se congelaría. Como los componentes de Swing solo se pueden modificar desde el hilo de la interfaz, el hilo lector le pasa cada mensaje con `SwingUtilities.invokeLater`.

## Posibles mejoras

- Partidas con más de dos jugadores o con más rondas.
- Que cada jugador elija cuántas vocales y consonantes quiere, como en el programa.
- Controlar en el servidor que un jugador se desconecte a mitad de partida.
- Comprobar en el servidor que la cuenta del jugador en la ronda de cifras es correcta, y no solo el número.