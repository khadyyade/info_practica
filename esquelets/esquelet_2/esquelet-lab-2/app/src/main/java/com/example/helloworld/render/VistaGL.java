package com.example.helloworld.render;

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

        // Demana explicitament un buffer de profunditat de 16 bits.
        // Parametres: R, G, B, A, profunditat, stencil.
        // Sense buffer de profunditat, un model 3D es dibuixa en l'ordre en que
        // arriben els triangles i les cares de darrere tapen les de davant.
        setEGLConfigChooser(8, 8, 8, 0, 16, 0);

        // El renderitzador necessita el context per llegir els shaders i els
        // models de la carpeta assets
        renderitzador = new Renderitzador(context);
        setRenderer(renderitzador);
    }
}
