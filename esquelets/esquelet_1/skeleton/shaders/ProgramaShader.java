package com.example.skeleton.shaders;

import android.content.res.AssetManager;
import android.opengl.GLES30;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Classe per gestionar un programa de shaders GLSL complet (Vertex + Fragment).
 *
 * Els shaders es llegeixen de fitxers situats a la carpeta "assets" del projecte
 * (per exemple "shaders/vertex_color.ver" i "shaders/vertex_color.fra"). La
 * classe s'encarrega de llegir-los, compilar-los, vincular-los i comprovar els
 * errors en cada pas.
 */
public class ProgramaShader {

    private static final String TAG = "ProgramaShader";

    private int mProgramHandle; // Identificador del programa vinculat (linked program)

    /**
     * Constructor principal: carrega els shaders des de fitxers dels assets.
     *
     * @param assets             AssetManager, obtingut amb context.getAssets().
     * @param rutaVertexShader   Ruta del fitxer del Vertex Shader dins d'assets.
     * @param rutaFragmentShader Ruta del fitxer del Fragment Shader dins d'assets.
     */
    public ProgramaShader(AssetManager assets, String rutaVertexShader, String rutaFragmentShader) {
        this(llegeixFitxer(assets, rutaVertexShader), llegeixFitxer(assets, rutaFragmentShader));
    }

    /**
     * Constructor que rep directament el codi font dels shaders: els compila,
     * crea el programa, el vincula i comprova que tot hagi anat be.
     *
     * @param vertexShaderSource   Codi font del Vertex Shader.
     * @param fragmentShaderSource Codi font del Fragment Shader.
     * @throws RuntimeException si la compilacio o la vinculacio falla.
     */
    public ProgramaShader(String vertexShaderSource, String fragmentShaderSource) {

        // TODO (2/7): construir el programa shader complet.
        //
        //   a) Compilar els dos shaders cridant carregaShader() amb
        //      GL_VERTEX_SHADER i GL_FRAGMENT_SHADER.
        //
        //   b) Crear el programa amb glCreateProgram(). Retorna 0 si falla.
        //
        //   c) Adjuntar-hi els dos shaders (glAttachShader) i vincular-lo
        //      (glLinkProgram).
        //
        //   d) Un cop vinculat, els objectes de shader individuals ja no son
        //      necessaris: marca'ls per esborrar amb glDeleteShader(). GL els
        //      alliberara quan es desadjuntin. Pensa en quin ordre ho has de
        //      fer respecte al glLinkProgram.
        //
        //   e) Comprovar el resultat amb glGetProgramiv() i GL_LINK_STATUS.
        //      Si ha fallat, glGetProgramInfoLog() dona el missatge del
        //      vinculador: registra'l amb Log.e, esborra el programa i llenca
        //      una RuntimeException que inclogui aquest missatge.
        //
        //   Compte amb les fuites: si el fragment shader falla a compilar, el
        //   vertex shader ja esta creat i cal esborrar-lo abans de propagar
        //   l'excepcio.

        throw new UnsupportedOperationException("TODO (2/7): constructor de ProgramaShader");
    }

    /**
     * Llegeix un fitxer de text de la carpeta assets i en retorna el contingut.
     *
     * JA IMPLEMENTAT: es entrada/sortida de Java, no te res a veure amb OpenGL.
     *
     * @param assets AssetManager del context de l'aplicacio.
     * @param ruta   Ruta del fitxer dins d'assets (ex. "shaders/vertex_color.ver").
     * @return El codi font del shader com a String.
     * @throws RuntimeException si el fitxer no existeix o no es pot llegir.
     */
    private static String llegeixFitxer(AssetManager assets, String ruta) {
        StringBuilder codi = new StringBuilder();

        // try-with-resources: tanca el stream automaticament, tambe si hi ha excepcio.
        try (InputStream is = assets.open(ruta);
             BufferedReader lector = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {

            String linia;
            while ((linia = lector.readLine()) != null) {
                // El salt de linia es imprescindible: GLSL usa directives (#version)
                // i comentaris de linia que es trencarien si s'enganxessin les linies.
                codi.append(linia).append('\n');
            }
        } catch (IOException e) {
            Log.e(TAG, "No s'ha pogut llegir el fitxer de shader: " + ruta, e);
            throw new RuntimeException("No s'ha pogut llegir el fitxer de shader: " + ruta, e);
        }

        if (codi.length() == 0) {
            throw new RuntimeException("El fitxer de shader es buit: " + ruta);
        }

        return codi.toString();
    }

    /**
     * Carrega i compila un sol shader (vertex o fragment) i comprova si hi ha errors.
     *
     * @param type         Tipus de shader (GL_VERTEX_SHADER o GL_FRAGMENT_SHADER).
     * @param shaderSource El codi font del shader.
     * @return L'identificador (handle) del shader compilat.
     * @throws RuntimeException si no es pot crear o compilar el shader.
     */
    private int carregaShader(int type, String shaderSource) {

        // TODO (1/7): crear, compilar i validar un shader.
        //
        //   a) glCreateShader(type) crea l'objecte i retorna el seu handle,
        //      o 0 si no s'ha pogut crear.
        //
        //   b) glShaderSource() li passa el codi font i glCompileShader() el
        //      compila. Cap de les dues crides informa de si ha anat be.
        //
        //   c) glGetShaderiv() amb GL_COMPILE_STATUS escriu el resultat dins
        //      d'un array d'enters que li has de proporcionar. Quina mida
        //      necessita aquest array?
        //
        //   d) Si la compilacio ha fallat, glGetShaderInfoLog() retorna el
        //      missatge del compilador GLSL, amb el numero de linia del fitxer.
        //      Registra'l amb Log.e, esborra el shader i llenca una
        //      RuntimeException que inclogui el missatge.
        //
        //   No retornis mai un handle invalid: val mes petar aviat i amb un
        //   missatge clar que acabar amb una pantalla negra sense explicacio.

        throw new UnsupportedOperationException("TODO (1/7): carregaShader()");
    }

    /**
     * Activa aquest programa shader perque sigui utilitzat per al rendering.
     */
    public void use() {
        GLES30.glUseProgram(mProgramHandle);
    }

    /**
     * Obte la localitzacio d'una variable uniform del programa.
     */
    public int getUniformLocation(String nom) {
        return GLES30.glGetUniformLocation(mProgramHandle, nom);
    }

    /**
     * Obte la localitzacio d'un atribut de vertex del programa.
     */
    public int getAttribLocation(String nom) {
        return GLES30.glGetAttribLocation(mProgramHandle, nom);
    }

    /**
     * Obte l'identificador del programa GLSL.
     */
    public int getProgramHandle() {
        return mProgramHandle;
    }

    /**
     * Funcio de neteja per eliminar el programa GL. Ha de cridar-se des del fil GL.
     */
    public void deleteProgram() {
        if (mProgramHandle != 0) {
            GLES30.glDeleteProgram(mProgramHandle);
            mProgramHandle = 0;
        }
    }
}
