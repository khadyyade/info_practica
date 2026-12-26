package com.example.skeleton.render;

import android.content.Context;
import android.content.res.AssetManager;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;

import com.example.skeleton.objectes.Escena;
import com.example.skeleton.objectes.Rectangle;
import com.example.skeleton.objectes.Triangle;
import com.example.skeleton.shaders.GestorShaders;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Renderitzador de l'escena. Nomes s'encarrega de muntar l'escena, netejar la
 * pantalla i delegar el dibuix: no sap res de buffers ni de compilar shaders.
 */
public class Renderitzador implements GLSurfaceView.Renderer {

    // Acces a la carpeta assets, necessari per llegir els fitxers de shader
    private final AssetManager assets;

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

        // Atencio: aquest metode es pot executar mes d'una vegada. Quan
        // l'aplicacio torna de segon pla, el context EGL s'ha destruit i tots
        // els handles anteriors son invalids. Per aixo es reconstrueix tot aqui.

        // 1. Carregar tots els shaders del catalog TipusShader
        gestorShaders = new GestorShaders(assets);
        gestorShaders.carregaTots();

        // 2. Muntar l'escena. Els constructors no fan cap crida a GL.
        escena = new Escena();
        escena.afegeix(new Rectangle());
        escena.afegeix(new Triangle());

        // 3. Crear els VAO/VBO/EBO i resoldre els shaders de cada objecte
        escena.inicialitza(gestorShaders);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        // Netejar la pantalla es cosa del renderitzador, no dels objectes
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);

        // Delegar: l'escena recorre la llista i crida el draw() de cada objecte
        escena.draw();
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES30.glViewport(0, 0, width, height);
    }
}
