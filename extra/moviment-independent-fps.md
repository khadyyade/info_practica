# Moviments cap a un objectiu independents dels fps

Al laboratori 5 hi ha moltes coses que no salten de cop al seu valor, sinó que s'hi acosten a poc a poc: la inclinació de la nau, la càmera de seguiment o la velocitat quan actives el turbo. Aquí veurem tres maneres de fer-ho (lineal, exponencial i quadràtica) i per què totes tres donen el mateix resultat a 30 que a 120 fotogrames per segon.

## La idea comuna

Penses en **graus per segon**, no en graus per fotograma, i a cada fotograma ho multipliques per `dt`.

Així, al cap d'un cert temps, el resultat és el mateix a 30 que a 120 fps, encara que l'objectiu canviï a cada fotograma.

## Què és `dt`

`dt` són els **segons reals que han passat des del fotograma anterior**. És l'equivalent del `Time.deltaTime` de Unity. Al laboratori es calcula a `Renderitzador.avancaTemps()`:

```java
long ara = System.nanoTime();
float dt = instantAnterior == 0 ? 0.0f : (ara - instantAnterior) / 1e9f;
instantAnterior = ara;
return Math.min(dt, DT_MAXIM);
```

- A 60 fps val uns 0,0167 s i a 30 fps uns 0,033 s. No és exactament constant, perquè cada fotograma triga una mica diferent.
- Al primer fotograma val 0, perquè no hi ha fotograma anterior.
- Es limita a 0,1 s. Així, si l'aplicació es pausa o hi ha un tall, la nau no fa un salt enorme.
- Es calcula un sol cop per fotograma i es passa a tothom: trajectòria, inclinació, càmera i velocitat.

## L'exemple

Per comparar els tres moviments farem servir el mateix cas: la nau està inclinada **35°** i ha de passar a **15°**, és a dir, falten 20°. Els tres moviments comencen a la mateixa velocitat, **50 °/s**.

A tots tres, primer calculem el que falta:

```java
float falta = objectiu - actual;
```

## 1. Lineal: velocitat constant

```java
float pas = VELOCITAT * dt;                        // VELOCITAT = 50 °/s
actual += Math.max(-pas, Math.min(pas, falta));    // sense passar-se
```

- Arriba en un temps finit: 20° / 50 °/s = **0,4 s**.
    - A 60 fps són 24 fotogrames de 0,83°.
    - A 30 fps són 12 fotogrames de 1,67°.
- El `min`/`max` evita passar-se de l'objectiu en l'últim pas.
- **Inconvenient:** en arribar s'atura en sec, i es veu mecànic.

## 2. Exponencial: velocitat proporcional al que falta

    velocitat = K · falta

```java
actual += falta * (1.0f - (float) Math.exp(-K * dt));   // K = 2,5 1/s
```

- **K** s'expressa en 1/s. El valor 2,5 surt de demanar 50 °/s inicials: K = 50 / 20 = 2,5.
- Va de pressa quan és lluny i frena sol en acostar-se. No hi arriba mai del tot.
- El que **no depèn de la distància** és el temps per fer **un mateix percentatge** del camí: sempre fa el 63 % en 1/K = 0,4 s, tant si falten 5° com 40°.
- En canvi, el temps per quedar **a prop** de l'objectiu (per exemple, a menys de 0,5°) sí que depèn una mica de la distància, perquè com més lluny comença, més camí li queda per fer. Però creix molt a poc a poc (amb el logaritme): de 20° triga 1,48 s i de 40°, 1,75 s.
- És el que fa el codi del laboratori: inclinació, càmera i velocitat.
- `1 − e^(−K·dt)` és la solució **exacta**, i per tant és independent dels fps per a qualsevol `dt`.

## 3. Quadràtic: velocitat proporcional al quadrat del que falta

    velocitat = K2 · falta²

```java
float nova = falta / (1.0f + K2 * Math.abs(falta) * dt);   // K2 = 0,125 1/(°·s)
actual = objectiu - nova;
```

- **K2** diu quanta velocitat dona cada grau que falta, elevat al quadrat. El valor 0,125 surt de demanar 50 °/s inicials: K2 = 50 / 20² = 0,125 1/(°·s).
- A diferència de l'exponencial, el temps per fer la meitat del camí **sí que depèn de la distància**, i al revés del que es podria pensar: com més lluny, **menys** triga. Necessita `1 / (K2 · falta inicial)`:

| Falta inicial | Temps per fer la meitat |
|---|---|
| 40° | 0,2 s |
| 20° | 0,4 s |
| 5° | 1,6 s |

- Els salts grans els corregeix molt de pressa i els petits molt a poc a poc, i per això la cua final és llarga.
- **Compte amb les unitats.** Com que la falta va al quadrat, el valor de K2 depèn de si treballes en graus o en radians. Al laboratori, `inclinacio` va en radians, i el mateix comportament demana K2 = 0,125 · (180/π) ≈ 7,16 1/(rad·s). Amb K no passa: com que va en 1/s, serveix igual en graus i en radians.
- **Atenció:** que el temps depengui de *quant falta al principi* és la forma del moviment, igual que la lineal triga més si ha de fer més camí. **No** vol dir que depengui dels fps.

### Comprovació: és independent dels fps?

La fórmula `falta / (1 + K2·|falta|·t)` diu on ets al cap de `t` segons. Encadenar dos trossos de temps dona el mateix que un de sol de la suma. A 0,4 s, partint de 20°:

| | Pas 1 | Pas 2 | Resultat |
|---|---|---|---|
| Un fotograma de 0,4 s | 20 / (1 + 0,125·20·0,4) = 10 | | **10°** |
| Dos fotogrames de 0,2 s | 20 / 1,5 = 13,33 | 13,33 / 1,333 = 10 | **10°** |

En canvi, la versió aproximada `actual += K2 * falta * Math.abs(falta) * dt` ("velocitat × dt") **sí que en depèn**:

| | Pas 1 | Pas 2 | Resultat |
|---|---|---|---|
| Un fotograma de 0,4 s | 20 − 0,125·400·0,4 = 0 | | **0°** |
| Dos fotogrames de 0,2 s | 20 − 10 = 10 | 10 − 0,125·100·0,2 = 7,5 | **7,5°** |

Amb `dt` molt petits s'acosta a 10°, però amb `dt` grans s'equivoca. El que feia dependre el moviment dels fps no era que fos quadràtic, sinó escriure'l de manera aproximada.

## Comparació

Graus que falten en cada moment, partint de 20°:

| Temps | Lineal | Exponencial | Quadràtic |
|---|---|---|---|
| 0 s | 20° | 20° | 20° |
| 0,4 s | **0°** (ja hi és) | 7,4° | 10° |
| 1 s | 0° | 1,6° | 5,7° |

Temps que triga cada un a quedar a menys de 0,5° de l'objectiu, segons quant falta al principi:

| Falta inicial | Lineal | Exponencial | Quadràtic |
|---|---|---|---|
| 5° | 0,09 s | 0,92 s | 14,4 s |
| 20° | 0,39 s | 1,48 s | 15,6 s |
| 40° | 0,79 s | 1,75 s | 15,8 s |

- **Lineal:** el temps és proporcional a la distància. El doble de distància, el doble de temps.
- **Exponencial:** amb el doble de distància triga només una mica més.
- **Quadràtic:** la distància gairebé no importa. Els salts grans els corregeix gairebé a l'instant, i el que s'emporta el temps és la cua final.

## Quina triar

Tots tres són independents dels fps i tots tres funcionen amb un objectiu que canvia a cada fotograma: n'hi ha prou de recalcular `falta`, i les constants (`VELOCITAT`, `K`, `K2`) es trien una sola vegada. Cada fórmula decideix **com** s'arriba a l'objectiu, i triar-ne una és una qüestió de com vols que es vegi el moviment. La quadràtica és tan vàlida com l'exponencial: si vols que els salts grans es corregeixin de cop i els petits a poc a poc, fes-la servir.

Als jocs, l'exponencial és la més habitual per tres motius:

1. **Es comporta igual a qualsevol escala.** Un salt de 40° i un de 4° es veuen iguals, només en canvia la mida. Les altres dues tenen un caràcter diferent segons la distància: la lineal triga molt en els salts grans, i la quadràtica fa una estrebada en els salts grans i s'arrossega en els petits.
2. **S'ajusta amb un sol número que s'entén.** 1/K és el temps de reacció en segons, i val igual en graus, radians o metres.
3. **La fórmula exacta és molt senzilla.** És `1 − e^(−K·dt)`, sense casos especials ni perill de passar-se.

## Tres regles perquè no depengui dels fps

1. **Sempre per segon, mai per fotograma.** `actual += falta * 0.1f` no porta `dt`, i a 120 fps va el doble de ràpid que a 60.
2. **"Velocitat × dt" és una aproximació** (integració d'Euler). Funciona bé si `dt` és petit, però amb un `dt` gran es pot passar de l'objectiu. Per això cal limitar-lo (al laboratori, a 0,1 s), o bé fer servir la solució exacta, com en els exemples 2 i 3.
3. **Amb un objectiu que es mou, recalcula `falta` a cada fotograma.** Els tres mètodes ho admeten. En canvi, les corbes de durada fixa (els "tweens" amb *ease-in/ease-out*) suposen un destí quiet i no serveixen per a això.
