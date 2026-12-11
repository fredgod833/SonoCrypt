/*
 * SonoCrypt : codage phonétique du français, tolérant aux fautes d'orthographe.
 * Required Notice: Copyright (C) 2026 Frédéric Godard
 *
 * Licensed under the PolyForm Noncommercial License 1.0.0: use for any noncommercial purpose only. The terms are in
 * the LICENSE file and at <https://polyformproject.org/licenses/noncommercial/1.0.0>. A commercial license is
 * available from the author.
 *
 * SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
 */
package com.fgodard.sonocrypt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Vérifie le codage SonoCrypt, mot par mot. Les codes attendus verrouillent le comportement des règles arrêtées :
 * toute modification d'une règle doit les mettre à jour, et changer la version majeure de la bibliothèque, car les
 * codes déjà enregistrés par les applications seraient à recalculer.
 */
class SonoCryptTest {

    private final SonoCrypt encoder = new SonoCrypt();

    @ParameterizedTest
    @CsvSource({
            "Tomate,tomat",
            "Oignon,5ny3",
            "Farine,farin",
            "Carotte,carot",
            "Sel,sel",
            "Poivre,p5vr",
            "Beurre,ber",
            "Échalote,e6alot",
            "Basilic,basilik",
            "Ail,ay",
            "Glaçon,glac3",
            // Règles de protection : la voyelle qui suit n'est pas consommée, le second « an » reste protégé.
            "Banane,banan",
            "Ananas,anana",
            // G : doux devant e, i, y ; gg et gu devant e, i, y, et gu final, codés 9 (dur ou doux selon l'origine)
            "Gingembre,j1j4br",
            "Rouge,r2j",
            "Gâteau,gato",
            "Guerre,9er",
            "Nuggets,nu9e",
            "Figue,fi9",
            "Suggestion,sujesti3",
            // « femme » prononcé « fam »
            "Femme,fam",
            "Sage-femme,sajefam",
            // « cc » devant a, o, u ou une consonne : un seul son k
            "Broccoli,brocoli",
            // « eil » et « aill » toujours prononcés avec un yod ; « aile » garde son l
            "Groseille,grosey",
            "Aile,el"
    })
    void computesTheCodeOfAWord(String word, String expected) {
        assertThat(encoder.encode(word)).isEqualTo(expected);
    }

    @Test
    void toleratesCasePluralAccentsCedillaAndLigatures() {
        assertThat(encoder.encode("TOMATES")).isEqualTo(encoder.encode("tomate"));
        assertThat(encoder.encode("echalote")).isEqualTo(encoder.encode("Échalote"));
        assertThat(encoder.encode("creme")).isEqualTo(encoder.encode("crème"));
        assertThat(encoder.encode("tete")).isEqualTo(encoder.encode("tête"));
        assertThat(encoder.encode("GLACON")).isEqualTo(encoder.encode("GLAÇON"));
        assertThat(encoder.encode("Oeuf")).isEqualTo(encoder.encode("Œuf"));
        // Exemple de la Javadoc de SonoCrypt : consonne doublée et accent oublié.
        assertThat(encoder.encode("Échalotte")).isEqualTo("e6alot");
        assertThat(encoder.encode("echalote")).isEqualTo("e6alot");
    }

    @ParameterizedTest
    @CsvSource({
            "Haÿ,Hay",
            "haÿ,hay",
            "Ýves,Yves",
            "Málaga,Malaga",
            "Ålborg,Alborg",
            "Medellín,Medellin",
            "Córdoba,Cordoba",
            "Øre,Ore",
            "Perú,Peru"
    })
    void reducesOtherLatinAccentedLettersToTheirBaseLetter(String accented, String plain) {
        assertThat(encoder.encode(accented)).isNotEmpty().isEqualTo(encoder.encode(plain));
    }

    @Test
    void toleratesTheUsualMisspellingsOfG() {
        assertThat(encoder.encode("rouje")).isEqualTo(encoder.encode("rouge"));
        assertThat(encoder.encode("jingembre")).isEqualTo(encoder.encode("gingembre"));
        assertThat(encoder.encode("nuguets")).isEqualTo(encoder.encode("nuggets"));
        assertThat(encoder.encode("figu")).isEqualTo(encoder.encode("figue"));
        assertThat(encoder.encode("sujestion")).isEqualTo(encoder.encode("suggestion"));
        assertThat(encoder.encode("sugestion")).isEqualTo(encoder.encode("suggestion"));
        assertThat(encoder.encode("guerre")).isNotEqualTo(encoder.encode("gère"));
    }

    @Test
    void keepsTheFOfFemme() {
        assertThat(encoder.encode("femmes")).isEqualTo(encoder.encode("femme"));
        assertThat(encoder.encode("femme")).isNotEqualTo(encoder.encode("âme"));
    }

    @Test
    void returnsEmptyStringForNullOrLetterlessInput() {
        assertThat(encoder.encode(null)).isEmpty();
        assertThat(encoder.encode("")).isEmpty();
        assertThat(encoder.encode("123")).isEmpty();
        assertThat(encoder.encode("!")).isEmpty();
    }
}
