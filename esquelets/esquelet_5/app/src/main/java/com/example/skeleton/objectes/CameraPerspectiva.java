package com.example.skeleton.objectes;

import android.opengl.Matrix;

/**
 * Camera en perspectiva per a l'escena 3D: els objectes llunyans es veuen mes
 * petits.
 *
 * La posicio NO es guarda com a tres coordenades, sino com a distancia, azimut
 * i elevacio respecte del punt al qual mira. Aquesta representacio es la que
 * correspon a com es manipula la camera: orbitar es sumar a un angle i
 * apropar-se es tocar un escalar. Amb la posicio en cartesianes, les dues
 * operacions serien calculs de vectors molt mes enrevessats.
 *
 * De passada en surt gratis la matriu de vista sense translacio, que es la que
 * necessita el skybox.
 */
public class CameraPerspectiva extends Camera {

    // Camp de visio vertical, en graus. Mes gran = mes angular i mes distorsio
    // de perspectiva; mes petit = mes teleobjectiu.
    private static final float CAMP_VISIO_PER_DEFECTE = 45.0f;

    // Plans de retall. La precisio del buffer de profunditat es reparteix de
    // forma no lineal entre els dos: un pla proper molt petit la concentra tota
    // al davant i provoca z-fighting al fons.
    private static final float PLA_PROPER = 0.1f;
    private static final float PLA_LLUNYA = 100.0f;

    private static final float DISTANCIA_MINIMA = 1.5f;
    private static final float DISTANCIA_MAXIMA = 20.0f;

    /**
     * L'elevacio es limita a poc menys de 90 graus.
     *
     * Just als 90 la camera miraria en vertical i la seva direccio de mirada
     * seria paral-lela al vector "amunt" que es passa a setLookAtM(). Aquesta
     * funcio construeix la base fent productes vectorials amb aquest vector, i
     * amb dos vectors paral-lels el producte val zero: la matriu es degenera i
     * la imatge desapareix o fa un salt brusc.
     */
    private static final float ELEVACIO_MAXIMA = 89.0f;

    private final float[] objectiu = {0.0f, 0.0f, 0.0f};

    private float distancia = 6.0f;
    private float azimut = 0.0f;      // graus al voltant de l'eix Y
    private float elevacio = 10.0f;   // graus per sobre del pla horitzontal

    private float campVisio = CAMP_VISIO_PER_DEFECTE;

    // Posicio en cartesianes, derivada dels angles. Es un camp i no un valor de
    // retorn perque la il-luminacio la demana a cada objecte i a cada fotograma.
    private final float[] posicio = new float[3];

    // Vista amb la translacio eliminada: nomes l'orientacio.
    private final float[] matriuVistaRotacio = new float[16];
    private final float[] matriuVistaProjeccioSenseTranslacio = new float[16];

    public CameraPerspectiva() {
        actualitzaVista();
    }

    @Override
    public void actualitzaProjeccio(int amplada, int alcada) {
        if (alcada == 0) {
            return; // evitem dividir per zero durant la rotacio de pantalla
        }

        float aspecte = (float) amplada / (float) alcada;

        // perspectiveM rep el camp de visio VERTICAL i deriva l'horitzontal de
        // l'aspecte. En vertical, doncs, l'amplada visible es mes petita que
        // l'alcada: tingues-ho en compte en col-locar els objectes.
        Matrix.perspectiveM(matriuProjeccio, 0, campVisio, aspecte, PLA_PROPER, PLA_LLUNYA);

        combina();
        combinaSenseTranslacio();
    }

    /** Punt del mon al voltant del qual orbita la camera. */
    public void mira(float x, float y, float z) {
        objectiu[0] = x;
        objectiu[1] = y;
        objectiu[2] = z;
        actualitzaVista();
    }

    /** Estableix la posicio orbital de cop. */
    public void situa(float distancia, float azimutGraus, float elevacioGraus) {
        this.distancia = limita(distancia, DISTANCIA_MINIMA, DISTANCIA_MAXIMA);
        this.azimut = azimutGraus;
        this.elevacio = limita(elevacioGraus, -ELEVACIO_MAXIMA, ELEVACIO_MAXIMA);
        actualitzaVista();
    }

    /**
     * Gira la camera al voltant de l'objectiu sense canviar-ne la distancia.
     *
     * @param deltaAzimut   Graus a sumar al gir horitzontal. No es limita:
     *                      pots donar voltes senceres indefinidament.
     * @param deltaElevacio Graus a sumar al gir vertical. Si es limita, per no
     *                      arribar als pols.
     */
    public void orbita(float deltaAzimut, float deltaElevacio) {
        azimut += deltaAzimut;
        elevacio = limita(elevacio + deltaElevacio, -ELEVACIO_MAXIMA, ELEVACIO_MAXIMA);
        actualitzaVista();
    }

    /**
     * Apropa o allunya la camera mantenint la direccio de mirada.
     *
     * @param factor Mes gran que 1 apropa, mes petit que 1 allunya. Es
     *               multiplicatiu perque aixi encaixa amb el factor que donen
     *               els gestos de pincament i de roda, i perque el moviment es
     *               percep igual de rapid a qualsevol distancia.
     */
    public void apropa(float factor) {
        if (factor <= 0.0f) {
            return;
        }

        distancia = limita(distancia / factor, DISTANCIA_MINIMA, DISTANCIA_MAXIMA);
        actualitzaVista();
    }

    public void setCampVisio(float graus) {
        this.campVisio = graus;
    }

    public float getDistancia() {
        return distancia;
    }

    public float getAzimut() {
        return azimut;
    }

    public float getElevacio() {
        return elevacio;
    }

    @Override
    public float[] getPosicioMon() {
        return posicio;
    }

    /**
     * Projeccio multiplicada per la vista amb la TRANSLACIO ELIMINADA.
     *
     * La fa servir el skybox: un cel esta infinitament lluny, de manera que
     * desplacar-se no l'ha de moure, nomes girar-se. Si es fes servir la vista
     * sencera, la camera s'acostaria a les parets de la capsa i es veuria que
     * es una capsa.
     */
    @Override
    public float[] getMatriuVistaProjeccioSenseTranslacio() {
        return matriuVistaProjeccioSenseTranslacio;
    }

    private void actualitzaVista() {
        double azimutRad = Math.toRadians(azimut);
        double elevacioRad = Math.toRadians(elevacio);

        // Esferiques a cartesianes. El cosinus de l'elevacio escala el radi del
        // cercle horitzontal: com mes amunt, mes estret.
        float radiHoritzontal = (float) (distancia * Math.cos(elevacioRad));

        posicio[0] = objectiu[0] + (float) (radiHoritzontal * Math.sin(azimutRad));
        posicio[1] = objectiu[1] + (float) (distancia * Math.sin(elevacioRad));
        posicio[2] = objectiu[2] + (float) (radiHoritzontal * Math.cos(azimutRad));

        Matrix.setLookAtM(matriuVista, 0,
                posicio[0], posicio[1], posicio[2],
                objectiu[0], objectiu[1], objectiu[2],
                0.0f, 1.0f, 0.0f);

        // Copia de la vista amb la quarta columna (la translacio) anul-lada.
        // Nomes hi queda la rotacio 3x3 de dalt a l'esquerra.
        System.arraycopy(matriuVista, 0, matriuVistaRotacio, 0, 16);
        matriuVistaRotacio[12] = 0.0f;
        matriuVistaRotacio[13] = 0.0f;
        matriuVistaRotacio[14] = 0.0f;

        combina();
        combinaSenseTranslacio();
    }

    private void combinaSenseTranslacio() {
        Matrix.multiplyMM(matriuVistaProjeccioSenseTranslacio, 0,
                matriuProjeccio, 0, matriuVistaRotacio, 0);
    }

    private static float limita(float valor, float minim, float maxim) {
        return Math.max(minim, Math.min(maxim, valor));
    }
}
