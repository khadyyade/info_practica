package com.example.helloworld.render;

import android.content.Context;
import android.content.res.AssetManager;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;

import com.example.helloworld.objectes.Camera;
import com.example.helloworld.objectes.CarregadorObj;
import com.example.helloworld.objectes.Escena;
import com.example.helloworld.objectes.ObjecteObj;
import com.example.helloworld.objectes.Rectangle;
import com.example.helloworld.objectes.Triangle;
import com.example.helloworld.shaders.GestorShaders;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Renderitzador de l'escena. Nomes s'encarrega de muntar l'escena, netejar la
 * pantalla i delegar el dibuix: no sap res de buffers ni de compilar shaders.
 */
public class Renderitzador implements GLSurfaceView.Renderer {

    // Acces a la carpeta assets, necessari per llegir shaders, models i textures
    private final AssetManager assets;

    // La camera sobreviu a la perdua del context EGL: nomes conte matrius, cap
    // recurs de GPU. Es crea un sol cop, al constructor.
    private final Camera camera = new Camera();

    // Biblioteca de shaders: els carrega tots i els serveix per etiqueta
    private GestorShaders gestorShaders;

    // L'escena conte la llista d'objectes dibuixables
    private Escena escena;

    public Renderitzador(Context context) {
        // Guardem nomes l'AssetManager, no el Context, per no retenir l'Activity
        this.assets = context.getAssets();
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES30.glClearColor(0.1f, 0.1f, 0.1f, 1.0f);

        // Amb geometria 3D cal comparar la profunditat de cada fragment amb la
        // del que ja hi havia, o les cares del darrere tapen les del davant
        // segons l'ordre en que arriben els triangles.
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);

        // Atencio: aquest metode es pot executar mes d'una vegada. Quan
        // l'aplicacio torna de segon pla, el context EGL s'ha destruit i tots
        // els handles anteriors son invalids. Per aixo es reconstrueix tot aqui.

        // 1. Carregar tots els shaders del catalog TipusShader
        gestorShaders = new GestorShaders(assets);
        gestorShaders.carregaTots();

        // 2. Muntar l'escena. Els constructors no fan cap crida a GL, pero si
        //    llegeixen i analitzen els fitxers dels models.
        escena = new Escena();

        // Objectes plans amb color per vertex, a la banda central.
        // Les coordenades dels seus vertexs ara s'interpreten com a coordenades
        // de MON, no de pantalla: la camera les projecta com la resta.
        escena.afegeix(new Rectangle());
        escena.afegeix(new Triangle());

        // Model amb coordenades de textura REALS al fitxer. La textura escacs.png
        // porta marques de color a les cantonades (vermell a dalt a l'esquerra,
        // verd a dalt a la dreta, blau a baix a l'esquerra), aixi es veu de
        // seguida si les UV surten girades o invertides.
        //
        // Se li dona una rotacio en dos eixos perque ara, amb perspectiva, un
        // cub girat es llegeix com un cub i no com un quadrat pla.
        ObjecteObj cub = new ObjecteObj(assets,
                "models/cub.obj", "textures/escacs.png",
                CarregadorObj.ModeUV.FITXER);
        cub.setEscala(0.8f);
        cub.setPosicio(0.0f, -1.3f, 0.0f);
        cub.setRotacio(20.0f, 30.0f, 0.0f);
        escena.afegeix(cub);

        // Model SENSE mapa UV utilitzable: totes les seves coordenades de
        // textura son el mateix punt, de manera que es pintaria d'un color pla.
        // Generem les coordenades per projeccio esferica per poder-hi veure la
        // trama del tauler.
        //
        // El model esta tombat al pla XZ: fa 27.2 d'ample (X), 19.9 de fons (Z)
        // i nomes 4.6 d'alt (Y). Mirat de cara, doncs, nomes se'n veu el cantell.
        // El gir de -90 graus sobre X el posa de cara a la camera, i aixi es veu
        // la planta sencera de l'aranya.
        ObjecteObj spiderBot = new ObjecteObj(assets,
                "models/SpiderBot.obj", "textures/checkerMiV.png",
                CarregadorObj.ModeUV.ESFERICA);
        spiderBot.setEscala(1.0f);
        spiderBot.setPosicio(0.0f, 1.3f, 0.0f);
        spiderBot.setRotacio(-90.0f, 0.0f, 0.0f);
        escena.afegeix(spiderBot);

        // 3. Crear els VAO/VBO/EBO, resoldre els shaders i carregar les textures
        escena.inicialitza(gestorShaders);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        // Netejar la pantalla es cosa del renderitzador, no dels objectes.
        // Cal esborrar tambe el buffer de profunditat a cada fotograma: si no,
        // les comparacions es farien contra les profunditats del fotograma
        // anterior i el resultat seria que no es dibuixa gairebe res.
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);

        // Delegar: l'escena recorre la llista i crida el draw() de cada objecte
        escena.draw(camera);
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES30.glViewport(0, 0, width, height);

        // La projeccio depen de la relacio d'aspecte, que nomes es coneix aqui.
        // Aquest metode es torna a cridar en girar el dispositiu, de manera que
        // la correccio d'aspecte es manté sola.
        camera.actualitzaProjeccio(width, height);
    }
}
