package com.example.helloworld.objectes;

import android.content.res.AssetManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carregador de fitxers Wavefront OBJ.
 *
 * EL PROBLEMA QUE HAS DE RESOLDRE: un fitxer OBJ indexa cada atribut per
 * separat. Una cara es descriu aixi:
 *
 *     f 3/7/1 8/2/1 9/5/1
 *
 * i cada numero de cada grup apunta a una llista DIFERENT: el primer a les
 * posicions (linies "v"), el segon a les coordenades de textura ("vt") i el
 * tercer a les normals ("vn").
 *
 * OpenGL no admet aixo. Nomes accepta UN index per vertex, i aquest index ha de
 * seleccionar alhora la posicio, la coordenada de textura i la normal. Cal,
 * doncs, convertir d'un esquema a l'altre.
 *
 * Format de sortida: vertexs entrellacats de 8 floats
 *     posicio (X, Y, Z) + coordenada de textura (U, V) + normal (X, Y, Z)
 *
 * Limitacions acceptades: no llegeix fitxers .mtl (materials), ignora els grups
 * i els objectes, i no genera normals quan el fitxer no en porta.
 */
public final class CarregadorObj {

    private static final String TAG = "CarregadorObj";

    /** Floats per vertex a la sortida: 3 posicio + 2 textura + 3 normal. */
    public static final int FLOATS_PER_VERTEX = 8;

    /** Repeticions de la textura en generar coordenades per projeccio. */
    private static final float REPETICIONS_UV = 1.0f;

    /**
     * Les coordenades de textura d'un OBJ tenen l'origen a BAIX a l'esquerra.
     * Quan una imatge es puja amb GLUtils.texImage2D(), la primera fila del
     * bitmap (la de DALT) acaba sent la fila V = 0 de la textura. Les dues
     * convencions estan invertides, i el resultat es que el model surt amb la
     * textura capgirada verticalment.
     *
     * Ho compensem invertint la V en llegir-la. Si en acabar la practica veus
     * la textura del cub del revés, aquesta constant es la sospitosa.
     */
    private static final boolean INVERTEIX_V = true;

    /**
     * D'on surten les coordenades de textura.
     *
     * Molts models descarregats no porten mapa UV utilitzable: o no tenen cap
     * linia "vt", o les tenen totes col-lapsades en un sol punt perque es
     * pintaven amb colors de material en lloc de textures. En aquests casos el
     * model es veu d'un color pla i uniforme, cosa que sembla un error del
     * carregador pero no ho es.
     */
    public enum ModeUV {
        /** Usa les coordenades "vt" del fitxer. El correcte si el model en porta. */
        FITXER,

        /** Projeccio esferica des del centre del model. */
        ESFERICA,

        /** Projeccio cilindrica al voltant de l'eix Y. */
        CILINDRICA
    }

    private CarregadorObj() {
        // Classe d'utilitats: no s'instancia.
    }

    /**
     * Resultat de la carrega: les dades llestes per pujar-les a un VBO i un EBO.
     */
    public static class DadesMalla {
        public final float[] vertices;
        public final int[] indices;

        DadesMalla(float[] vertices, int[] indices) {
            this.vertices = vertices;
            this.indices = indices;
        }

        public int getNombreVertexs() {
            return vertices.length / FLOATS_PER_VERTEX;
        }

        public int getNombreTriangles() {
            return indices.length / 3;
        }
    }

    public static DadesMalla carrega(AssetManager assets, String ruta) {
        return carrega(assets, ruta, true, ModeUV.FITXER);
    }

    public static DadesMalla carrega(AssetManager assets, String ruta, ModeUV modeUV) {
        return carrega(assets, ruta, true, modeUV);
    }

    /**
     * JA IMPLEMENTAT: la lectura del fitxer i el reconeixement de les linies.
     * El que has de fer tu son els tres metodes que crida per a les cares.
     */
    public static DadesMalla carrega(AssetManager assets, String ruta, boolean normalitza,
                                     ModeUV modeUV) {
        // Dades tal com apareixen al fitxer, encara amb indexacio independent.
        List<float[]> posicions = new ArrayList<>();
        List<float[]> coordsTextura = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();

        // Dades de sortida, ja amb un sol index per vertex.
        List<Float> verticesFinals = new ArrayList<>();
        List<Integer> indicesFinals = new ArrayList<>();

        // Clau "v/vt/vn" tal com apareix al fitxer -> index al vertex de sortida.
        Map<String, Integer> cacheVertexs = new HashMap<>();

        try (InputStream is = assets.open(ruta);
             BufferedReader lector = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {

            String linia;
            int numLinia = 0;

            while ((linia = lector.readLine()) != null) {
                numLinia++;
                linia = linia.trim();

                if (linia.isEmpty() || linia.charAt(0) == '#') {
                    continue;
                }

                String[] parts = linia.split("\\s+");

                switch (parts[0]) {
                    case "v":   // posicio: v X Y Z
                        posicions.add(new float[]{
                                Float.parseFloat(parts[1]),
                                Float.parseFloat(parts[2]),
                                Float.parseFloat(parts[3])});
                        break;

                    case "vt":  // coordenada de textura: vt U V (de vegades vt U V W)
                        float u = Float.parseFloat(parts[1]);
                        float v = parts.length > 2 ? Float.parseFloat(parts[2]) : 0.0f;
                        coordsTextura.add(new float[]{u, INVERTEIX_V ? 1.0f - v : v});
                        break;

                    case "vn":  // normal: vn X Y Z
                        normals.add(new float[]{
                                Float.parseFloat(parts[1]),
                                Float.parseFloat(parts[2]),
                                Float.parseFloat(parts[3])});
                        break;

                    case "f":   // cara
                        processaCara(parts, posicions, coordsTextura, normals,
                                verticesFinals, indicesFinals, cacheVertexs, ruta, numLinia);
                        break;

                    default:
                        // o, g, s, usemtl, mtllib... no ens afecten.
                        break;
                }
            }

        } catch (IOException e) {
            Log.e(TAG, "No s'ha pogut llegir el model: " + ruta, e);
            throw new RuntimeException("No s'ha pogut llegir el model: " + ruta, e);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            throw new RuntimeException("Error de format al fitxer OBJ: " + ruta, e);
        }

        if (indicesFinals.isEmpty()) {
            throw new RuntimeException("El model no conte cap cara: " + ruta);
        }

        float[] vertices = aArrayFloat(verticesFinals);
        int[] indices = aArrayInt(indicesFinals);

        if (normalitza) {
            normalitza(vertices);
        }

        if (modeUV == ModeUV.FITXER) {
            avisaSiUVDegenerades(vertices, coordsTextura.size(), ruta);
        } else {
            generaUV(vertices, modeUV);
            Log.i(TAG, "Coordenades de textura generades per projeccio " + modeUV
                    + " (s'ignoren les del fitxer)");
        }

        // Aquest missatge es la teva eina de verificacio: comprova'l amb les
        // xifres esperades que tens al README abans de passar al pas seguent.
        Log.i(TAG, "Model carregat: " + ruta
                + " -> " + (vertices.length / FLOATS_PER_VERTEX) + " vertexs unics, "
                + (indices.length / 3) + " triangles"
                + " (al fitxer: " + posicions.size() + " posicions, "
                + coordsTextura.size() + " coords. de textura, "
                + normals.size() + " normals)");

        return new DadesMalla(vertices, indices);
    }

    /**
     * Converteix una cara en triangles i hi registra els vertexs.
     *
     * @param parts  La linia sencera partida per espais. parts[0] val "f" i la
     *               resta son les especificacions de vertex, una per vertex de
     *               la cara.
     */
    private static void processaCara(String[] parts,
                                     List<float[]> posicions,
                                     List<float[]> coordsTextura,
                                     List<float[]> normals,
                                     List<Float> verticesFinals,
                                     List<Integer> indicesFinals,
                                     Map<String, Integer> cacheVertexs,
                                     String ruta, int numLinia) {

        // TODO (7/11): triangular la cara.
        //
        //   Les cares d'un OBJ poden tenir MES DE 3 VERTEXS: un exportador pot
        //   escriure quadrilaters o poligons de n costats. OpenGL nomes dibuixa
        //   triangles, de manera que cal partir-los.
        //
        //   La tecnica es la triangulacio en VENTALL: es fixa el primer vertex
        //   i es van formant triangles amb cada parella consecutiva de la resta.
        //   Per a un quadrilater amb vertexs 1-2-3-4 surten dos triangles:
        //   1-2-3 i 1-3-4. Per a un pentagon 1-2-3-4-5: 1-2-3, 1-3-4 i 1-4-5.
        //   En general, una cara de n vertexs dona n-2 triangles.
        //
        //   Per a cada vertex de cada triangle has de cridar indexDeVertex() i
        //   afegir el que retorni a indicesFinals. Compte de mantenir l'ordre
        //   dels vertexs tal com apareixen al fitxer: canviar-lo invertiria
        //   l'orientacio de les cares.
        //
        //   Valida l'entrada: una cara amb menys de 3 vertexs es un fitxer
        //   malmes. Llenca una excepcio indicant el fitxer i numLinia, que els
        //   tens als parametres; depurar un OBJ de 20.000 linies sense saber on
        //   es el problema no es divertit.
        //
        //   Nota: el ventall nomes es correcte amb poligons CONVEXOS. Amb un de
        //   concau sortirien triangles per fora de la silueta. Es l'assumpcio
        //   habitual i no l'has de resoldre.

        throw new UnsupportedOperationException("TODO (7/11): processaCara()");
    }

    /**
     * Retorna l'index de sortida que correspon a una especificacio de vertex.
     *
     * @param especificacio Un grup tal com apareix al fitxer: "3/7/1", o "3/7",
     *                      o "3", o "3//1" si hi ha normal pero no textura.
     */
    private static int indexDeVertex(String especificacio,
                                     List<float[]> posicions,
                                     List<float[]> coordsTextura,
                                     List<float[]> normals,
                                     List<Float> verticesFinals,
                                     Map<String, Integer> cacheVertexs) {

        // TODO (6/11): convertir una especificacio "v/vt/vn" en un index unic.
        //
        //   AQUEST ES EL NUCLI DE LA PRACTICA. El que fa aquest metode es
        //   tractar cada combinacio DIFERENT de "v/vt/vn" com un vertex nou de
        //   la sortida, i reutilitzar-ne l'index si la mateixa combinacio ja
        //   havia aparegut.
        //
        //   a) Mira si "especificacio" ja es a cacheVertexs. Si hi es, ja tens
        //      l'index: retorna'l i no facis res mes. Sense aquesta
        //      reutilitzacio, el cub de 8 cantonades generaria 36 vertexs en
        //      lloc de 24, i un model gran es dispararia.
        //
        //   b) Si no hi es, parteix l'especificacio pel caracter '/'. Fes-ho
        //      amb split("/", -1): el limit negatiu conserva els trossos buits,
        //      que es el que necessites per distingir "3//1" (sense textura) de
        //      "3/1/1". Amb el split per defecte els perdries.
        //
        //   c) Obte la posicio de la llista "posicions", fent servir
        //      resolIndex() per convertir el numero del fitxer en index de
        //      llista.
        //
        //   d) La coordenada de textura i la normal son OPCIONALS: un grup pot
        //      ser nomes "3", o "3/7", o tenir el tros del mig buit. Comprova
        //      que el tros existeix i que no es buit abans de fer-hi res, i si
        //      no hi es, posa-hi un valor per defecte raonable. No deixis
        //      zeros a la normal: una normal (0,0,0) no te direccio i donaria
        //      problemes el dia que afegeixis il-luminacio.
        //
        //   e) Afegeix els 8 floats a verticesFinals, SEMPRE en el mateix
        //      ordre: posicio (3), coordenada de textura (2), normal (3). Si
        //      t'equivoques d'ordre aqui, el model es dibuixara pero sortira
        //      irreconeixible, perque els offsets de configuraAtributs()
        //      esperen justament aquesta disposicio.
        //
        //   f) Calcula l'index del vertex que acabes d'afegir, registra'l a
        //      cacheVertexs amb la clau "especificacio" i retorna'l.
        //
        //      Pensa be aquest calcul: verticesFinals conte FLOATS, no vertexs.
        //      Un error d'un en aquest index desplaça tot el model.

        throw new UnsupportedOperationException("TODO (6/11): indexDeVertex()");
    }

    /**
     * Converteix un index tal com apareix al fitxer OBJ en index de llista.
     *
     * @param text  El numero, en text, tal com surt del fitxer.
     * @param total Quants elements hi ha declarats fins ara a la llista.
     */
    private static int resolIndex(String text, int total) {

        // TODO (5/11): convertir l'index.
        //
        //   Dues coses a tenir en compte:
        //
        //   a) Els indexs d'un OBJ comencen a 1, no a 0. El primer vertex del
        //      fitxer es el numero 1.
        //
        //   b) Poden ser NEGATIUS, i aleshores son RELATIUS AL FINAL: -1 vol
        //      dir l'ultim element declarat fins aquell punt del fitxer, -2 el
        //      penultim, etc. Per aixo se't passa "total".
        //
        //   Es un metode de dues linies, pero si no tractes el cas negatiu
        //   fallara amb IndexOutOfBounds en el primer fitxer que les faci
        //   servir, i no tots els exportadors les escriuen.

        throw new UnsupportedOperationException("TODO (5/11): resolIndex()");
    }

    // ------------------------------------------------------------------
    // A partir d'aqui tot esta implementat.
    // ------------------------------------------------------------------

    /**
     * Comprova si el model porta coordenades de textura utilitzables i avisa
     * per Logcat si no.
     */
    private static void avisaSiUVDegenerades(float[] vertices, int nombreVT, String ruta) {
        if (nombreVT == 0) {
            Log.w(TAG, "El model " + ruta + " no porta cap coordenada de textura (vt)."
                    + " Es pintara tot amb el mateix texel."
                    + " Usa ModeUV.ESFERICA o ModeUV.CILINDRICA per generar-les.");
            return;
        }

        float primeraU = vertices[3];
        float primeraV = vertices[4];

        for (int i = 0; i < vertices.length; i += FLOATS_PER_VERTEX) {
            if (vertices[i + 3] != primeraU || vertices[i + 4] != primeraV) {
                return; // hi ha varietat: el mapa UV serveix
            }
        }

        Log.w(TAG, "El model " + ruta + " te les " + nombreVT
                + " coordenades de textura col-lapsades al punt ("
                + primeraU + ", " + primeraV + "). Es pintara d'un color pla."
                + " Usa ModeUV.ESFERICA o ModeUV.CILINDRICA per generar-les.");
    }

    /**
     * Centra el model a l'origen i l'escala perque la seva dimensio mes gran
     * valgui 1.
     *
     * Sense aixo, un model exportat en metres o en centimetres quedaria
     * completament fora del volum de visio i no veuries res, sense cap error
     * que t'ho expliques.
     */
    private static void normalitza(float[] vertices) {
        float[] centre = centreDeLaCapsa(vertices);
        float[] dimensions = dimensionsDeLaCapsa(vertices);

        float dimensioMaxima = Math.max(dimensions[0], Math.max(dimensions[1], dimensions[2]));
        float escala = dimensioMaxima > 0.0f ? 1.0f / dimensioMaxima : 1.0f;

        for (int i = 0; i < vertices.length; i += FLOATS_PER_VERTEX) {
            vertices[i] = (vertices[i] - centre[0]) * escala;
            vertices[i + 1] = (vertices[i + 1] - centre[1]) * escala;
            vertices[i + 2] = (vertices[i + 2] - centre[2]) * escala;
        }
    }

    /**
     * Substitueix les coordenades de textura per una projeccio geometrica.
     */
    private static void generaUV(float[] vertices, ModeUV modeUV) {
        float[] centre = centreDeLaCapsa(vertices);

        for (int i = 0; i < vertices.length; i += FLOATS_PER_VERTEX) {
            float dx = vertices[i] - centre[0];
            float dy = vertices[i + 1] - centre[1];
            float dz = vertices[i + 2] - centre[2];

            float u;
            float v;

            if (modeUV == ModeUV.CILINDRICA) {
                u = (float) (0.5 + Math.atan2(dz, dx) / (2.0 * Math.PI));
                v = dy + 0.5f;
            } else {
                float radi = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                u = (float) (0.5 + Math.atan2(dz, dx) / (2.0 * Math.PI));
                v = radi > 0.0f ? (float) (0.5 - Math.asin(dy / radi) / Math.PI) : 0.5f;
            }

            vertices[i + 3] = u * REPETICIONS_UV;
            vertices[i + 4] = v * REPETICIONS_UV;
        }
    }

    private static float[] centreDeLaCapsa(float[] vertices) {
        float[] limits = limitsDeLaCapsa(vertices);
        return new float[]{
                (limits[0] + limits[3]) / 2.0f,
                (limits[1] + limits[4]) / 2.0f,
                (limits[2] + limits[5]) / 2.0f};
    }

    private static float[] dimensionsDeLaCapsa(float[] vertices) {
        float[] limits = limitsDeLaCapsa(vertices);
        return new float[]{
                limits[3] - limits[0],
                limits[4] - limits[1],
                limits[5] - limits[2]};
    }

    /** Retorna {minX, minY, minZ, maxX, maxY, maxZ}. */
    private static float[] limitsDeLaCapsa(float[] vertices) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        for (int i = 0; i < vertices.length; i += FLOATS_PER_VERTEX) {
            minX = Math.min(minX, vertices[i]);
            maxX = Math.max(maxX, vertices[i]);
            minY = Math.min(minY, vertices[i + 1]);
            maxY = Math.max(maxY, vertices[i + 1]);
            minZ = Math.min(minZ, vertices[i + 2]);
            maxZ = Math.max(maxZ, vertices[i + 2]);
        }

        return new float[]{minX, minY, minZ, maxX, maxY, maxZ};
    }

    private static float[] aArrayFloat(List<Float> llista) {
        float[] array = new float[llista.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = llista.get(i);
        }
        return array;
    }

    private static int[] aArrayInt(List<Integer> llista) {
        int[] array = new int[llista.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = llista.get(i);
        }
        return array;
    }
}
