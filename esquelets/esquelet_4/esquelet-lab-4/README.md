# Laboratori 4: òrbita, cubemap, skybox i normal mapping

Es parteix de les tres pràctiques anteriors **ja acabades**. Com al laboratori
3, el projecte ve amb tot el que havies implementat abans ja fet i només hi ha
buit el que toca ara.

Són **14 `TODO`** en 4 etapes. Android Studio te'ls llista a
**View → Tool Windows → TODO**.

## Una cosa que has de saber abans de començar

Els quatre shaders nous (`material.ver`, `material.fra`, `skybox.ver`,
`skybox.fra`) **no estan buits del tot**: tenen un cos provisional que compila i
que has de substituir.

El motiu no és comoditat: `GestorShaders.carregaTots()` compila **tot** el
catàleg `TipusShader` en arrencar. Si un sol shader del catàleg no compila,
l'aplicació peta abans de dibuixar res i no podries ni començar l'etapa 1. Amb
els cossos provisionals, l'aplicació arrenca des del primer minut i cada etapa
afegeix el que li toca.

Hi ha un efecte secundari útil: el cub comença pintat amb la seva textura i prou,
i a mesura que avances li apareixen el relleu, la il·luminació i el reflex. El
progrés es veu.

## Què s'hi afegeix

```
objectes/
├── CameraPerspectiva.java    TODO 1, 2    (ara en coordenades esfèriques)
├── Skybox.java               TODO 8
├── CarregadorObj.java        TODO 10, 11  (tangents, 11 floats per vèrtex)
├── ObjecteObj.java           TODO 12
├── Camera.java               donat (hi afegeix la vista sense translació)
└── ObjecteTexturat.java      donat (ara té un Material, no una Textura)

textures/
├── Textura.java              donat (ara abstracta sobre l'objectiu GL)
├── Textura2D.java            donat (el que abans era Textura)
├── TexturaCubemap.java       TODO 5
└── Material.java             TODO 6

render/
├── VistaGL.java              TODO 3, 4
└── Renderitzador.java        TODO 9

assets/shaders/
├── skybox.ver / .fra         TODO 7
└── material.ver / .fra       TODO 13, 14

assets/textures/cel/          donat: les sis cares del cel
assets/textures/cel-prova/    donat: cares etiquetades per diagnosticar
assets/textures/normal_bonys.png   donat: mapa de normals
```

### Dos canvis estructurals que ja venen fets

**`Textura` s'ha partit en dues.** Ara és una classe abstracta amb un mètode
`getObjectiu()` que diu `GL_TEXTURE_2D` o `GL_TEXTURE_CUBE_MAP`, i el que abans
era `Textura` s'anomena `Textura2D`. Gràcies a això `activa()` i `allibera()`
valen per als dos tipus sense cap condicional.

**Apareix `Material`.** Amb color, normals i entorn, un objecte passa d'una
textura a tres, i `ObjecteTexturat` estava construït al voltant d'una de sola.
`Material` fa amb les textures el que `Illuminacio` fa amb les llums: les
posseeix i les envia als uniforms.

## Etapes

### Etapa 1 — Òrbita i gestos (TODO 1 a 4)

| TODO | On | Què |
|---|---|---|
| 1 | `CameraPerspectiva.actualitzaVista()` | Esfèriques a cartesianes, i la vista sense translació |
| 2 | `CameraPerspectiva.orbita()` i `apropa()` | Angles i límits |
| 3 | `VistaGL.onScroll()` | Arrossegament a òrbita |
| 4 | `VistaGL.onGenericMotionEvent()` | Roda del ratolí |

Es fa primer perquè és el que fa visibles les altres tres etapes: un reflex
especular i un cubemap depenen tots dos del punt de vista, i amb la càmera
quieta un reflex sembla una taca pintada a sobre.

**Com ho comproves:** arrossegant gires al voltant dels models; amb la roda del
ratolí t'hi acostes. A l'emulador funciona tot amb el ratolí.

La càmera ha passat de guardar la posició en cartesianes a guardar
*objectiu + (distància, azimut, elevació)*. No és més complicat, és més simple:
orbitar és sumar a un angle i acostar-se és tocar un escalar. Fixa-t'hi quan
facis el TODO 2.

### Etapa 2 — Cubemap i material (TODO 5 i 6)

| TODO | On | Què |
|---|---|---|
| 5 | `TexturaCubemap` | Carregar sis cares i configurar l'embolcall |
| 6 | `Material` | Assignar unitats i enllaçar mapes |

**Com ho comproves:** pel Logcat. Ha de dir `Cubemap carregat` amb sis cares de
**1024x1024** i els **24 MB** que ocupa a la GPU. A la pantalla encara no canvia
res: el cel no es dibuixa fins a l'etapa 3.

Si et peta en carregar, el missatge et dirà si és per una cara que no és
quadrada o perquè no totes fan la mateixa mida. Les dues coses són requisits
d'OpenGL i sense comprovar-les la càrrega falla sense explicació.

### Etapa 3 — Skybox (TODO 7 a 9)

| TODO | On | Què |
|---|---|---|
| 7 | `skybox.ver` i `skybox.fra` | El truc de la profunditat i el mostreig |
| 8 | `Skybox` | Atributs i la matriu pròpia |
| 9 | `Renderitzador.onDrawFrame()` | La passada del cel i el seu estat de GL |

**Aquesta etapa no es veu fins que els tres estan fets**, perquè és una sola
característica repartida en tres fitxers. Si en acabar no apareix el cel, mira'ls
en aquest ordre:

1. **El `glDepthFunc(GL_LEQUAL)` del TODO 9.** És el sospitós número u. El cel
   arriba amb profunditat exactament 1.0 i el buffer buit també val 1.0: amb la
   funció per defecte (`GL_LESS`) la comparació `1.0 < 1.0` és falsa i no es
   dibuixa mai.
2. **El truc `z = w` del TODO 7.** Pinta provisionalment la direcció com a color
   (`normalize(vDireccio) * 0.5 + 0.5`): si surt un degradat suau, la geometria
   i la matriu van bé i el problema és el cubemap.
3. **La matriu del TODO 8.** Si el cel es veu però en moure't t'hi acostes com si
   fos una capsa, estàs enviant la vista sencera en lloc de la versió sense
   translació.

Si el cel surt girat o amb les cares barrejades, canvia `CARPETA_CEL` per
`CARPETA_CEL_PROVA` i `NOMS_CARDINALS` per `NOMS_PER_EIXOS` al renderitzador: les
cares de prova porten el nom i una marca "AMUNT" escrits a sobre i et diran
exactament quina és on.

### Etapa 4 — Normal mapping i reflexió (TODO 10 a 14)

| TODO | On | Què |
|---|---|---|
| 10 | `CarregadorObj.calculaTangents()` | Tangent per triangle, acumulada |
| 11 | `CarregadorObj.normalitzaTangents()` | Gram-Schmidt i cas degenerat |
| 12 | `ObjecteObj.configuraAtributs()` | 11 floats, quatre atributs |
| 13 | `material.ver` | Quina matriu per a la normal i quina per a la tangent |
| 14 | `material.fra` | Base TBN, mapa de normals i reflexió |

Un mapa de normals guarda les normals en espai **tangent**: un sistema local a
la superfície on Z és la normal geomètrica i X i Y segueixen les direccions en
què creixen U i V de la textura. És el que permet que el mateix mapa valgui per a
qualsevol orientació de la malla.

Aquesta base no es pot deduir de la geometria sola: depèn de com està estirada la
textura per sobre. Un fitxer OBJ no la guarda, i per això el TODO 10 l'ha de
calcular.

**Com ho comproves:** el cub passa de pla a tenir relleu, amb els bonys que
agafen llum per un costat i ombra per l'altre, i amb el cel reflectit deformat
pel relleu. Gira-hi al voltant: el reflex i la brillantor s'han de moure.

El TODO 13 és curt però és el que importa conceptualment: la normal i la tangent
es transformen amb matrius **diferents**, i la raó és que una perpendicular i una
tangent es deformen de manera oposada.

## Diagnòstic

Per ordre de probabilitat:

1. **Un nom d'uniform no coincideix** entre el shader i el `getUniformLocation()`
   del Java. Dóna `-1` i la crida s'ignora en silenci.
2. **El `glDepthFunc`** de la passada del cel, o no haver restaurat l'estat al
   final. Els errors d'estat global de GL es manifesten en un lloc que no té res
   a veure amb la línia que els ha causat.
3. **Els signes.** N'hi ha tres de delicats en aquesta pràctica: les distàncies
   de `onScroll()`, el vector incident de `reflect()` i el canal verd del mapa
   de normals.
4. **Les tangents degenerades** sense tractar: donen NaN, i un NaN al càlcul de
   llum deixa el fragment negre o invisible, a trossos, cosa que sembla un error
   de geometria.

El SpiderBot, per cert, es queda amb el shader de la pràctica anterior. Les seves
coordenades de textura són totes el mateix punt, de manera que cal generar-les
per projecció i les tangents que se'n derivarien no serien de fiar. Ho veuràs al
Logcat: el carregador t'avisarà de quants triangles no tenen àrea a l'espai de
textura.

## Extensions opcionals

1. **Compressió de rang.** Amb la reflexió sumada al càlcul de llum és molt
   fàcil passar d'1.0 i que les zones brillants es quedin blanques i planes.
   Prova `color / (color + 1.0)` abans d'escriure el resultat.
2. **Reflexió amb nitidesa variable.** `textureLod()` et deixa triar el nivell de
   mipmap del cubemap. Lligant-lo a la brillantor del material, un material mat
   reflecteix borrós i un polit reflecteix nítid, que és com funciona de debò.
3. **Desplaçament lateral de la càmera (pan).** Amb un arrossegament de dos dits,
   movent l'objectiu en lloc dels angles.
4. **Llegir el `.mtl`** per treure'n els noms dels mapes i construir el
   `Material` des del fitxer en lloc de a mà.
5. **Refracció** en lloc de reflexió, amb `refract()` i un índex de refracció,
   per fer materials de vidre.
