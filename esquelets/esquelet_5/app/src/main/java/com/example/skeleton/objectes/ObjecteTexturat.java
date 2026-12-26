package com.example.skeleton.objectes;

import android.content.res.AssetManager;

import com.example.skeleton.shaders.GestorShaders;
import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.Material;

/**
 * Base dels objectes que es pinten amb un material.
 *
 * Recull el que comparteixen un model carregat d'un OBJ i un element pla
 * d'interficie: tenir un material, carregar-lo quan hi ha context GL, assignar
 * les unitats de mostreig un sol cop i tornar a enllacar les textures a cada
 * fotograma.
 *
 * El que NO comparteixen, i per tant queda per a les subclasses, es la
 * disposicio dels vertexs: un model porta posicio, coordenada de textura,
 * normal i tangent, mentre que un quad d'interficie nomes necessita posicio i
 * coordenada de textura.
 */
public abstract class ObjecteTexturat extends ObjecteGrafic {

    private final AssetManager assets;
    private final Material material;

    protected ObjecteTexturat(TipusShader tipusShader, float[] vertices, int[] indices,
                              AssetManager assets, Material material) {
        super(tipusShader, vertices, indices);
        this.assets = assets;
        this.material = material;
    }

    protected ObjecteTexturat(TipusShader tipusShader, float[] vertices, short[] indices,
                              AssetManager assets, Material material) {
        super(tipusShader, vertices, indices);
        this.assets = assets;
        this.material = material;
    }

    @Override
    public void inicialitza(GestorShaders gestor) {
        // Crea el VAO, el VBO i l'EBO, i resol el programa shader i els uniforms.
        super.inicialitza(gestor);

        // Les textures del material: aqui ja estem al fil GL amb context EGL.
        material.carrega(assets);

        // La correspondencia entre sampler i unitat no canvia mai, de manera
        // que n'hi ha prou d'assignar-la un sol cop.
        programa.use();
        material.assignaUnitats(programa);
    }

    /**
     * Enllaca les textures del material i envia els seus parametres.
     *
     * Cal fer-ho a cada fotograma perque l'enllac de textura es estat GLOBAL,
     * no forma part del VAO: si un altre objecte enllaca una textura diferent a
     * la mateixa unitat, aquesta deixa d'estar-hi.
     */
    @Override
    protected void preparaDibuix(Camera camera) {
        material.aplica(programa);
    }

    public Material getMaterial() {
        return material;
    }

    @Override
    public void allibera() {
        material.allibera();
        super.allibera();
    }
}
