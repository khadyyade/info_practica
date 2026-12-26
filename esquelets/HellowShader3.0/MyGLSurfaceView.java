package com.example.helloworld;

import android.content.Context;
import android.opengl.GLSurfaceView;

public class MyGLSurfaceView extends GLSurfaceView {
    private final MyGLRenderer renderer;

    public MyGLSurfaceView(Context context) {
        super(context);
        // Configura el contexto EGL a OpenGL ES 3.0
        setEGLContextClientVersion(3);

        renderer = new MyGLRenderer();
        setRenderer(renderer);
    }
}