# Laboratori 2: càmera, models OBJ i textures

Es parteix de la pràctica anterior **ja acabada i funcionant**. Si encara et
surt la pantalla negra, no comencis aquesta: aquí tot es construeix a sobre.

L'objectiu és passar d'un parell de formes planes dibuixades en coordenades de
pantalla a una escena 3D pròpiament dita: una càmera amb les seves matrius,
objectes amb posició, rotació i escala pròpies, i models carregats de fitxer i
pintats amb una textura.

Són **11 `TODO`** repartits en 4 etapes. Android Studio te'ls llista tots a
**View → Tool Windows → TODO**.

## Fitxers

**Els afegeixes nous:**

```
objectes/Camera.java              TODO 1
objectes/CarregadorObj.java       TODO 5, 6, 7
objectes/ObjecteObj.java          TODO 11
textures/Textura.java             TODO 9        (paquet nou)
assets/shaders/textura.ver        TODO 10
assets/shaders/textura.fra        TODO 10
assets/models/cub.obj             donat
assets/models/SpiderBot.obj       donat
assets/textures/escacs.png        donat
assets/textures/checkerMiV.png    donat
```

**Els substitueixes pels d'aquí:**

```
objectes/ObjecteGrafic.java       TODO 2, 3, 8 + parts marcades "LAB 1"
assets/shaders/vertex_color.ver   TODO 4
objectes/Escena.java              donat (només canvia la signatura de draw)
render/Renderitzador.java         donat (munta l'escena i la càmera)
render/VistaGL.java               donat (demana buffer de profunditat)
shaders/TipusShader.java          donat (una entrada nova al catàleg)
```

**No els toques:** `ActivitatPrincipal`, `ProgramaShader`, `GestorShaders`,
`Rectangle`, `Triangle` i `vertex_color.fra`. Que `Rectangle` i `Triangle` no
calgui canviar-los tot i que ara passen per una càmera és un bon senyal del
disseny: només depenen de la classe base.

### Sobre ObjecteGrafic

És l'únic fitxer on hi ha feina teva barrejada amb feina nova. El que trobaràs
és la classe ampliada amb els camps i les signatures noves, i uns blocs marcats
així:

```java
// === LAB 1 ===
// Aquí va el teu inicialitza() de la pràctica anterior, sense cap canvi.
```

Hi has d'enganxar la teva solució. Les utilitats que feies servir segueixen
existint amb el mateix nom (`creaBufferVertexs()`, `creaBufferIndexs()`,
`getBytesVertexs()`, `getBytesIndexs()`), de manera que el teu codi hi encaixa
gairebé literalment. Les dues úniques diferències:

- `creaBufferIndexs()` retorna un `Buffer` genèric en lloc d'un `ShortBuffer`.
  A `glBufferData()` li és indiferent.
- A `draw()`, el tipus d'índex ja no és sempre `GL_UNSIGNED_SHORT`: ara el
  tens al camp `tipusIndexGL`.

## Etapes

Igual que a la pràctica anterior, l'ordre no és arbitrari: cada etapa afegeix
una sola incògnita i té una manera de comprovar-se abans de passar a la següent.

### Etapa 1 — Càmera i transformacions (TODO 1 a 4)

Es fa primer perquè **funciona amb la geometria que ja tens**: no necessites cap
model ni cap textura per veure si va bé.

| TODO | On | Què |
|---|---|---|
| 1 | `Camera` | Matrius de vista i de projecció, i el seu producte |
| 2 | `ObjecteGrafic.recalculaMatriuModel()` | Compondre translació, rotació i escala |
| 3 | `ObjecteGrafic.draw()` | Enviar les dues matrius als uniforms |
| 4 | `vertex_color.ver` | Declarar els uniforms i multiplicar |

**Com ho comproves:** el rectangle **deixa d'estar estirat**. Fins ara el cub NDC
és quadrat i la pantalla no, de manera que un quadrat sortia deformat; ara la
matriu de projecció ho compensa. Gira el dispositiu: la proporció s'ha de
mantenir, perquè `onSurfaceChanged()` recalcula la projecció.

Si no veus res de res, el sospitós número u és el nom dels uniforms al shader:
una lletra de diferència i les matrius es queden a zero, sense cap error.

### Etapa 2 — Carregador d'OBJ (TODO 5 a 8)

| TODO | On | Què |
|---|---|---|
| 5 | `CarregadorObj.resolIndex()` | Índexs en base 1 i índexs negatius |
| 6 | `CarregadorObj.indexDeVertex()` | Convertir `v/vt/vn` en un índex únic |
| 7 | `CarregadorObj.processaCara()` | Triangulació en ventall |
| 8 | `ObjecteGrafic.triaTipusIndex()` | Índexs de 16 o de 32 bits |

**Com ho comproves sense dibuixar res.** Això és el més útil d'aquesta etapa: el
carregador escriu al Logcat quants vèrtexs i triangles ha produït, i les xifres
correctes són aquestes.

| Model | Al fitxer | Ha de produir |
|---|---|---|
| `cub.obj` | 8 posicions, 4 coord. textura, 6 normals | **24 vèrtexs únics, 12 triangles** |
| `SpiderBot.obj` | 9060 posicions, 9060 coord. textura, 7048 normals | **35467 vèrtexs únics, 17512 triangles** |

Val la pena entendre d'on surten els números del cub, perquè et diuen si has
fet bé les dues coses:

- **12 triangles** i no 6: el fitxer descriu les cares com a quadrilàters, i la
  teva triangulació les ha de partir en dos cada una. Si et surten 6, el TODO 7
  no triangula.
- **24 vèrtexs únics** i no 8 ni 36: hi ha 8 cantonades, però cada una pertany a
  3 cares amb normals diferents, i una posició amb normals diferents són vèrtexs
  diferents per a OpenGL. Si et surten 36, la memòria cau del TODO 6 no
  reutilitza res. Si et surten 8, estàs ignorant la normal i la coordenada de
  textura.

Amb el SpiderBot, els 52536 grups del fitxer s'han de reduir a 35467 vèrtexs:
un 32% menys gràcies a la reutilització.

### Etapa 3 — Textura (TODO 9)

**Com ho comproves:** el Logcat ha de dir `Textura carregada: ... (256x256)` per
a `escacs.png` i `1024x1024` per a `checkerMiV.png`. Encara no es veurà res a la
pantalla: falta l'etapa 4 per lligar-ho.

### Etapa 4 — Objecte texturat (TODO 10 i 11)

| TODO | On | Què |
|---|---|---|
| 10 | `textura.ver` i `textura.fra` | Els dos shaders de textura |
| 11 | `ObjecteObj` | Atributs de 8 floats, sampler i enllaç per fotograma |

**Com ho comproves:** apareixen el cub i el SpiderBot amb el tauler d'escacs. Si
arribes aquí amb les tres etapes anteriors verificades i no es veu bé, el
problema és en una d'aquestes dues coses i no en cap altra.

La textura `escacs.png` porta marques de color a les cantonades a propòsit:
**vermell a dalt a l'esquerra, verd a dalt a la dreta, blau a baix a
l'esquerra**. Si al cub les veus en aquestes mateixes posicions, les coordenades
de textura viatgen bé de punta a punta. Si surten capgirades verticalment, mira
la constant `INVERTEIX_V` del carregador i llegeix-ne el comentari.

## Diagnòstic quan no es veu la textura

Per ordre de probabilitat:

1. **El nom d'un uniform no coincideix** entre el shader i el
   `getUniformLocation()` del Java. Dona `-1`, la crida s'ignora en silenci i no
   hi ha cap error enlloc. És, de lluny, la causa més habitual.
2. **Filtre de minificació amb mipmap sense haver generat els mipmaps.** La
   textura surt negra, sense error.
3. **Al sampler se li ha passat l'identificador de la textura** en lloc del
   número d'unitat. Són dos enters i tots dos semblen plausibles.
4. **L'ordre de les matrius està invertit** a `gl_Position`. Es dibuixa, però
   on no toca.
5. **Stride o offsets equivocats** a `configuraAtributs()`. Aquí el model se
   sol veure, però amb la textura mal repartida.

Les eines segueixen sent les mateixes que a la pràctica anterior: `glGetError()`
per bisecar i el Logcat filtrat amb `package:mine level:error`.

## Extensions opcionals

1. **Il·luminació difusa.** Tens les normals al VBO i configurades a l'atribut 2,
   i la matriu de model al shader. El que et falta és la matriu normal: la
   transposada de la inversa de `uModel`, necessària perquè les normals
   sobrevisquin als escalats no uniformes.
2. **Animar la càmera o els objectes.** Amb `setRotacio()` cridat des de
   `onDrawFrame()` i un comptador de temps ja tens rotació contínua. Pensa on
   has de posar el `setRenderMode()`.
3. **Descartar cares del darrere** amb `glEnable(GL_CULL_FACE)`. Amb el cub
   funciona perquè té l'orientació consistent; prova-ho amb el SpiderBot i mira
   si apareixen forats.
4. **Llegir el fitxer `.mtl`** per treure'n el nom de la textura en lloc de
   passar-la a mà, i suportar més d'un material per model.
5. **Projecció ortogràfica** com a alternativa a la perspectiva, amb
   `Matrix.orthoM()`. Compara-les amb el mateix model: és la diferència entre
   una vista tècnica i una vista fotogràfica.
