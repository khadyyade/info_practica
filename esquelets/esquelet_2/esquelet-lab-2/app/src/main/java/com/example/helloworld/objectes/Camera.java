package com.example.helloworld.objectes;

import android.opengl.Matrix;

/**
 * Camera de l'escena: manté la matriu de vista i la de projeccio, i el producte
 * de totes dues, que es el que es passa als shaders.
 *
 * Les dues matrius tenen feines diferents:
 *
 *   - La matriu de VISTA mou el mon perque la camera quedi a l'origen mirant
 *     cap a -Z. No mou la camera: mou tot el que no es la camera.
 *
 *   - La matriu de PROJECCIO transforma el volum de visio en el cub [-1, 1] i
 *     es la que compensa la relacio d'aspecte de la pantalla. Sense ella, un
 *     quadrat surt estirat perque el cub NDC es quadrat i la pantalla no.
 *
 * Es fa servir android.opengl.Matrix, que genera matrius en ordre de columnes
 * (column-major), que es exactament el que espera OpenGL.
 */
public class Camera {

    // Camp de visio vertical, en graus. Mes gran = mes angular i mes distorsio
    // de perspectiva; mes petit = mes teleobjectiu.
    private static final float CAMP_VISIO_PER_DEFECTE = 45.0f;

    // Plans de retall. Tot el que quedi mes a prop que PLA_PROPER o mes lluny
    // que PLA_LLUNYA no es dibuixa.
    //
    // No posis el pla proper absurdament petit: la precisio del buffer de
    // profunditat es reparteix de forma no lineal entre els dos plans, i un
    // pla proper molt petit la concentra tota al davant. El simptoma es el
    // "z-fighting": superficies properes que parpellegen entre elles.
    private static final float PLA_PROPER = 0.1f;
    private static final float PLA_LLUNYA = 100.0f;

    private final float[] matriuVista = new float[16];
    private final float[] matriuProjeccio = new float[16];
    private final float[] matriuVistaProjeccio = new float[16];

    private float campVisio = CAMP_VISIO_PER_DEFECTE;

    /**
     * Camera situada a (0, 0, 5) mirant cap a l'origen, amb el Y cap amunt.
     *
     * La projeccio arrenca com a identitat: no es pot calcular fins que es
     * coneixen les dimensions de la superficie, cosa que passa a
     * onSurfaceChanged().
     */
    public Camera() {
        Matrix.setIdentityM(matriuProjeccio, 0);
        mira(0.0f, 0.0f, 5.0f, 0.0f, 0.0f, 0.0f);
    }

    /**
     * Col-loca la camera i la fa mirar cap a un punt, amb el Y cap amunt.
     *
     * @param posX, posY, posZ                 on es la camera.
     * @param objectiuX, objectiuY, objectiuZ  cap a on mira.
     */
    public void mira(float posX, float posY, float posZ,
                     float objectiuX, float objectiuY, float objectiuZ) {

        // TODO (1/11a): construir la matriu de vista.
        //
        //   Matrix.setLookAtM() ho fa tot: li passes on es la camera, cap a on
        //   mira i quin vector considera "amunt" (fes servir 0, 1, 0).
        //
        //   Un cop tinguis la matriu, crida combina().

        throw new UnsupportedOperationException("TODO (1/11a): Camera.mira()");
    }

    /**
     * Recalcula la projeccio amb la relacio d'aspecte de la superficie.
     * Cal cridar-la des de onSurfaceChanged().
     */
    public void actualitzaProjeccio(int amplada, int alcada) {

        // TODO (1/11b): construir la matriu de projeccio en perspectiva.
        //
        //   a) Protegeix-te de l'alcada zero: durant el gir de pantalla pot
        //      arribar-hi, i dividir-hi donaria infinits que embruten totes
        //      les matrius a partir d'aquell moment.
        //
        //   b) Calcula la relacio d'aspecte com amplada / alcada, en coma
        //      flotant. Si ho fas amb enters, en vertical et sortira 0.
        //
        //   c) Matrix.perspectiveM() rep el camp de visio VERTICAL en graus,
        //      l'aspecte i els dos plans de retall. Tens camp de visio a
        //      "campVisio" i els plans a les constants de la classe.
        //
        //      Compte: el camp de visio es el vertical, i l'horitzontal el
        //      deriva de l'aspecte. En un mobil vertical, doncs, a l'ample es
        //      veu bastant MENYS mon que a l'alt.
        //
        //   d) Crida combina().

        throw new UnsupportedOperationException("TODO (1/11b): Camera.actualitzaProjeccio()");
    }

    /**
     * Recalcula el producte de les dues matrius. S'ha de cridar cada vegada que
     * en canvia alguna.
     */
    private void combina() {

        // TODO (1/11c): multiplicar les dues matrius amb Matrix.multiplyMM().
        //
        //   L'ordre importa, i es el CONTRARI de l'ordre en que s'apliquen a un
        //   vertex: el vertex rep primer la vista i despres la projeccio, pero
        //   la multiplicacio s'escriu projeccio * vista.
        //
        //   Si ho fas al revés compilara, no donara cap error de GL i la imatge
        //   sortira completament malament. No hi ha manera de detectar-ho si no
        //   es mirant-ho.

        throw new UnsupportedOperationException("TODO (1/11c): Camera.combina()");
    }

    /**
     * Canvia el camp de visio vertical, en graus. Nomes te efecte a partir de
     * la seguent crida a actualitzaProjeccio().
     */
    public void setCampVisio(float graus) {
        this.campVisio = graus;
    }

    /** Producte projeccio * vista, llest per enviar-lo com a uniform. */
    public float[] getMatriuVistaProjeccio() {
        return matriuVistaProjeccio;
    }

    public float[] getMatriuVista() {
        return matriuVista;
    }

    public float[] getMatriuProjeccio() {
        return matriuProjeccio;
    }
}
