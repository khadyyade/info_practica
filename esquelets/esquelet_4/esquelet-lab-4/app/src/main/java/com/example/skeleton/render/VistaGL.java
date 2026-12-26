package com.example.skeleton.render;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

/**
 * Superficie de dibuix OpenGL ES 3.0. Crea el fil de render, li assigna el
 * renderitzador i hi encamina els gestos.
 *
 * Reparticio dels gestos:
 *
 *   - Arrossegar en horitzontal: gira la camera al voltant del model (azimut).
 *   - Arrossegar en vertical: la puja i la baixa (elevacio).
 *   - Roda del ratoli: apropa i allunya.
 *   - Pincament de dos dits: apropa i allunya.
 *
 * L'arrossegament orbita i no apropa perque es l'unic gest que funciona amb un
 * sol punter, i orbitar es el que fa visibles la reflexio especular i el
 * cubemap: tots dos depenen del punt de vista i, amb la camera quieta, un
 * reflex sembla una taca pintada a sobre.
 *
 * L'apropament s'ha mogut a la roda perque al emulador el pincament exigeix
 * mantenir premuda la tecla Ctrl, i amb el ratoli sol nomes es genera un
 * punter. La roda, en canvi, hi funciona directament.
 */
public class VistaGL extends GLSurfaceView {

    /** Graus de gir per cada fraccio d'amplada de pantalla arrossegada. */
    private static final float GRAUS_PER_PANTALLA = 180.0f;

    /** Quant apropa cada clic de roda. */
    private static final float FACTOR_RODA = 1.12f;

    private final Renderitzador renderitzador;

    private final ScaleGestureDetector detectorPincament;
    private final GestureDetector detectorArrossegament;

    public VistaGL(Context context) {
        super(context);

        // Configura el context EGL a OpenGL ES 3.0
        setEGLContextClientVersion(3);

        // Demana explicitament un buffer de profunditat de 16 bits.
        // Parametres: R, G, B, A, profunditat, stencil.
        setEGLConfigChooser(8, 8, 8, 0, 16, 0);

        renderitzador = new Renderitzador(context);
        setRenderer(renderitzador);

        detectorPincament = new ScaleGestureDetector(context, new EscoltadorPincament());
        detectorArrossegament = new GestureDetector(context, new EscoltadorArrossegament());
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        detectorPincament.onTouchEvent(event);

        // Mentre hi hagi un pincament en curs no interpretem l'arrossegament:
        // si no, en separar els dits el moviment de cada un comptaria tambe com
        // a orbita i la camera faria un salt.
        if (!detectorPincament.isInProgress()) {
            detectorArrossegament.onTouchEvent(event);
        }

        // Retornem true per declarar que consumim l'esdeveniment. Si no,
        // deixariem de rebre els ACTION_MOVE i cap gest arribaria a formar-se.
        return true;
    }

    /**
     * La roda del ratoli NO arriba per onTouchEvent().
     *
     * Els esdeveniments de roda son "generics": no provenen d'una pantalla
     * tactil sino d'un dispositiu apuntador, i Android els encamina per un
     * metode separat. Es un detall facil de passar per alt, perque la resta del
     * ratoli (clics, arrossegaments) si que es tradueix a esdeveniments
     * tactils i funciona sense fer res.
     */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {

        // TODO (4/14): fer servir la roda del ratoli per apropar i allunyar.
        //
        //   a) Mira si event.getAction() val MotionEvent.ACTION_SCROLL. Si no,
        //      delega a super.onGenericMotionEvent(event) i prou: hi arriben
        //      molts altres esdeveniments que no ens interessen.
        //
        //   b) El desplacament de la roda es llegeix amb
        //      event.getAxisValue(MotionEvent.AXIS_VSCROLL). Es positiu quan la
        //      roda va cap endavant.
        //
        //   c) Converteix-ho en un factor multiplicatiu: FACTOR_RODA per
        //      apropar i el seu invers per allunyar. No facis servir la
        //      magnitud del valor, nomes el signe: cada dispositiu la reporta
        //      a la seva escala i el moviment sortiria irregular.
        //
        //   d) Crida demanaMoviment() i retorna true.
        //
        //   PER QUE UN METODE A PART I NO onTouchEvent()?
        //
        //   Perque la roda no es un esdeveniment TACTIL. Android distingeix
        //   entre els esdeveniments d'una pantalla tactil i els "generics" dels
        //   dispositius apuntadors, i els encamina per metodes diferents.
        //
        //   El que ho fa confus es que la resta del ratoli SI que es tradueix a
        //   esdeveniments tactils: els clics i els arrossegaments arriben per
        //   onTouchEvent() sense fer res especial. Nomes la roda va per aqui, i
        //   si no ho saps sembla que el ratoli funcioni a mitges sense motiu.

        throw new UnsupportedOperationException("TODO (4/14): onGenericMotionEvent()");
    }

    /**
     * Encua el moviment de la camera perque l'executi el fil de render.
     *
     * AQUEST queueEvent() ES IMPRESCINDIBLE.
     *
     * Els esdeveniments d'entrada arriben al fil principal (el de la
     * interficie), pero la camera la llegeix el fil de render mentre dibuixa.
     * Tocar-la directament des del fil d'entrada seria escriure-hi des d'un fil
     * mentre un altre la llegeix.
     *
     * El resultat no seria un error ni un bloqueig: serien parpellejos
     * ocasionals, quan un fotograma agafes la matriu a mig actualitzar. Es la
     * pitjor classe d'error, perque apareix poc i no es reprodueix a voluntat.
     *
     * queueEvent() encua el Runnable i el fil GL l'executa entre fotogrames,
     * quan ningu mes mira la camera.
     */
    private void demanaMoviment(final float factorApropament,
                                final float deltaAzimut,
                                final float deltaElevacio) {
        queueEvent(new Runnable() {
            @Override
            public void run() {
                renderitzador.mouCamera(factorApropament, deltaAzimut, deltaElevacio);
            }
        });
    }

    /**
     * Arrossegament amb un sol dit: orbita al voltant del model.
     */
    private class EscoltadorArrossegament extends GestureDetector.SimpleOnGestureListener {

        @Override
        public boolean onDown(MotionEvent event) {
            // SimpleOnGestureListener retorna false per defecte. Conve retornar
            // true per deixar clar que ens interessa la sequencia que comenca
            // aqui, i no nomes aquest esdeveniment solt.
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent inici, MotionEvent actual,
                                float distanciaX, float distanciaY) {

            // TODO (3/14): convertir l'arrossegament en una orbita.
            //
            //   a) Divideix cada distancia per la mida de la vista
            //      (getWidth() i getHeight()) i multiplica per
            //      GRAUS_PER_PANTALLA. El que ha de comptar es la FRACCIO de
            //      pantalla recorreguda, no els pixels: si no, el gest va el
            //      doble de rapid en una pantalla de 2400 que en una de 1080.
            //      Protegeix-te de les mides zero.
            //
            //   b) COMPTE AMB ELS SIGNES, que aqui son dos i es confonen.
            //
            //      Les distancies de onScroll() es calculen com a
            //      anterior - actual, de manera que arrossegar cap a l'esquerra
            //      o cap amunt dona valors POSITIUS.
            //
            //      I despres hi ha la questio de que mous: el gest mou el
            //      MODEL, pero el que gira es la CAMERA. Arrossegar cap a la
            //      dreta ha de fer rodar el model cap a la dreta, cosa que vol
            //      dir moure la camera cap a l'esquerra. Un dels dos eixos
            //      necessita un signe negatiu i l'altre no.
            //
            //      No ho endevinis: escriu-ho, prova-ho i corregeix. Es l'unica
            //      manera, i et passara igual amb qualsevol control de camera
            //      que facis a la vida.
            //
            //   c) Crida demanaMoviment() amb factor d'apropament 1.0 (no
            //      volem canviar la distancia) i els dos increments d'angle.

            throw new UnsupportedOperationException("TODO (3/14): onScroll()");
        }
    }

    /**
     * Pincament de dos dits: el gest estandard d'ampliar i reduir.
     */
    private class EscoltadorPincament extends ScaleGestureDetector.SimpleOnScaleGestureListener {

        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            // getScaleFactor() ja es un factor multiplicatiu al voltant de 1,
            // exactament el que espera la camera: no cal convertir res.
            demanaMoviment(detector.getScaleFactor(), 0.0f, 0.0f);
            return true;
        }
    }
}
