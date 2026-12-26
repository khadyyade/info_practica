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
 *   - Doble toc: activa i desactiva el turbo.
 *   - Toc llarg: alterna entre la camera orbital i la de seguiment.
 *   - Toc sobre el HUD: alterna la base del vehicle entre Frenet i mode joc.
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
        if (event.getAction() == MotionEvent.ACTION_SCROLL) {
            float desplacament = event.getAxisValue(MotionEvent.AXIS_VSCROLL);

            // Roda cap endavant (valor positiu) apropa.
            float factor = desplacament > 0 ? FACTOR_RODA : 1.0f / FACTOR_RODA;

            demanaMoviment(factor, 0.0f, 0.0f);
            return true;
        }

        return super.onGenericMotionEvent(event);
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

            int amplada = getWidth();
            int alcada = getHeight();

            if (amplada <= 0 || alcada <= 0) {
                return true;
            }

            // Es divideix per la mida de la vista perque el gest es comporti
            // igual en una pantalla de 1080 que en una de 2400: el que compta
            // es la fraccio de pantalla recorreguda, no els pixels.
            //
            // Compte amb el signe: les distancies son anterior - actual, de
            // manera que arrossegar cap a l'esquerra o cap amunt dona valors
            // POSITIUS. Arrossegar cap a la dreta ha de girar el model cap a la
            // dreta, i per tant la camera cap a l'esquerra: d'aqui el signe.
            float deltaAzimut = (distanciaX / amplada) * GRAUS_PER_PANTALLA;
            float deltaElevacio = -(distanciaY / alcada) * GRAUS_PER_PANTALLA;

            demanaMoviment(1.0f, deltaAzimut, deltaElevacio);

            return true;
        }

        /**
         * GestureDetector detecta el doble toc sol perque aquest escoltador
         * implementa OnDoubleTapListener (SimpleOnGestureListener ja ho fa).
         * Com amb la camera, el canvi s'ha de fer al fil GL.
         */
        @Override
        public boolean onDoubleTap(MotionEvent event) {
            queueEvent(new Runnable() {
                @Override
                public void run() {
                    renderitzador.commutaTurbo();
                }
            });
            return true;
        }

        /**
         * Toc senzill CONFIRMAT: el detector espera prou per descartar que
         * sigui el primer d'un doble toc. Per aixo arriba amb un petit retard.
         */
        @Override
        public boolean onSingleTapConfirmed(MotionEvent event) {
            final float x = event.getX();
            final float y = event.getY();
            queueEvent(new Runnable() {
                @Override
                public void run() {
                    renderitzador.toca(x, y);
                }
            });
            return true;
        }

        @Override
        public void onLongPress(MotionEvent event) {
            queueEvent(new Runnable() {
                @Override
                public void run() {
                    renderitzador.commutaCamera();
                }
            });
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
