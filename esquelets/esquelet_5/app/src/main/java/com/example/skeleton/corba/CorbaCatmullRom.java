package com.example.skeleton.corba;

import android.util.Log;

/**
 * Corba de Catmull-Rom TANCADA que passa per una llista de punts de control.
 *
 * PARAMETRE. La corba es recorre amb un parametre u que va de 0 a N (el nombre
 * de punts). La part entera diu en quin tram som i la fraccionaria, on dins del
 * tram: u = 3.25 es un quart del cami entre el punt 3 i el punt 4. Amb u
 * enter, la corba passa EXACTAMENT pel punt de control: aquesta es la gracia
 * de Catmull-Rom davant d'una Bezier o una B-spline, que nomes s'hi acosten.
 *
 * CADA TRAM depen de QUATRE punts: els dos que uneix (P1 i P2) i els seus veins
 * (P0 i P3), que en decideixen la tangent. Com que la corba es tancada, els
 * veins es busquen donant la volta: el vei anterior del punt 0 es l'ultim.
 *
 * CONTINUITAT. La posicio i la primera derivada son continues d'un tram al
 * seguent; la SEGONA DERIVADA NO. Dins de cada tram varia linealment, i a cada
 * punt de control fa un salt. Qualsevol cosa que depengui de la curvatura (el
 * triedre de Frenet, la inclinacio als revolts) hereta aquests salts.
 *
 * LONGITUD. El parametre no es distancia: un tram entre dos punts llunyans
 * ocupa el mateix interval de u (1.0) que un entre dos punts propers. Per
 * avancar a velocitat constant cal una taula que tradueixi distancia a
 * parametre.
 */
public class CorbaCatmullRom {

    private static final String TAG = "CorbaCatmullRom";

    /** Mostres per tram de la taula de longitud d'arc. */
    private static final int MOSTRES_PER_TRAM = 32;

    private final float[][] punts;
    private final int n;

    // distancies[k] = longitud de la corba des de u = 0 fins a u = k / MOSTRES_PER_TRAM
    private final float[] distancies;
    private final float longitud;

    // Vectors de treball
    private final float[] auxA = new float[3];
    private final float[] auxB = new float[3];

    public CorbaCatmullRom(float[][] punts) {
        if (punts.length < 4) {
            throw new IllegalArgumentException("Catmull-Rom necessita almenys 4 punts");
        }

        this.punts = punts;
        this.n = punts.length;

        this.distancies = new float[n * MOSTRES_PER_TRAM + 1];
        this.longitud = construeixTaula();

        registraComprovacions();
    }

    public int getNombrePunts() {
        return n;
    }

    /** Longitud total d'una volta, en unitats d'escena. */
    public float getLongitud() {
        return longitud;
    }

    public float[] getPunt(int i) {
        return punts[i];
    }

    /** Punt de la corba al parametre u. */
    public void posicio(float u, float[] sortida) {
        avalua(u, 0, sortida);
    }

    /** Primera derivada dp/du: la direccio d'avanc, i quant d'espai per unitat de u. */
    public void derivada(float u, float[] sortida) {
        avalua(u, 1, sortida);
    }

    /** Segona derivada d2p/du2. Discontinua als punts de control. */
    public void segonaDerivada(float u, float[] sortida) {
        avalua(u, 2, sortida);
    }

    /**
     * Avalua la posicio o una de les seves derivades.
     *
     * Forma polinomica de Catmull-Rom uniforme (tensio 0.5), amb s de 0 a 1
     * dins del tram:
     *
     *   p(s) = 0.5 * ( 2 P1
     *                + (-P0 + P2) s
     *                + (2 P0 - 5 P1 + 4 P2 - P3) s^2
     *                + (-P0 + 3 P1 - 3 P2 + P3) s^3 )
     *
     * Les derivades surten de derivar el polinomi respecte de s. Com que dins
     * d'un tram u i s nomes es diferencien en un enter, du = ds i no cal cap
     * factor de cadena.
     *
     * @param ordre 0 = posicio, 1 = primera derivada, 2 = segona derivada.
     */
    private void avalua(float u, int ordre, float[] sortida) {
        u = enRang(u, n);

        int tram = (int) Math.floor(u);
        if (tram >= n) {
            tram = n - 1; // u just a n per arrodoniment
        }
        float s = u - tram;

        // TODO (4/14): avaluar Catmull-Rom i les seves derivades.
        //
        //   a) Tria els QUATRE punts del tram: P1 i P2 son els extrems
        //      (punts[tram] i el seguent), P0 i P3 els veins de fora. La
        //      corba es TANCADA: el vei anterior del punt 0 es l'ultim, i el
        //      seguent de l'ultim es el 0. Compte amb l'operador % de Java
        //      amb nombres negatius: (-1) % 20 val -1, no 19.
        //
        //   b) Per a cada component (x, y, z) calcula els quatre coeficients
        //      del polinomi del comentari de dalt, de manera que
        //
        //          p(s) = 0.5 * (a + b s + c s^2 + d s^3)
        //
        //   c) Segons 'ordre', escriu a sortida[i]:
        //        0 -> p(s)
        //        1 -> p'(s)   deriva el polinomi tu mateix
        //        2 -> p''(s)  i torna'l a derivar
        //
        //      No oblidis el 0.5 que multiplica tot el polinomi.
        //
        //   COM HO COMPROVES: el Logcat de CorbaCatmullRom ha de dir
        //
        //      error als punts de control 0.0e+00   (o de l'ordre de 1e-7)
        //      |p'| minim 1.20
        //      longitud 29.20
        //
        //   Si l'error no es ~0, la corba no passa pels punts: revisa els
        //   indexs de l'apartat a). Si |p'| minim es 0 o la longitud no
        //   quadra, revisa la derivada. La segona derivada no la veuras fins
        //   al TODO 7.
        //
        //   Provisionalment, una RECTA entre P1 i P2: la corba passa pels
        //   punts pero fa angles a cada un, i la derivada salta.

        float[] p1 = punts[tram];
        float[] p2 = punts[(tram + 1) % n];

        for (int i = 0; i < 3; i++) {
            switch (ordre) {
                case 0:
                    sortida[i] = p1[i] + (p2[i] - p1[i]) * s;
                    break;
                case 1:
                    sortida[i] = p2[i] - p1[i];
                    break;
                default:
                    sortida[i] = 0.0f;
                    break;
            }
        }
    }

    /**
     * Parametre u que correspon a haver recorregut una distancia des de u = 0.
     *
     * Cerca binaria a la taula i interpolacio lineal entre les dues mostres
     * veines. La interpolacio lineal es una aproximacio, pero amb 32 mostres per
     * tram l'error es molt per sota del que es pot veure.
     */
    public float parametrePerDistancia(float distancia) {
        distancia = enRang(distancia, longitud);

        // TODO (5/14): de distancia a parametre.
        //
        //   distancies[] ja esta plena (construeixTaula(), mes avall): la
        //   mostra k es a u = k / MOSTRES_PER_TRAM i distancies[k] es quant
        //   s'ha recorregut fins alla. Es CREIXENT, de manera que es pot fer
        //   una CERCA BINARIA.
        //
        //   a) Troba les dues mostres consecutives 'baix' i 'baix + 1' entre
        //      les quals cau la distancia. Amb una cerca lineal tambe
        //      funcionaria; amb 640 mostres i una crida per fotograma, la
        //      diferencia no es veu, pero quina complexitat te cada una?
        //
        //   b) Interpola linealment entre les dues per saber quina fraccio del
        //      tros has recorregut, i torna el parametre u corresponent.
        //      Vigila la divisio si el tros fa longitud zero.
        //
        //   Per que cal? Perque u NO es distancia. Un tram entre dos punts
        //   separats 3 unitats ocupa el mateix interval de u que un entre dos
        //   punts separats 0.8. Si avances u a ritme constant, el vehicle
        //   accelera als trams llargs i frena als curts.
        //
        //   COM HO COMPROVES: amb la camera orbital, la nau ha de recorrer el
        //   circuit a velocitat CONSTANT. Amb la versio provisional, fixa't
        //   com s'arrossega a la xicana (punts junts) i corre a la recta.
        //
        //   Provisionalment, una regla de tres: suposa que tots els trams fan
        //   el mateix.

        return distancia / longitud * n;
    }

    /**
     * Mostreja la corba i acumula la longitud de les cordes entre mostres.
     * Es fa un sol cop: la corba no canvia.
     */
    private float construeixTaula() {
        distancies[0] = 0.0f;
        posicio(0.0f, auxA);

        for (int k = 1; k < distancies.length; k++) {
            posicio((float) k / MOSTRES_PER_TRAM, auxB);
            distancies[k] = distancies[k - 1] + Vectors.distancia(auxA, auxB);
            Vectors.copia(auxB, auxA);
        }

        return distancies[distancies.length - 1];
    }

    /**
     * Les xifres que permeten saber si la corba esta be sense mirar-la:
     *
     *   - L'error als punts de control ha de ser practicament zero: si no, la
     *     corba no hi passa i la formula o els indexs estan malament.
     *   - |p'| no pot ser mai zero: seria un punt on la corba s'atura i la
     *     tangent no existeix.
     */
    private void registraComprovacions() {
        float errorMaxim = 0.0f;
        for (int i = 0; i < n; i++) {
            posicio(i, auxA);
            errorMaxim = Math.max(errorMaxim, Vectors.distancia(auxA, punts[i]));
        }

        float rapidesaMinima = Float.MAX_VALUE;
        for (int k = 0; k < n * MOSTRES_PER_TRAM; k++) {
            derivada((float) k / MOSTRES_PER_TRAM, auxA);
            rapidesaMinima = Math.min(rapidesaMinima, Vectors.longitud(auxA));
        }

        Log.i(TAG, String.format(java.util.Locale.ROOT,
                "Catmull-Rom: %d trams, longitud %.2f, error als punts de control %.1e, |p'| minim %.2f",
                n, longitud, errorMaxim, rapidesaMinima));
    }

    /** valor modul periode, sempre dins de [0, periode). */
    private static float enRang(float valor, float periode) {
        valor %= periode;
        return valor < 0.0f ? valor + periode : valor;
    }
}
