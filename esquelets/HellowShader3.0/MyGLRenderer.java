package com.example.helloworld;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

public class MyGLRenderer implements GLSurfaceView.Renderer {

    // --- SHADERS GLSL ES 3.00 CON 2 ATRIBUTOS ---
    private final String vertexShaderCode =
            "#version 300 es\n" +
                    "layout(location = 0) in vec3 aPosition;\n" + // Atributo 0: Posición (vec3)
                    "layout(location = 1) in vec3 aColor;\n" +    // Atributo 1: Color (vec3)
                    "out vec3 vColor;\n" +                       // Salida hacia el Fragment Shader
                    "void main() {\n" +
                    "    vColor = aColor;\n" +
                    "    gl_Position = vec4(aPosition, 1.0);\n" +
                    "}";

    private final String fragmentShaderCode =
            "#version 300 es\n" +
                    "precision mediump float;\n" +
                    "in vec3 vColor;\n" +                         // Entrada interpolada del Vertex Shader
                    "out vec4 fragColor;\n" +
                    "void main() {\n" +
                    "    fragColor = vec4(vColor, 1.0);\n" +     // Color final del píxel
                    "}";

    // Vértices entrelazados: Posición (X, Y, Z) + Color (R, G, B) para un rectángulo (4 vértices)
    private static final float[] vertices = {
            // Posición (X,Y,Z)      // Color (R,G,B)
            0.5f,  0.5f, 0.0f,     1.0f, 0.0f, 0.0f, // Vértice 0: Superior derecho (Rojo)
            0.5f, -0.5f, 0.0f,     0.0f, 1.0f, 0.0f, // Vértice 1: Inferior derecho (Verde)
            -0.5f, -0.5f, 0.0f,     0.0f, 0.0f, 1.0f, // Vértice 2: Inferior izquierdo (Azul)
            -0.5f,  0.5f, 0.0f,     1.0f, 1.0f, 0.0f  // Vértice 3: Superior izquierdo (Amarillo)
    };

    // Índices para dibujar 2 triángulos usando 4 vértices
    private static final short[] indices = {
            0, 1, 3, // Primer triángulo
            1, 2, 3  // Segundo triángulo
    };

    private static final int FLOAT_SIZE = 4; // 4 bytes por float
    private static final int SHORT_SIZE = 2; // 2 bytes por short
    private static final int STRIDE = 6 * FLOAT_SIZE; // 6 floats por vértice (3 pos + 3 color) = 24 bytes

    private int program;

    // Handles/IDs de los objetos de buffer en la GPU
    private final int[] vaoId = new int[1];
    private final int[] vboId = new int[1];
    private final int[] eboId = new int[1];

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES30.glClearColor(0.1f, 0.1f, 0.1f, 1.0f);

        // 1. Compilar y vincular Shaders
        int vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, vertexShaderCode);
        int fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, fragmentShaderCode);

        program = GLES30.glCreateProgram();
        GLES30.glAttachShader(program, vertexShader);
        GLES30.glAttachShader(program, fragmentShader);
        GLES30.glLinkProgram(program);

        // 2. Crear buffers nativos en la memoria cliente (RAM)
        FloatBuffer vertexBuffer = ByteBuffer.allocateDirect(vertices.length * FLOAT_SIZE)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(vertices);
        vertexBuffer.position(0);

        ShortBuffer indexBuffer = ByteBuffer.allocateDirect(indices.length * SHORT_SIZE)
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()
                .put(indices);
        indexBuffer.position(0);

        // 3. Generar nombres/IDs para VAO, VBO y EBO
        GLES30.glGenVertexArrays(1, vaoId, 0);
        GLES30.glGenBuffers(1, vboId, 0);
        GLES30.glGenBuffers(1, eboId, 0);

        // 4. Enlazar VAO para empezar a guardar la configuración del objeto
        GLES30.glBindVertexArray(vaoId[0]);

        // 5. Configurar VBO (Datos de Vértices: Posición + Color)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId[0]);
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.length * FLOAT_SIZE, vertexBuffer, GLES30.GL_STATIC_DRAW);

        // 6. Configurar EBO (Índices)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, eboId[0]);
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.length * SHORT_SIZE, indexBuffer, GLES30.GL_STATIC_DRAW);

        // 7. Configurar Atributo 0: Posición (vec3)
        GLES30.glVertexAttribPointer(
                0,                     // Location 0 en Vertex Shader
                3,                     // Tamaño: 3 floats (X, Y, Z)
                GLES30.GL_FLOAT,       // Tipo de datos
                false,                 // No normalizado
                STRIDE,                // Stride: 24 bytes entre vértices
                0                      // Offset: Comienza en el byte 0
        );
        GLES30.glEnableVertexAttribArray(0);

        // 8. Configurar Atributo 1: Color (vec3)
        GLES30.glVertexAttribPointer(
                1,                     // Location 1 en Vertex Shader
                3,                     // Tamaño: 3 floats (R, G, B)
                GLES30.GL_FLOAT,       // Tipo de datos
                false,                 // No normalizado
                STRIDE,                // Stride: 24 bytes entre vértices
                3 * FLOAT_SIZE         // Offset: Comienza tras los 3 floats de posición (12 bytes)
        );
        GLES30.glEnableVertexAttribArray(1);

        // 9. Desenlazar el VAO para evitar modificaciones accidentales
        GLES30.glBindVertexArray(0);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);

        GLES30.glUseProgram(program);

        // --- DIBUJO ULTRA-EFICIENTE CON VAO ---
        // Toda la configuración de VBO, EBO y punteros de atributos se restaura con una sola llamada
        GLES30.glBindVertexArray(vaoId[0]);

        // Dibujar usando el EBO (6 índices, tipo UNSIGNED_SHORT)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indices.length, GLES30.GL_UNSIGNED_SHORT, 0);

        // Desenlazar VAO
        GLES30.glBindVertexArray(0);
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES30.glViewport(0, 0, width, height);
    }

    private int loadShader(int type, String shaderCode) {
        int shader = GLES30.glCreateShader(type);
        GLES30.glShaderSource(shader, shaderCode);
        GLES30.glCompileShader(shader);
        return shader;
    }
}