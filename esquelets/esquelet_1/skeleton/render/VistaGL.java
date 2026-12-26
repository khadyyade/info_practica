package com.example.skeleton.render;

import android.content.Context;
import android.opengl.GLSurfaceView;

/**
 * Superficie de dibuix OpenGL ES 3.0. Crea el fil de render i li assigna el
 * renderitzador.
 */
public class VistaGL extends GLSurfaceView {

    private final Renderitzador renderitzador;

    public VistaGL(Context context) {
        super(context);

        // Configura el context EGL a OpenGL ES 3.0
        setEGLContextClientVersion(3);

        // El renderitzador necessita el context per llegir els shaders d'assets
        renderitzador = new Renderitzador(context);
        setRenderer(renderitzador);
    }
}
