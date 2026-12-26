package com.example.skeleton.render;

import android.content.Context;
import android.content.res.AssetManager;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.util.Log;

import com.example.skeleton.corba.CarregadorCorba;
import com.example.skeleton.corba.CorbaCatmullRom;
import com.example.skeleton.corba.Trajectoria;
import com.example.skeleton.llums.Illuminacio;
import com.example.skeleton.llums.LlumDireccional;
import com.example.skeleton.llums.LlumPuntual;
import com.example.skeleton.objectes.Camera;
import com.example.skeleton.objectes.CameraOrtografica;
import com.example.skeleton.objectes.CameraPerspectiva;
import com.example.skeleton.objectes.CameraSeguiment;
import com.example.skeleton.objectes.CarregadorObj;
import com.example.skeleton.objectes.Escena;
import com.example.skeleton.objectes.LiniaCorba;
import com.example.skeleton.objectes.ObjecteObj;
import com.example.skeleton.objectes.QuadPantalla;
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
 *
 * Cada fotograma te tres passades:
 *
 *   1. MON I CEL, dibuixats a un FBO en lloc de a la pantalla.
 *   2. POSTPROCESSAT: un quad que cobreix la pantalla i hi pinta la imatge del
 *      FBO, deformada pels efectes.
 *   3. INTERFICIE, directament a la pantalla, per sobre. Va despres del
 *      postprocessat perque el HUD ha de quedar net: l'aberracio cromatica
 *      simula una lent, i el HUD no es veu a traves de cap lent.
 *
 * A mes, ara hi ha TEMPS: el renderitzador mesura quant ha passat des del
 * fotograma anterior i en deriva la velocitat, el moviment del vehicle,
 * l'esmorteiment de la camera i la intensitat dels efectes.
 */
public class Renderitzador implements GLSurfaceView.Renderer {

    // --- Velocitat del vehicle, en unitats d'escena per segon ---
    private static final float VELOCITAT_CREUER = 2.5f;
    private static final float VELOCITAT_TURBO = 7.5f;

    /**
     * Com de rapid canvia la velocitat cap a l'objectiu, en 1/segons. Amb 1.5
     * triga uns dos segons a arribar gairebe al maxim: es nota l'acceleracio.
     */
    private static final float RIGIDESA_ACCELERACIO = 1.5f;

    /**
     * Interval maxim entre fotogrames que es te en compte, en segons.
     *
     * Quan l'aplicacio torna de segon pla, o el depurador atura el fil, el
     * seguent dt pot ser de molts segons. Aplicat tal qual, el vehicle faria un
     * salt d'un tros de circuit. Retallant-lo, la simulacio simplement es
     * "congela" mentre l'aplicacio no es veu.
     */
    private static final float DT_MAXIM = 0.1f;

    /** Camp de visio de la camera de seguiment, en repos i a tota velocitat. */
    private static final float CAMP_VISIO_REPOS = 60.0f;
    private static final float CAMP_VISIO_TURBO = 80.0f;

    private static final float[] ORIGEN = {0.0f, 0.0f, 0.0f};

    private static final String TAG = "Renderitzador";

    /** Punts de control del circuit, exportats de Blender. */
    private static final String RUTA_CIRCUIT = "models/circuit.obj";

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
    private final CameraSeguiment cameraSeguiment = new CameraSeguiment();
    private final CameraOrtografica cameraUI = new CameraOrtografica();
    private final Illuminacio illuminacio = new Illuminacio();

    // Quina de les dues cameres 3D es fa servir. Nomes es toca des del fil GL
    // (els gestos hi arriben per queueEvent), de manera que no cal sincronitzar.
    private boolean modeSeguiment = false;

    // --- Moviment ---
    // La trajectoria i l'estat de la simulacio tambe sobreviuen al context: no
    // son recursos de GPU, i aixi en tornar de segon pla el vehicle continua
    // on era. Es carreguen al constructor, que no te context GL pero tampoc no
    // en necessita: llegir un fitxer i fer calculs es feina de CPU.
    private final Trajectoria trajectoria;
    private Trajectoria.ModeBase modeBase = Trajectoria.ModeBase.JOC;
    private boolean turbo = false;

    // Per no omplir el Logcat: com a molt un avis de base incorrecta per segon.
    private float tempsUltimAvis = -1.0f;
    private float velocitat = VELOCITAT_CREUER;

    // Base del vehicle, recalculada a cada fotograma.
    private final float[] posicioNau = new float[3];
    private final float[] dretaNau = new float[3];
    private final float[] amuntNau = new float[3];
    private final float[] endavantNau = new float[3];

    // --- Temps ---
    // nanoTime() i no currentTimeMillis(): el primer es monoton, el segon es
    // l'hora del rellotge i pot saltar enrere si el sistema la sincronitza.
    private final long instantInicial = System.nanoTime();
    private long instantAnterior = 0;
    private float temps = 0.0f;

    private GestorShaders gestorShaders;

    // El cubemap es COMPARTIT: el cel el dibuixa i els materials el
    // reflecteixen. El posseeix el renderitzador, que es qui l'allibera.
    private TexturaCubemap cubemapCel;

    private Escena escenaCel;
    private Escena escena;
    private Escena escenaUI;

    private QuadUI hud;

    private ObjecteObj nau;

    // --- Postprocessat ---
    // El FBO depen de la mida de la pantalla, que no es coneix fins a
    // onSurfaceChanged(). Per aixo NO es crea a onSurfaceCreated().
    private BufferFotograma bufferEscena;
    private QuadPantalla quadPantalla;

    private int ampladaPantalla;
    private int alcadaPantalla;

    public Renderitzador(Context context) {
        this.assets = context.getAssets();

        float[][] punts = CarregadorCorba.carrega(assets, RUTA_CIRCUIT);
        trajectoria = new Trajectoria(new CorbaCatmullRom(punts));

        camera.mira(0.0f, 0.0f, 0.0f);
        camera.situa(16.0f, 25.0f, 45.0f);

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

        // La "nau": un cub allargat que recorre la trajectoria. L'escala es
        // per eixos del model: estret (X), baix (Y) i llarg en la direccio del
        // morro (Z). La posicio i la rotacio les posa setOrientacio() a cada
        // fotograma.
        Material materialNau = new Material("textures/escacs.png")
                .setBrillantor(32.0f);

        nau = new ObjecteObj(assets, "models/cub.obj", materialNau,
                CarregadorObj.ModeUV.FITXER, TipusShader.TEXTURA_LLUM);
        nau.setEscala(0.45f, 0.16f, 0.9f);
        escena.afegeix(nau);

        // El circuit, perque es vegi per on passa la corba i on son els punts
        // de control (cada tram d'un color).
        escena.afegeix(new LiniaCorba(trajectoria.getCorba()));

        escenaUI = new Escena();
        hud = new QuadUI(assets, "textures/hud.png");
        escenaUI.afegeix(hud);

        escenaCel.inicialitza(gestorShaders);
        escena.inicialitza(gestorShaders);
        escenaUI.inicialitza(gestorShaders);

        quadPantalla = new QuadPantalla();
        quadPantalla.inicialitza(gestorShaders);

        // Si venim d'una perdua de context, el FBO antic apunta a objectes que
        // ja no existeixen. NO s'ha d'alliberar: els seus identificadors podrien
        // coincidir amb els d'objectes NOUS d'aquest context, i esborrariem els
        // que no toca. Simplement l'oblidem; onSurfaceChanged() en fara un altre.
        bufferEscena = null;

        // El primer fotograma despres de recuperar el context no ha d'arrossegar
        // tot el temps que l'aplicacio ha estat en segon pla.
        instantAnterior = 0;
    }


    @Override
    public void onDrawFrame(GL10 unused) {
        float dt = avancaTemps();

        actualitzaMoviment(dt);

        Camera camera3D = modeSeguiment ? cameraSeguiment : camera;

        // Intensitat dels efectes: 0 a velocitat de creuer, 1 a tota maquina.
        // Surt de la velocitat SUAVITZADA, de manera que els efectes entren i
        // surten progressivament en lloc d'encendre's de cop.
        float intensitat = limita((velocitat - VELOCITAT_CREUER)
                / (VELOCITAT_TURBO - VELOCITAT_CREUER), 0.0f, 1.0f);

        // TODO (13b/14): les tres passades.
        //
        //   Ara mateix tot es dibuixa directament a la pantalla, com al
        //   laboratori 4. Reorganitza-ho en tres passades:
        //
        //   PASSADA 1 - MON I CEL, AL FBO. Exactament el que hi ha ara per al
        //   mon i el cel, pero amb el FBO enllacat abans del glClear(). Un cop
        //   enllacat, el glClear() i tots els dibuixos van a la seva textura.
        //
        //   PASSADA 2 - POSTPROCESSAT, A LA PANTALLA.
        //     - Desenllaca el FBO. A partir d'aqui NO pot estar enllacat: el
        //       quad llegeix la seva textura, i llegir una textura mentre s'hi
        //       escriu (feedback loop) dona un resultat indefinit.
        //     - Fes un glClear(). Sembla inutil, perque el quad tapa tota la
        //       pantalla, pero a les GPU mobils (que treballen per rajoles)
        //       els estalvia llegir de memoria el contingut anterior.
        //     - Sense prova de profunditat ni barreja: es un sol quad pla.
        //     - Passa-li al quadPantalla la intensitat i el temps, i dibuixa'l.
        //
        //   PASSADA 3 - INTERFICIE, A LA PANTALLA, PER SOBRE. Com ara. Per que
        //   el HUD va DESPRES del postprocessat i no dins del FBO?
        //
        //   COM HO COMPROVES: abans de tocar el shader (TODO 14) la imatge ha
        //   de ser IDENTICA a la d'abans. Si surt negra: mira el Logcat (FBO
        //   incomplet?) i el filtre de minificacio del TODO 11. Si surt
        //   desordenada o amb objectes que es veuen a traves d'altres, falta
        //   la profunditat del FBO. Si surt en un raco o retallada, el
        //   viewport.

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);

        // --- MON 3D: amb profunditat, sense barreja ---
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glDepthFunc(GLES30.GL_LESS);
        GLES30.glDepthMask(true);
        GLES30.glDisable(GLES30.GL_BLEND);

        escena.draw(camera3D, illuminacio);

        // --- CEL: despres del mon, nomes on no s'ha dibuixat res ---
        GLES30.glDepthFunc(GLES30.GL_LEQUAL);
        GLES30.glDepthMask(false);

        escenaCel.draw(camera3D, null);

        GLES30.glDepthMask(true);
        GLES30.glDepthFunc(GLES30.GL_LESS);

        // --- INTERFICIE: sense profunditat, amb barreja ---
        GLES30.glDisable(GLES30.GL_DEPTH_TEST);
        GLES30.glEnable(GLES30.GL_BLEND);

        hud.setTemps(temps);
        hud.setResplendor(intensitat);

        escenaUI.draw(cameraUI, null);
    }

    /**
     * Mesura el temps transcorregut des del fotograma anterior.
     *
     * Tot el que es mou ho ha de fer segons el temps REAL i no segons el nombre
     * de fotogrames. Si el vehicle avances una quantitat fixa per fotograma,
     * aniria el doble de rapid en un mobil de 120 Hz que en un de 60, i a
     * empentes quan el sistema estigues ocupat.
     *
     * @return Segons des del fotograma anterior, retallat a DT_MAXIM.
     */
    private float avancaTemps() {

        // TODO (1/14): mesurar el temps.
        //
        //   Aquest metode ha de deixar a punt DUES coses diferents:
        //
        //   a) El camp 'temps': segons des de l'arrencada (instantInicial).
        //      Es el rellotge de les animacions dels shaders (uTemps).
        //
        //   b) El valor de retorn 'dt': segons des del fotograma ANTERIOR.
        //      Es el que fa moure la simulacio.
        //
        //   System.nanoTime() dona nanosegons en un long. Fes la resta en long
        //   i converteix a segons al final: si converteixes primer a float,
        //   un nombre de l'ordre de 10^13 perd tota la precisio dels
        //   decimals que t'interessen.
        //
        //   Dues trampes que has de resoldre:
        //
        //   - El PRIMER fotograma no te anterior (instantAnterior val 0, i
        //     onSurfaceCreated() el torna a posar a 0 en recuperar el
        //     context). Quin dt ha de tornar aleshores?
        //
        //   - Quan l'aplicacio torna de segon pla, o el depurador ha aturat
        //     el fil, el dt pot ser de molts segons i el vehicle faria un salt
        //     d'un tros de circuit. Fes servir DT_MAXIM.
        //
        //   Provisionalment es retorna un dt fix de 60 fps: tot es mou, pero
        //   a la velocitat que digui el dispositiu i no la real, i 'temps' no
        //   avanca (el HUD no batega).

        return 1.0f / 60.0f;
    }

    /**
     * Fa avancar la simulacio: velocitat, posicio del vehicle i camera.
     */
    private void actualitzaMoviment(float dt) {
        // La velocitat no salta a l'objectiu: s'hi apropa amb esmorteiment
        // exponencial, la mateixa formula que fa servir la camera de seguiment.
        float objectiu = turbo ? VELOCITAT_TURBO : VELOCITAT_CREUER;
        velocitat += (objectiu - velocitat)
                * CameraSeguiment.factorEsmorteiment(RIGIDESA_ACCELERACIO, dt);

        trajectoria.avanca(velocitat * dt);
        trajectoria.calculaBase(modeBase, velocitat, dt,
                posicioNau, dretaNau, amuntNau, endavantNau);

        // La base s'aplica igualment encara que sigui incorrecta: en mode
        // Frenet es tracta precisament de VEURE que falla. Pero es diu al
        // Logcat on falla i per que.
        String problema = Trajectoria.comprovaBase(dretaNau, amuntNau, endavantNau);
        if (problema != null && temps - tempsUltimAvis > 1.0f) {
            Log.w(TAG, String.format(java.util.Locale.ROOT,
                    "Base %s incorrecta a %.1f de %.1f: %s", modeBase,
                    trajectoria.getDistancia(), trajectoria.getCorba().getLongitud(), problema));
            tempsUltimAvis = temps;
        }

        nau.setOrientacio(posicioNau, dretaNau, amuntNau, endavantNau);

        // La camera de seguiment s'actualitza sempre, encara que no sigui
        // l'activa: aixi, quan s'hi canvia, ja es al seu lloc.
        cameraSeguiment.segueix(posicioNau, amuntNau, endavantNau, dt);

        float t = (velocitat - VELOCITAT_CREUER) / (VELOCITAT_TURBO - VELOCITAT_CREUER);
        cameraSeguiment.setCampVisio(CAMP_VISIO_REPOS
                + (CAMP_VISIO_TURBO - CAMP_VISIO_REPOS) * limita(t, 0.0f, 1.0f));
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        ampladaPantalla = width;
        alcadaPantalla = height;

        GLES30.glViewport(0, 0, width, height);

        camera.actualitzaProjeccio(width, height);
        cameraSeguiment.actualitzaProjeccio(width, height);
        cameraUI.actualitzaProjeccio(width, height);

        // TODO (13a/14): crear el FBO a la mida de la pantalla.
        //
        //   a) Crea el BufferFotograma (camp bufferEscena) amb la mida de la
        //      pantalla. Si fos mes petit, la imatge final sortiria borrosa; si
        //      fos mes gran, gastaries memoria en pixels que no es veuen.
        //
        //   b) Aquest metode es crida cada cop que canvia la mida (en girar el
        //      dispositiu) i una textura no es pot redimensionar: si ja n'hi
        //      havia un, allibera'l abans. Aqui SI que es pot alliberar,
        //      perque el context es el mateix. Llegeix el comentari del final
        //      d'onSurfaceCreated() per veure per que alla no.
        //
        //   c) Digues al quadPantalla quina textura ha de mostrejar i quina es
        //      la resolucio de la pantalla (la necessita el TODO 14).
        //
        //   Per que aqui i no a onSurfaceCreated()? Llegeix el comentari del
        //   camp bufferEscena.

        situaInterficie(width, height);
    }

    private void situaInterficie(int width, int height) {
        if (hud == null) {
            return; // encara no s'ha creat el context GL
        }

        float costat = Math.min(width, height) * 0.22f;
        float marge = Math.min(width, height) * 0.05f;

        hud.situa(marge, marge, costat, costat);
        aplicaTintHud();
    }

    /** El HUD fa d'indicador del mode de base: blanc en mode joc, taronja en Frenet. */
    private void aplicaTintHud() {
        if (modeBase == Trajectoria.ModeBase.FRENET) {
            hud.setTint(1.0f, 0.55f, 0.2f, 0.95f);
        } else {
            hud.setTint(1.0f, 1.0f, 1.0f, 0.92f);
        }
    }

    /**
     * Un toc senzill a la pantalla, en pixels. Des del fil GL, via
     * queueEvent(). Si cau sobre el HUD, alterna el mode de base del vehicle.
     */
    public void toca(float x, float y) {
        if (hud != null && hud.conte(x, y)) {
            modeBase = modeBase == Trajectoria.ModeBase.JOC
                    ? Trajectoria.ModeBase.FRENET
                    : Trajectoria.ModeBase.JOC;
            aplicaTintHud();
            Log.i(TAG, "Mode de base: " + modeBase);
        }
    }

    /**
     * Mou la camera orbital. La crida VistaGL des d'un queueEvent(), de manera
     * que arriba aqui ja executant-se al fil GL. Amb la camera de seguiment
     * activa no fa res: aquesta la mou el vehicle.
     *
     * @param factorApropament Multiplicador de la distancia; 1.0 la deixa igual.
     * @param deltaAzimut      Graus de gir horitzontal a sumar.
     * @param deltaElevacio    Graus de gir vertical a sumar.
     */
    public void mouCamera(float factorApropament, float deltaAzimut, float deltaElevacio) {
        if (modeSeguiment) {
            return;
        }

        if (factorApropament != 1.0f) {
            camera.apropa(factorApropament);
        }

        if (deltaAzimut != 0.0f || deltaElevacio != 0.0f) {
            camera.orbita(deltaAzimut, deltaElevacio);
        }
    }

    /** Activa o desactiva el turbo. Des del fil GL, via queueEvent(). */
    public void commutaTurbo() {
        turbo = !turbo;
    }

    /**
     * Alterna entre la camera orbital i la de seguiment. Des del fil GL, via
     * queueEvent().
     *
     * En passar a la de seguiment, aquesta comenca on era l'orbital i hi vola
     * esmorteida fins a darrere del vehicle: es la manera mes clara de veure
     * l'esmorteiment en accio.
     */
    public void commutaCamera() {
        modeSeguiment = !modeSeguiment;

        if (modeSeguiment) {
            cameraSeguiment.comencaDes(camera.getPosicioMon(), ORIGEN);
        }
    }

    private static float limita(float valor, float minim, float maxim) {
        return Math.max(minim, Math.min(maxim, valor));
    }
}
