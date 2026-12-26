package com.example.skeleton.render;

import android.content.Context;
import android.content.res.AssetManager;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;

import com.example.skeleton.llums.Illuminacio;
import com.example.skeleton.llums.LlumDireccional;
import com.example.skeleton.llums.LlumPuntual;
import com.example.skeleton.objectes.CameraOrtografica;
import com.example.skeleton.objectes.CameraPerspectiva;
import com.example.skeleton.objectes.CarregadorObj;
import com.example.skeleton.objectes.Escena;
import com.example.skeleton.objectes.ObjecteObj;
import com.example.skeleton.objectes.QuadUI;
import com.example.skeleton.objectes.Skybox;
import com.example.skeleton.shaders.GestorShaders;
import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.Material;
import com.example.skeleton.textures.TexturaCubemap;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Renderitzador de l'escena.
 *
 * Munta tres grups de geometria amb requisits d'estat de GL diferents: el cel,
 * el mon il-luminat i la interficie. Es el renderitzador qui controla aquest
 * estat perque es l'unic que sap en quin ordre es pinta tot; les escenes i els
 * objectes no se n'han d'assabentar.
 */
public class Renderitzador implements GLSurfaceView.Renderer {

    private static final String CARPETA_CEL = "textures/cel";

    /**
     * Costat maxim de cada cara del cubemap.
     *
     * Les imatges originals son de 2048, cosa que suposa uns 96 MB de memoria
     * de GPU i prop de 130 amb mipmaps. Reduint-les a 1024 baixa a una quarta
     * part i per a un cel es gairebe indistingible, perque sempre es veu de
     * lluny. Posa-hi 0 si vols la resolucio sencera.
     */
    private static final int MIDA_MAXIMA_CEL = 1024;

    /**
     * Carpeta amb les cares etiquetades de prova, amb el nom de la cara i una
     * marca "AMUNT" escrits a sobre.
     *
     * Serveixen per diagnosticar: si el cel es veu trencat o girat, canvia
     * CARPETA_CEL per aquesta i NOMS_CARDINALS per NOMS_PER_EIXOS, i veuras
     * exactament quina cara esta on.
     */
    private static final String CARPETA_CEL_PROVA = "textures/cel-prova";

    private final AssetManager assets;

    // Les cameres i les llums sobreviuen a la perdua del context EGL: nomes
    // contenen matrius i valors, cap recurs de GPU.
    private final CameraPerspectiva camera = new CameraPerspectiva();
    private final CameraOrtografica cameraUI = new CameraOrtografica();
    private final Illuminacio illuminacio = new Illuminacio();

    private GestorShaders gestorShaders;

    // El cubemap es COMPARTIT: el cel el dibuixa i els materials el
    // reflecteixen. El posseeix el renderitzador, que es qui l'allibera.
    private TexturaCubemap cubemapCel;

    private Escena escenaCel;
    private Escena escena;
    private Escena escenaUI;

    private QuadUI hud;

    public Renderitzador(Context context) {
        this.assets = context.getAssets();

        camera.mira(0.0f, 0.0f, 0.0f);
        camera.situa(6.0f, 25.0f, 15.0f);

        configuraIlluminacio();
    }

    /**
     * Una llum direccional que fa de sol i dues puntuals de colors a banda i
     * banda de l'escena.
     */
    private void configuraIlluminacio() {
        illuminacio.setAmbient(0.10f, 0.10f, 0.14f);

        // El vector diu cap on VIATGEN els raigs, no d'on venen.
        illuminacio.setLlumDireccional(new LlumDireccional(
                -0.4f, -1.0f, -0.6f,
                1.0f, 0.97f, 0.88f,
                0.55f));

        illuminacio.afegeixLlumPuntual(new LlumPuntual(
                -2.2f, 0.8f, 2.0f,
                0.35f, 0.65f, 1.0f,
                1.4f));

        illuminacio.afegeixLlumPuntual(new LlumPuntual(
                2.2f, -0.6f, 2.0f,
                1.0f, 0.45f, 0.2f,
                1.4f));

        // Les intensitats estan triades perque la suma de les tres llums mes la
        // reflexio no saturi. El shader no comprimeix rang: si passa d'1.0, el
        // color es retalla i les zones mes il-luminades es queden blanques i
        // planes, perdent-hi el detall de la textura i del mapa de normals.
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES30.glClearColor(0.05f, 0.06f, 0.09f, 1.0f);
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA);

        // Atencio: aquest metode es pot executar mes d'una vegada. Quan
        // l'aplicacio torna de segon pla, el context EGL s'ha destruit i tots
        // els handles anteriors son invalids. Per aixo es reconstrueix tot aqui.

        gestorShaders = new GestorShaders(assets);
        gestorShaders.carregaTots();

        // El cubemap primer: els materials i el cel hi faran referencia.
        cubemapCel = new TexturaCubemap(assets, CARPETA_CEL,
                TexturaCubemap.NOMS_CARDINALS, MIDA_MAXIMA_CEL);

        escenaCel = new Escena();
        escenaCel.afegeix(new Skybox(cubemapCel));

        escena = new Escena();

        // Cub: material complet amb mapa de normals i reflexio. Es el que te
        // coordenades de textura reals al fitxer, de manera que les seves
        // tangents son fiables i el mapa de normals hi queda ben orientat.
        Material materialCub = new Material("textures/checkerMiV.png")
                .setMapaNormals("textures/normal_bonys.png")
                .setMapaEntorn(cubemapCel)
                .setBrillantor(64.0f)
                .setReflectivitat(0.30f);

        ObjecteObj cub = new ObjecteObj(assets, "models/cub.obj", materialCub);
        cub.setEscala(1.1f);
        cub.setPosicio(-1.1f, 0.0f, 0.0f);
        cub.setRotacio(15.0f, 30.0f, 0.0f);
        escena.afegeix(cub);

        // SpiderBot: es queda amb el shader il-luminat sense mapa de normals.
        // Les seves coordenades de textura son totes el mateix punt, de manera
        // que cal generar-les per projeccio i les tangents que se'n derivarien
        // no serien de fiar.
        Material materialSpider = new Material("textures/checkerMiV.png")
                .setBrillantor(16.0f);

        ObjecteObj spiderBot = new ObjecteObj(assets, "models/SpiderBot.obj",
                materialSpider, CarregadorObj.ModeUV.ESFERICA, TipusShader.TEXTURA_LLUM);
        spiderBot.setEscala(1.6f);
        spiderBot.setPosicio(1.3f, 0.0f, 0.0f);
        spiderBot.setRotacio(-90.0f, 0.0f, 0.0f);
        escena.afegeix(spiderBot);

        escenaUI = new Escena();
        hud = new QuadUI(assets, "textures/hud.png");
        escenaUI.afegeix(hud);

        escenaCel.inicialitza(gestorShaders);
        escena.inicialitza(gestorShaders);
        escenaUI.inicialitza(gestorShaders);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);

        // --- MON 3D: amb profunditat, sense barreja ---
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glDepthFunc(GLES30.GL_LESS);
        GLES30.glDepthMask(true);
        GLES30.glDisable(GLES30.GL_BLEND);

        escena.draw(camera, illuminacio);

        // TODO (9/14): afegir la passada del cel, aqui entremig.
        //
        //   Va DESPRES del mon i ABANS de la interficie, i necessita dos canvis
        //   d'estat que has de deixar com estaven en acabar.
        //
        //   a) glDepthFunc(GL_LEQUAL).
        //
        //      Per defecte la funcio de profunditat es GL_LESS: un fragment
        //      passa si esta ESTRICTAMENT mes a prop del que ja hi ha. El cel
        //      arriba amb profunditat exactament 1.0 (ho fa el seu vertex
        //      shader) i el buffer, alla on no s'ha dibuixat res, tambe val
        //      1.0. Amb GL_LESS, 1.0 < 1.0 es fals i el cel NO es dibuixaria
        //      mai. Amb GL_LEQUAL, 1.0 <= 1.0 passa.
        //
        //      Aquest es el motiu pel qual, si el cel no apareix, el sospitos
        //      numero u es aquesta linia i no el shader.
        //
        //   b) glDepthMask(false).
        //
        //      Li prohibeix ESCRIURE al buffer de profunditat. Fixa't que es
        //      independent de la prova: un fragment pot comparar-se amb la
        //      profunditat sense deixar-hi rastre. El cel es infinitament
        //      llunya i no ha de tapar res del que es dibuixi despres.
        //
        //   c) escenaCel.draw() amb la camera en perspectiva i SENSE
        //      il-luminacio: el cel no es il-lumina, ja ES la llum de l'escena.
        //
        //   d) Deixa l'estat com estava: glDepthMask(true) i
        //      glDepthFunc(GL_LESS). Si no ho fas, el fotograma seguent
        //      comencara amb GL_LEQUAL i sense escriptura de profunditat, i el
        //      mon es dibuixara malament. Els errors d'estat global de GL son
        //      aixi: es manifesten en un lloc que no te res a veure amb la
        //      linia que els ha causat.

        // --- INTERFICIE: al damunt de tot, amb transparencia ---
        //
        // Sense prova de profunditat perque no competeix amb el mon, i amb
        // barreja perque el HUD te zones transparents. Va l'ultima perque amb
        // la barreja activada l'ordre importa: un fragment semitransparent es
        // combina amb el que JA hi ha al buffer de color.
        GLES30.glDisable(GLES30.GL_DEPTH_TEST);
        GLES30.glEnable(GLES30.GL_BLEND);

        escenaUI.draw(cameraUI, null);
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES30.glViewport(0, 0, width, height);

        camera.actualitzaProjeccio(width, height);
        cameraUI.actualitzaProjeccio(width, height);

        situaInterficie(width, height);
    }

    private void situaInterficie(int width, int height) {
        if (hud == null) {
            return; // encara no s'ha creat el context GL
        }

        float costat = Math.min(width, height) * 0.22f;
        float marge = Math.min(width, height) * 0.05f;

        hud.situa(marge, marge, costat, costat);
        hud.setTint(1.0f, 1.0f, 1.0f, 0.92f);
    }

    /**
     * Mou la camera. La crida VistaGL des d'un queueEvent(), de manera que
     * arriba aqui ja executant-se al fil GL.
     *
     * @param factorApropament Multiplicador de la distancia; 1.0 la deixa igual.
     * @param deltaAzimut      Graus de gir horitzontal a sumar.
     * @param deltaElevacio    Graus de gir vertical a sumar.
     */
    public void mouCamera(float factorApropament, float deltaAzimut, float deltaElevacio) {
        if (factorApropament != 1.0f) {
            camera.apropa(factorApropament);
        }

        if (deltaAzimut != 0.0f || deltaElevacio != 0.0f) {
            camera.orbita(deltaAzimut, deltaElevacio);
        }
    }
}
