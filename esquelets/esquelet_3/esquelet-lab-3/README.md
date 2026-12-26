# Laboratori 3: il·luminació, gestos i interfície

Es parteix de les dues pràctiques anteriors **ja acabades**. A diferència del
laboratori 2, aquí **no has de reaprofitar codi teu**: el projecte ve amb tot el
que havies implementat abans ja fet, i només hi ha buit el que toca en aquesta
pràctica. Si la teva versió d'alguna classe difereix de la que trobaràs aquí i
prefereixes la teva, canvia-la sense problema.

Són **10 `TODO`** en 3 etapes. Android Studio te'ls llista a
**View → Tool Windows → TODO**.

## Què s'hi afegeix

```
llums/                        PAQUET NOU
├── LlumDireccional.java      donat
├── LlumPuntual.java          donat
└── Illuminacio.java          TODO 4

objectes/
├── Camera.java               donat (ara és abstracta)
├── CameraPerspectiva.java    TODO 5
├── CameraOrtografica.java    TODO 7
├── ObjecteTexturat.java      donat (base nova, extreta d'ObjecteObj)
├── QuadUI.java               TODO 9
└── ObjecteGrafic.java        TODO 1

render/
├── VistaGL.java              TODO 6
└── Renderitzador.java        TODO 10

assets/shaders/
├── textura_llum.ver          TODO 2
├── textura_llum.fra          TODO 3
├── ui.ver                    TODO 8a
└── ui.fra                    TODO 8b

assets/textures/hud.png       donat (amb canal alfa)
```

`Camera` ha passat a ser una classe abstracta amb dues subclasses. El que abans
feia la teva `Camera` ara viu a `CameraPerspectiva`; la base només reté el que
comparteixen les dues, i hi afegeix `getPosicioMon()`, que la il·luminació
necessita per al reflex especular.

## Etapes

### Etapa 1 — Il·luminació (TODO 1 a 4)

| TODO | On | Què |
|---|---|---|
| 1 | `ObjecteGrafic.recalculaMatriuNormal()` | Transposada de la inversa del model |
| 2 | `textura_llum.ver` | Posició i normal en coordenades de món |
| 3 | `textura_llum.fra` | Blinn-Phong: ambient, difús i especular |
| 4 | `Illuminacio` | Enviar les llums als uniforms |

L'escena ja ve amb les llums configurades al constructor del renderitzador: una
direccional càlida que fa de sol, una puntual **blava a l'esquerra** i una
**taronja a la dreta**.

**Com ho comproves:** els models deixen d'estar il·luminats de manera plana i
agafen volum, amb el tint fred per un costat i càlid per l'altre. El rectangle i
el triangle *no* canvien: fan servir el shader de color per vèrtex, que no té
llums.

**Si surt tot negre**, escriu provisionalment la normal com a color al fragment
shader (`normal * 0.5 + 0.5`). Si el model apareix amb colors suaus i continus,
les normals hi arriben bé i el problema és al càlcul de llum; si surt negre o a
trossos, el problema és abans, al TODO 1 o al 2.

### Etapa 2 — Gestos (TODO 5 i 6)

| TODO | On | Què |
|---|---|---|
| 5 | `CameraPerspectiva.apropa()` | Moure la càmera sobre la línia de mirada |
| 6 | `VistaGL` | Encaminar els gestos i creuar de fil |

**Com ho comproves:** arrossegant amunt i avall la càmera s'acosta i s'allunya.
A l'emulador funciona amb el ratolí.

El `TODO 6b` és el més important de l'etapa i no va de gràfics, va de
concurrència: els gestos arriben al fil principal i la càmera la llegeix el fil
de render. Llegeix-ne el comentari abans d'escriure res.

Nota sobre el pessigament de dos dits: a l'emulador cal mantenir **Ctrl** premut
mentre arrossegues perquè apareguin els dos punters. Amb el ratolí sol només
generes un punter i aquest gest no s'arriba a formar mai; per això
l'arrossegament d'un dit és el gest principal.

### Etapa 3 — Interfície ortogràfica (TODO 7 a 10)

| TODO | On | Què |
|---|---|---|
| 7 | `CameraOrtografica` | Projecció en píxels amb origen a dalt a l'esquerra |
| 8 | `ui.ver` i `ui.fra` | Shaders de la interfície, amb tint |
| 9 | `QuadUI` | Atributs de 5 floats i uniform de tint |
| 10 | `Renderitzador.onDrawFrame()` | Les dues passades i el seu estat de GL |

**Com ho comproves:** apareix el HUD rodó a la cantonada **superior esquerra**,
amb el fons translúcid deixant veure l'escena. Gira el dispositiu: ha de
quedar-s'hi, amb la mateixa mida en píxels.

Si apareix a la cantonada inferior esquerra, has intercanviat el `bottom` i el
`top` del TODO 7. Si apareix opac o amb un requadre negre al voltant, la barreja
no s'ha activat al TODO 10.

## Diagnòstic

Per ordre de probabilitat quan no es veu el que esperaves:

1. **Un nom d'uniform no coincideix** entre el shader i el `getUniformLocation()`
   del Java. Dona `-1`, la crida s'ignora en silenci i el valor es queda a zero.
   Amb les llums això és especialment traïdor, perquè un camp a zero no apaga la
   llum sencera: la deixa negra, o a l'origen, o sense intensitat, segons quin
   hagis fallat.
2. **El signe de `distanciaY`** als gestos: es calcula com a anterior − actual,
   o sigui que amunt és positiu.
3. **L'ordre de les passades** a `onDrawFrame()`, o l'estat de GL mal posat.
4. **La matriu normal** mal construïda: el model es veu, però la llum hi incideix
   com si la forma fos una altra.

## Extensions opcionals

1. **Compressió de rang.** Les intensitats de l'escena estan triades perquè la
   suma de les tres llums no passi d'1. Puja-les i veuràs que les zones més
   il·luminades es queden blanques i planes: el color es retalla. Prova
   d'aplicar `color / (color + 1.0)` abans d'escriure el resultat.
2. **Orbitar al voltant del model.** L'arrossegament horitzontal està lliure:
   `distanciaX` ja t'arriba al mateix `onScroll()`. Afegeix un angle a
   `CameraPerspectiva` i recalcula'n la posició en coordenades esfèriques.
3. **Llum focal (spotlight).** És una puntual amb un con de direcció: afegeix-hi
   una direcció i un angle d'obertura, i atenua segons l'angle amb el con.
4. **Més elements de HUD.** `QuadUI` ja està pensat per repetir-se: afegeix-ne
   uns quants a `escenaUI` i ancora'ls a cantonades diferents amb
   `CameraOrtografica.getAmplada()` i `getAlcada()`.
5. **Fer que el HUD reaccioni al toc.** Tens les coordenades del gest en píxels
   i els elements col·locats en píxels: comprovar si un toc cau dins d'un
   `QuadUI` és una comparació de rectangles.
