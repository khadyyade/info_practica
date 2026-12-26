# Laboratori 5: trajectòria, càmera de seguiment i postprocessat

Es parteix del laboratori 4 **ja acabat**. Com sempre, el projecte ve amb tot
el que havies implementat abans ja fet i només hi ha buit el que toca ara.

Són **14 `TODO`** en 5 etapes. Android Studio te'ls llista a
**View → Tool Windows → TODO**.

Aquest laboratori és la base de la pràctica Wipeout: una nau que recorre un
circuit, una càmera que la persegueix i uns efectes de pantalla que reaccionen a
la velocitat. Llegeix també la guia `Guia-Trajectoria-Frenet-Peralt.pdf`, en aquesta mateixa carpeta: explica
el perquè de tota l'etapa 3 amb més calma que els comentaris del codi.

## Abans de començar

**L'aplicació arrenca des del primer minut.** Cada `TODO` té un cos provisional
que funciona, malament però funciona: el circuit surt com una estrella de línies
creuades, la nau s'hi mou sense girar, la càmera de seguiment hi va cargolada i
la imatge no té cap efecte. Cada etapa arregla una d'aquestes coses i el
progrés es veu.

## Controls

| Gest | Què fa |
|---|---|
| Arrossegar / roda del ratolí | Càmera orbital (com al laboratori 4) |
| **Doble toc** | Activa i desactiva el turbo |
| **Toc llarg** | Alterna la càmera orbital i la de seguiment |
| **Toc sobre la icona del HUD** | Alterna la base de la nau entre mode joc i mode Frenet (icona tenyida) |

## El circuit

`assets/models/circuit.obj` és una malla de **20 vèrtexs units per 20 arestes**
feta amb Blender. Vist des de dalt:

```
                      turó (fins a y = 0.9)
                  ┌───────────<───────────┐
                  │                       │
       xicana  ┌──┘                       │
     (en S, a  └──┐                       ^   recta (x = 3)
      y = 0)   ┌──┘                       │   P0 → P4
               └──┐                       │
                  │                       │
                  └───────────>───────────┘
                     vall (fins a y = −0.4)       ← P0 és aquí baix
```

Té a propòsit els quatre llocs on el triedre de Frenet falla: una **recta**, una
**xicana**, un **turó** i una **vall**. La línia del circuit canvia de color
(cian / magenta) a cada punt de control, perquè vegis on són.

Per què una malla d'arestes i no una corba de Blender? Perquè l'exportador OBJ
converteix les corbes en una polilínia ja interpolada amb centenars de punts. Si
vols fer el teu circuit: *Add → Mesh → Plane*, fusiona'l a un vèrtex, i ves
extrudint (`E`) punt a punt. Tanca'l amb `F` entre l'últim i el primer. Exporta
amb *Forward −Z, Up Y* i sense cares.

## Què s'hi afegeix

```
corba/                          paquet nou
├── Vectors.java                donat: operacions de vectors sense crear objectes
├── CarregadorCorba.java        TODO 3
├── CorbaCatmullRom.java        TODO 4, 5
└── Trajectoria.java            TODO 7, 8, 9

objectes/
├── ObjecteGrafic.java          TODO 6     (setOrientacio)
├── CameraSeguiment.java        TODO 10    (la resta, donada)
├── LiniaCorba.java             donat: el circuit amb GL_LINE_LOOP
├── QuadPantalla.java           donat: el quad de postprocessat
└── QuadUI.java                 donat (hi afegeix temps, resplendor i conte())

textures/
└── TexturaRender.java          TODO 11

render/
├── BufferFotograma.java        TODO 12
├── Renderitzador.java          TODO 1, 13a, 13b
└── VistaGL.java                donat (doble toc, toc llarg, toc senzill)

assets/shaders/
├── ui.fra                      TODO 2
└── postprocessat.ver / .fra    TODO 14 (el .ver, donat)

assets/models/circuit.obj       donat
```

## Etapes

### Etapa 1 — Temps (TODO 1 i 2)

| TODO | On | Què |
|---|---|---|
| 1 | `Renderitzador.avancaTemps()` | `dt` i temps des de l'arrencada |
| 2 | `ui.fra` | Resplendor del HUD que batega amb `uTemps` |

Fins ara les escenes eren quietes. A partir d'aquí tot es mou, i s'ha de moure
segons el **temps real** i no segons el nombre de fotogrames: si no, la nau
aniria el doble de ràpid en un mòbil de 120 Hz que en un de 60.

**Com ho comproves:** amb el turbo, la icona del HUD batega en cian 2,5 vegades
per segon.

### Etapa 2 — La corba (TODO 3 a 5)

| TODO | On | Què |
|---|---|---|
| 3 | `CarregadorCorba.ordena()` | Ordre de recorregut a partir de les arestes |
| 4 | `CorbaCatmullRom.avalua()` | Posició, primera i segona derivada |
| 5 | `CorbaCatmullRom.parametrePerDistancia()` | Cerca binària a la taula de longitud |

**Com ho comproves:** el Logcat ha de dir exactament

```
Corba carregada: models/circuit.obj (20 vertexs, 20 arestes, 20 punts en ordre, tancada)
Catmull-Rom: 20 trams, longitud 29.20, error als punts de control 0.0e+00, |p'| minim 1.20
```

Si la longitud surt d'uns 100, els punts encara no estan en ordre (TODO 3). Si
l'error no és ~0, la corba no passa pels punts (índexs del TODO 4). A la
pantalla, el circuit ha de ser una línia tancada i suau, i amb el TODO 5 la nau
l'ha de recórrer a velocitat constant: abans, s'arrossegava a la xicana i corria
a la recta.

### Etapa 3 — Orientar la nau (TODO 6 a 9)

| TODO | On | Què |
|---|---|---|
| 6 | `ObjecteGrafic.setOrientacio()` | Matriu de model a partir d'una base |
| 7 | `Trajectoria.baseFrenet()` | El triedre de Frenet, **sense proteccions** |
| 8 | `Trajectoria.baseJoc()` | Amunt de referència, sense segona derivada |
| 9 | `Trajectoria.calculaInclinacio()` | Peralt a partir de la velocitat de gir |

És l'etapa important del laboratori. La pregunta és: **cap on és "amunt" per a
una nau que recorre una corba?** La resposta de llibre és el triedre de
Frenet-Serret. El TODO 7 el fa servir tal qual perquè vegis on i per què falla.
El TODO 8 i el TODO 9 fan el que fan els jocs de debò.

**Com ho comproves:**

- **TODO 7, mode Frenet** (toca el HUD): la nau es degenera a la recta, es posa
  de costat als turons i fa voltes a la xicana. El Logcat avisa:
  `Base FRENET incorrecta a 1.5 de 29.2: algun vector no es unitari (degenerada)`.
  **Ha de fallar.** Si no falla, has protegit alguna cosa que no tocava.
- **TODO 8, mode joc**: la nau va sempre dreta, i el Logcat no diu res en tota
  la volta.
- **TODO 9**: la nau s'inclina cap a dins als revolts, més com més ràpid va.

**Un experiment que has de fer.** Quan acabis el TODO 9, el TODO 10 encara no
està fet i l'esmorteiment no suavitza res. Mira la nau amb la càmera orbital
ben a prop: dóna una petita sacsejada **cada cop que la línia canvia de color**,
és a dir, a cada punt de control. Fes el TODO 10 i torna-ho a mirar. Ho has de
saber explicar (pregunta 3).

### Etapa 4 — Càmera de seguiment (TODO 10)

| TODO | On | Què |
|---|---|---|
| 10 | `CameraSeguiment.factorEsmorteiment()` | Esmorteiment independent dels fps |

Un sol mètode, però el fan servir tres coses: la càmera, l'acceleració del turbo
i el peralt del TODO 9.

**Com ho comproves:** amb un toc llarg, la càmera surt d'on era l'orbital i vola
fins a darrere de la nau, frenant en arribar. Als revolts va una mica
endarrerida, i amb el turbo el camp de visió s'obre.

### Etapa 5 — Postprocessat amb FBO (TODO 11 a 14)

| TODO | On | Què |
|---|---|---|
| 11 | `TexturaRender` | Textura buida, sense mipmaps, `CLAMP_TO_EDGE` |
| 12 | `BufferFotograma` | FBO amb color i profunditat, i comprovació |
| 13a | `Renderitzador.onSurfaceChanged()` | Crear-lo (i recrear-lo) a la mida de la pantalla |
| 13b | `Renderitzador.onDrawFrame()` | Les tres passades |
| 14 | `postprocessat.fra` | Aberració cromàtica i vinyeta |

Fins ara tot es dibuixava directament a la pantalla. Ara el món es dibuixa a una
**textura**, i després un quad que cobreix la pantalla la hi pinta passant per un
shader que la deforma. Totes les tècniques de postprocessat (bloom, desenfocament
de moviment, correcció de color) parteixen d'aquí.

**Com ho comproves, en dos passos:**

1. **Amb els TODO 11 a 13 fets i el 14 encara provisional, la imatge ha de ser
   idèntica a la d'abans.** No té gràcia, però és la prova que el FBO funciona.
   El Logcat diu `FBO complet: 1080x2400, color RGBA8 + profunditat 16 bits`.
   Gira el dispositiu i torna-ho a mirar: n'hi ha d'haver un de nou amb la mida
   girada. Envia l'aplicació a segon pla i torna: no ha de petar.
2. **Amb el TODO 14**, en turbo les vores s'enfosqueixen en un cercle (també en
   vertical!) i els contorns tenen franges vermelles i blaves. El HUD queda net.

## Diagnòstic

Per ordre de probabilitat:

1. **Pantalla negra a l'etapa 5.** Gairebé sempre és el filtre de minificació
   del TODO 11: el valor per defecte d'OpenGL fa servir mipmaps, la textura no
   en té i el sampler la considera incompleta. Després, un FBO incomplet (mira
   el Logcat) i, en tercer lloc, el FBO encara enllaçat quan es dibuixa el quad.
2. **Objectes que es veuen a través d'altres** només a l'etapa 5: el FBO no té
   profunditat. La de `setEGLConfigChooser()` és només de la pantalla.
3. **La nau inclinada cap a fora dels revolts:** el signe de la velocitat de gir
   (TODO 9), o l'ordre d'un producte vectorial al TODO 8.
4. **La nau aixafada o deformada:** la base no és ortonormal. `comprovaBase()` et
   dirà al Logcat si és un vector no unitari o dos que no són perpendiculars.
5. **Un NaN.** Normalitzar un vector nul dona NaN, i una matriu amb un NaN fa
   desaparèixer l'objecte sense cap error. En mode Frenet és el que *ha* de
   passar a la recta; en mode joc, no.

## Si et quedes encallat

Llegeix només el punt que necessitis.

**TODO 3.** `veins.get(actual)` té dos elements. Un és `anterior`. L'altre és el
següent.

**TODO 4.** `((tram - 1) % n + n) % n` és sempre positiu. La derivada de
`a + b s + c s² + d s³` és `b + 2c s + 3d s²`.

**TODO 7.** La component de `v` al llarg d'un vector unitari `t` és `(v·t) t`.

**TODO 8.** La dreta ha de ser perpendicular a l'endavant **i** a l'amunt del
món alhora: quina operació dona un vector perpendicular a dos d'altres? No serà
unitari, perquè l'endavant i l'amunt del món no són perpendiculars a les
pujades. Un cop tens dreta i endavant unitaris i perpendiculars, l'amunt surt
d'un altre producte vectorial, i aquest ja és unitari.

**TODO 9.** Si `a` i `b` són unitaris, `|a × b| = sin(angle entre ells)`, i per
angles petits `sin(x) ≈ x`. El signe te'l dona la direcció d'`a × b`: projecta-la
sobre l'amunt. Divideix per `dt` i tens radians per segon. I com que `v = ω r`,
tens `v² / r = v · ω`.

**TODO 14.** Multiplicar el vector des del centre per `uResolucio / min(uResolucio.x, uResolucio.y)` el
converteix en unitats del costat curt.

## Preguntes per al lliurament

Responeu-les al README del vostre projecte, curt i amb les vostres paraules.

1. Què li passa a la base de Frenet a la **recta**, a la **xicana** i al **turó**?
   Per a cadascun, digues quin vector falla i per què.
2. La base del TODO 8 també falla en un cas. Quin? Al nostre circuit no hi passa;
   en un circuit amb un *looping*, què faríeu? (Busqueu *parallel transport
   frame*.)
3. Explica la sacsejada de l'experiment de l'etapa 3. Per què passa als punts de
   control? Per què, si el mode joc no fa servir la segona derivada, també la
   pateix? Què canvia el TODO 10? Prova `RIGIDESA_INCLINACIO = 50` a
   `Trajectoria`.
4. Per què el HUD es dibuixa **després** del postprocessat i no dins del FBO?
5. Per què el FBO es crea a `onSurfaceChanged()` i no a `onSurfaceCreated()`? I
   per què, en recuperar el context, el FBO antic **no** s'allibera?

## Extensions opcionals

1. **Transport paral·lel.** Substituïu l'amunt del món del TODO 8 per l'amunt del
   fotograma anterior i feu un circuit amb un *looping* a Blender.
2. **Catmull-Rom centrípeta** (α = 0.5). La uniforme fa llaços quan dos punts
   seguits estan molt més a prop que els seus veïns. La centrípeta no.
3. **Més càmeres:** de cabina (enganxada a la base de la nau, sense
   esmorteiment) i zenital (ortogràfica, des de dalt). Són dues de les tres
   càmeres de la pràctica.
4. **Bloom.** Una segona passada que extreu els píxels brillants a un FBO més
   petit, els desenfoca i els suma a la imatge final.
