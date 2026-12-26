package com.example.skeleton.corba;

import android.content.res.AssetManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Llegeix els punts de control d'un circuit des d'un fitxer OBJ.
 *
 * Una corba exportada de Blender com a malla d'arestes soltes arriba aixi:
 *
 *     v  3.0 0.0 -3.0        <- un vertex per linia
 *     v -2.6 0.3 -4.2
 *     ...
 *     l 16 8                 <- una aresta entre dos vertexs (base 1)
 *     l 3 14
 *
 * La trampa es que L'ORDRE DELS VERTEXS AL FITXER NO ES L'ORDRE DE RECORREGUT.
 * Blender escriu els vertexs per index intern, que depen de com s'ha editat la
 * malla, i les arestes tambe en qualsevol ordre i sentit. L'unica informacio
 * fiable sobre l'ordre son les arestes: cal reconstruir el cami seguint-les,
 * com qui segueix una cadena anella per anella.
 *
 * Per que no s'exporta directament la corba de Blender? Perque l'exportador
 * OBJ converteix les corbes Bezier en una polilinia amb la resolucio de la
 * corba: en lloc dels 20 punts de control en sortirien centenars, i ja no
 * serien punts de control sino la corba ja interpolada. Per aixo el circuit es
 * modela com una malla de vertexs units per arestes.
 */
public final class CarregadorCorba {

    private static final String TAG = "CarregadorCorba";

    private CarregadorCorba() {
    }

    /**
     * Carrega el circuit i el retorna en ordre de recorregut.
     *
     * @return Un float[3] per punt de control, sense repetir el primer al final.
     * @throws RuntimeException si les arestes no formen un unic llac tancat.
     */
    public static float[][] carrega(AssetManager assets, String ruta) {
        List<float[]> vertexs = new ArrayList<>();
        List<int[]> arestes = new ArrayList<>();

        try (InputStream is = assets.open(ruta);
             BufferedReader lector = new BufferedReader(new InputStreamReader(is))) {

            String linia;
            while ((linia = lector.readLine()) != null) {
                String[] parts = linia.trim().split("\\s+");

                if (parts[0].equals("v")) {
                    vertexs.add(new float[]{
                            Float.parseFloat(parts[1]),
                            Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3])});

                } else if (parts[0].equals("l")) {
                    // Una linia 'l' pot tenir mes de dos vertexs: es una
                    // polilinia, i la desfem en arestes consecutives.
                    for (int i = 1; i + 1 < parts.length; i++) {
                        int a = resolIndex(parts[i], vertexs.size());
                        int b = resolIndex(parts[i + 1], vertexs.size());
                        if (a != b) {
                            arestes.add(new int[]{a, b});
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("No s'ha pogut llegir la corba: " + ruta, e);
        }

        if (vertexs.size() < 4) {
            throw new RuntimeException(ruta + ": Catmull-Rom necessita almenys 4 punts, n'hi ha "
                    + vertexs.size());
        }

        float[][] punts;

        if (arestes.isEmpty()) {
            Log.w(TAG, ruta + ": no hi ha arestes; es fa servir l'ordre del fitxer");
            punts = vertexs.toArray(new float[0][]);
        } else {
            punts = ordena(vertexs, arestes, ruta);
        }

        Log.i(TAG, "Corba carregada: " + ruta + " (" + vertexs.size() + " vertexs, "
                + arestes.size() + " arestes, " + punts.length + " punts en ordre, tancada)");

        return punts;
    }

    /**
     * Reconstrueix l'ordre de recorregut a partir de les arestes.
     *
     * En un llac tancat, cada vertex te exactament dos veins. Es comenca pel
     * primer vertex de la primera aresta i se surt pel segon: aixi la primera
     * aresta del fitxer decideix el SENTIT de la volta. A cada pas es va al vei
     * que no es d'on venim, fins a tornar al principi.
     */
    private static float[][] ordena(List<float[]> vertexs, List<int[]> arestes, String ruta) {

        // TODO (3/14): reconstruir l'ordre de recorregut.
        //
        //   L'ordre dels 'v' al fitxer NO es l'ordre del circuit (obre
        //   models/circuit.obj i compara'l amb el dibuix del README). L'unica
        //   informacio fiable son les arestes.
        //
        //   a) Construeix, per a cada vertex, la llista dels seus VEINS. Una
        //      aresta {a, b} fa que b sigui vei de a i a vei de b: al fitxer
        //      les arestes no tenen un sentit fiable.
        //
        //   b) Comenca pel primer vertex de la primera aresta i fes el primer
        //      pas cap al segon. Aixi la primera aresta del fitxer decideix el
        //      SENTIT de la volta (i, per tant, cap a on corre el vehicle).
        //
        //   c) A cada vertex, el seguent es el vei que NO es d'on vens. Para
        //      quan tornis al vertex inicial.
        //
        //   d) No confiis en el fitxer. Llanca una RuntimeException amb un
        //      missatge que digui QUIN vertex falla si:
        //        - un vertex no te exactament 2 veins (la corba es una
        //          bifurcacio o un tros obert);
        //        - el recorregut no torna mai a l'inici (bucle infinit!);
        //        - en tornar a l'inici no has passat per tots els vertexs
        //          (hi ha dos trossos de corba separats).
        //
        //      En Blender aquests errors son facils de fer (un vertex duplicat
        //      sense fusionar, una aresta de mes) i, sense missatge, el que
        //      veuries es un circuit absurd sense saber per que.
        //
        //   Provisionalment es retorna l'ordre del fitxer: el circuit surt
        //   com una estrella de linies creuades.

        return vertexs.toArray(new float[0][]);
    }

    /**
     * Index OBJ (base 1, o negatiu relatiu al final) a index de llista.
     * El mateix criteri que el carregador de models del laboratori 2.
     */
    private static int resolIndex(String text, int nombreVertexs) {
        int index = Integer.parseInt(text);
        return index > 0 ? index - 1 : nombreVertexs + index;
    }
}
