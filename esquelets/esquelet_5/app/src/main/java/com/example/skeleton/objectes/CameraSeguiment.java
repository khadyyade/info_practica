package com.example.skeleton.objectes;

import android.opengl.Matrix;

import com.example.skeleton.corba.Vectors;

/**
 * Camera de seguiment en tercera persona: va darrere d'un vehicle i el mira.
 *
 * Si la camera es col-loques exactament on toca a cada fotograma, quedaria
 * enganxada al vehicle com si hi anes cargolada, i cada revolt seria un cop de
 * cap. Una camera de cinema, en canvi, va una mica endarrerida: es mou CAP a on
 * hauria de ser, pero sense arribar-hi de cop. Aixo es l'esmorteiment (damping).
 *
 * L'esmorteiment el fa factorEsmorteiment() (TODO 10), i el comparteixen la
 * camera, la velocitat del vehicle i la inclinacio als revolts.
 *
 * El camp de visio s'obre amb la velocitat: es el truc classic dels jocs de
 * curses per transmetre sensacio de velocitat sense moure res.
 */
public class CameraSeguiment extends Camera {

    private static final float PLA_PROPER = 0.1f;
    private static final float PLA_LLUNYA = 100.0f;

    /** Distancia darrere del vehicle i alcada per sobre. */
    private static final float DISTANCIA_DARRERE = 2.4f;
    private static final float ALCADA = 0.9f;

    /** Quant per davant del vehicle mira la camera. */
    private static final float ANTICIPACIO = 1.5f;

    /**
     * Com de rapid la camera atrapa la posicio ideal, en 1/segons. Amb 4, en
     * un quart de segon ha recorregut el 63% de la distancia que li faltava.
     * Mes gran: mes enganxada. Mes petit: mes "flotant".
     */
    private static final float RIGIDESA_POSICIO = 4.0f;
    private static final float RIGIDESA_MIRADA = 8.0f;

    /**
     * Quina part de la inclinacio del vehicle hereta la camera. A 0 la camera
     * mai s'inclina; a 1 s'inclina igual que el vehicle i l'horitzo gira tant
     * com ell, cosa que mareja.
     */
    private static final float HERENCIA_INCLINACIO = 0.35f;

    private static final float[] AMUNT_MON = {0.0f, 1.0f, 0.0f};

    private final float[] posicio = new float[3];
    private final float[] objectiu = new float[3];
    private final float[] amunt = {0.0f, 1.0f, 0.0f};

    private final float[] posicioIdeal = new float[3];
    private final float[] objectiuIdeal = new float[3];
    private final float[] amuntIdeal = new float[3];

    private final float[] matriuVistaRotacio = new float[16];
    private final float[] matriuVistaProjeccioSenseTranslacio = new float[16];

    private float aspecte = 1.0f;
    private float campVisio = 60.0f;

    // La primera vegada no s'esmorteeix: la camera es col-loca directament al
    // seu lloc. Si no, sortiria volant des de l'origen fins al vehicle.
    private boolean situada = false;

    public CameraSeguiment() {
        Matrix.setIdentityM(matriuVistaRotacio, 0);
    }

    @Override
    public void actualitzaProjeccio(int amplada, int alcada) {
        if (alcada == 0) {
            return;
        }
        aspecte = (float) amplada / (float) alcada;
        recalculaProjeccio();
    }

    /** Camp de visio vertical en graus. Es pot canviar a cada fotograma. */
    public void setCampVisio(float graus) {
        if (graus != campVisio) {
            campVisio = graus;
            recalculaProjeccio();
        }
    }

    /** La propera crida a segueix() col-locara la camera sense esmorteir. */
    public void reinicia() {
        situada = false;
    }

    /**
     * Col-loca la camera en un punt concret; a partir d'aqui, segueix() la
     * portara esmorteida fins a darrere del vehicle.
     */
    public void comencaDes(float[] posicio, float[] mirantA) {
        Vectors.copia(posicio, this.posicio);
        Vectors.copia(mirantA, this.objectiu);
        Vectors.copia(AMUNT_MON, this.amunt);
        situada = true;
    }

    /**
     * Mou la camera cap a la seva posicio ideal darrere del vehicle.
     *
     * @param posVehicle Posicio del vehicle.
     * @param amuntVehicle Eix amunt del vehicle, ja inclinat.
     * @param endavant   Direccio d'avanc del vehicle.
     * @param dt         Segons des del fotograma anterior.
     */
    public void segueix(float[] posVehicle, float[] amuntVehicle,
                        float[] endavant, float dt) {

        for (int i = 0; i < 3; i++) {
            // Darrere i amunt. L'alcada es respecte del MON i no del vehicle:
            // si no, en inclinar-se el vehicle la camera sortiria disparada cap
            // a un costat.
            posicioIdeal[i] = posVehicle[i] - endavant[i] * DISTANCIA_DARRERE
                    + AMUNT_MON[i] * ALCADA;

            objectiuIdeal[i] = posVehicle[i] + endavant[i] * ANTICIPACIO;

            amuntIdeal[i] = AMUNT_MON[i] * (1.0f - HERENCIA_INCLINACIO)
                    + amuntVehicle[i] * HERENCIA_INCLINACIO;
        }

        if (!situada) {
            Vectors.copia(posicioIdeal, posicio);
            Vectors.copia(objectiuIdeal, objectiu);
            Vectors.copia(amuntIdeal, amunt);
            situada = true;
        } else {
            apropa(posicio, posicioIdeal, factorEsmorteiment(RIGIDESA_POSICIO, dt));
            apropa(objectiu, objectiuIdeal, factorEsmorteiment(RIGIDESA_MIRADA, dt));
            apropa(amunt, amuntIdeal, factorEsmorteiment(RIGIDESA_POSICIO, dt));
        }

        Vectors.normalitza(amunt);

        Matrix.setLookAtM(matriuVista, 0,
                posicio[0], posicio[1], posicio[2],
                objectiu[0], objectiu[1], objectiu[2],
                amunt[0], amunt[1], amunt[2]);

        System.arraycopy(matriuVista, 0, matriuVistaRotacio, 0, 16);
        matriuVistaRotacio[12] = 0.0f;
        matriuVistaRotacio[13] = 0.0f;
        matriuVistaRotacio[14] = 0.0f;

        combina();
        combinaSenseTranslacio();
    }

    /**
     * Fraccio de la distancia restant que s'ha de recorrer aquest fotograma.
     * Ha de ser independent dels fotogrames per segon: vegeu el TODO.
     */
    public static float factorEsmorteiment(float rigidesa, float dt) {

        // TODO (10/14): esmorteiment independent dels fotogrames per segon.
        //
        //   Qui crida aquest metode fa, a cada fotograma:
        //
        //       actual += (objectiu - actual) * factor
        //
        //   La versio ingenua es un factor fix, per exemple 0.1: a cada
        //   fotograma recorre el 10% del que falta. Funciona, pero a 120 fps
        //   s'aplica el doble de vegades que a 60 i la camera es el doble de
        //   rigida. Un joc no es pot comportar diferent segons el mobil.
        //
        //   La forma correcta es
        //
        //       factor = 1 - e^(-rigidesa * dt)
        //
        //   a) Implementa-la.
        //
        //   b) Demostra (al paper, o amb un parell de numeros) que aplicar-la
        //      DUES vegades amb dt/2 deixa la mateixa distancia restant que
        //      aplicar-la UNA vegada amb dt. Aixo es exactament el que vol dir
        //      "independent dels fotogrames per segon". Fes el mateix amb el
        //      factor fix 0.1 i mira que no ho compleix.
        //
        //   c) Que vol dir 'rigidesa'? Despres de 1/rigidesa segons, quina
        //      fraccio de la distancia inicial queda per recorrer?
        //
        //   COM HO COMPROVES: amb un toc llarg passes a la camera de
        //   seguiment. Ha de sortir de la posicio de la camera orbital i
        //   VOLAR fins a darrere de la nau, frenant en arribar; als revolts
        //   ha d'anar una mica endarrerida. Amb el turbo, la nau ha d'accelerar
        //   progressivament (la velocitat tambe fa servir aquest metode).
        //
        //   Provisionalment 1: sense esmorteiment, la camera va cargolada a
        //   la nau i el turbo s'activa de cop.

        return 1.0f;
    }

    @Override
    public float[] getPosicioMon() {
        return posicio;
    }

    @Override
    public float[] getMatriuVistaProjeccioSenseTranslacio() {
        return matriuVistaProjeccioSenseTranslacio;
    }

    private void recalculaProjeccio() {
        Matrix.perspectiveM(matriuProjeccio, 0, campVisio, aspecte, PLA_PROPER, PLA_LLUNYA);
        combina();
        combinaSenseTranslacio();
    }

    private void combinaSenseTranslacio() {
        Matrix.multiplyMM(matriuVistaProjeccioSenseTranslacio, 0,
                matriuProjeccio, 0, matriuVistaRotacio, 0);
    }

    private static void apropa(float[] actual, float[] objectiu, float factor) {
        for (int i = 0; i < 3; i++) {
            actual[i] += (objectiu[i] - actual[i]) * factor;
        }
    }
}
