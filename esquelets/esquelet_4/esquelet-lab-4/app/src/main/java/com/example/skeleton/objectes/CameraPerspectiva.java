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

        // TODO (2/14a): girar la camera al voltant de l'objectiu.
        //
        //   Suma els increments als angles i refes la vista. Tens limita() al
        //   final de la classe.
        //
        //   Fixa't en l'ASIMETRIA, que es intencionada:
        //
        //   - L'AZIMUT no es limita. Donar voltes senceres al voltant d'un
        //     objecte es perfectament raonable, i limitar-lo faria que el gest
        //     es quedes encallat a mig gir.
        //
        //   - L'ELEVACIO SI que s'ha de limitar a ELEVACIO_MAXIMA. Llegeix el
        //     comentari d'aquella constant: just als 90 graus la direccio de
        //     mirada seria paral-lela al vector "amunt" que es passa a
        //     setLookAtM(), i aquella funcio construeix la base amb productes
        //     vectorials contra aquest vector. Amb dos vectors paral-lels el
        //     producte val zero, la matriu es degenera i la imatge fa un salt
        //     o desapareix.

        throw new UnsupportedOperationException("TODO (2/14a): orbita()");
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

        // TODO (2/14b): apropar o allunyar la camera.
        //
        //   Amb la representacio esferica aixo es un one-liner: la distancia
        //   dividida pel factor, limitada entre DISTANCIA_MINIMA i
        //   DISTANCIA_MAXIMA, i refer la vista.
        //
        //   Compara-ho amb com hauria estat guardant la posicio en cartesianes:
        //   calcular el vector a l'objectiu, mesurar-lo, reescalar-lo i tornar
        //   a sumar. Es el mateix resultat amb molta mes feina. Triar bé la
        //   representacio de l'estat sol valer mes que optimitzar el codi que
        //   la manipula.
        //
        //   Protegeix-te d'un factor negatiu o nul: deixaria la distancia a
        //   zero o al darrere de l'objectiu.

        throw new UnsupportedOperationException("TODO (2/14b): apropa()");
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

        // TODO (1/14): refer la matriu de vista a partir dels angles.
        //
        //   a) CONVERTEIX ESFERIQUES A CARTESIANES per omplir el camp "posicio".
        //
        //      Tens distancia, azimut i elevacio en GRAUS. Math.sin() i
        //      Math.cos() treballen en radiants: fes servir Math.toRadians().
        //      Es un dels errors mes silenciosos que hi ha, perque amb graus
        //      sense convertir la camera es mou, pero malament.
        //
        //      L'elevacio determina l'altura (component Y) i tambe ESTRENY el
        //      cercle horitzontal: com mes amunt estiguis, mes petit es el radi
        //      del cercle que recorres. Aquest radi val distancia * cos(elevacio).
        //      Amb ell i l'azimut surten les components X i Z.
        //
        //      La posicio es RELATIVA a l'objectiu: suma-li les coordenades.
        //
        //   b) Construeix la matriu de vista amb Matrix.setLookAtM(), com ja
        //      feies, amb la posicio que acabes de calcular, l'objectiu, i
        //      (0, 1, 0) com a vector amunt.
        //
        //   c) FES LA COPIA SENSE TRANSLACIO a "matriuVistaRotacio".
        //
        //      Copia la matriu de vista sencera i despres anul-la la seva
        //      translacio. A una matriu column-major de 4x4 en un array de 16
        //      floats, la translacio son els elements 12, 13 i 14.
        //
        //      Aquesta matriu la necessitara el skybox de l'etapa 3: un cel
        //      infinitament llunya ha de GIRAR amb la camera pero no
        //      DESPLACAR-SE amb ella. Si li donessis la vista sencera, en
        //      moure't t'acostaries a les parets de la capsa i es veuria que es
        //      una capsa.
        //
        //   d) Acaba cridant combina() i combinaSenseTranslacio(), que refan
        //      els dos productes amb la projeccio.
        //
        //   COM HO COMPROVES: amb l'azimut a 0 i l'elevacio a 0, la camera ha
        //   de quedar sobre l'eix +Z mirant cap a l'origen, que es la posicio
        //   de sempre. Si amb aquests valors la imatge no es la que tenies a la
        //   practica anterior, has barrejat el sinus amb el cosinus.

        throw new UnsupportedOperationException("TODO (1/14): actualitzaVista()");
    }

    private void combinaSenseTranslacio() {
        Matrix.multiplyMM(matriuVistaProjeccioSenseTranslacio, 0,
                matriuProjeccio, 0, matriuVistaRotacio, 0);
    }

    private static float limita(float valor, float minim, float maxim) {
        return Math.max(minim, Math.min(maxim, valor));
    }
}
